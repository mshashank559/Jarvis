import {AI_ACTIONS, SAFE_SKILL, SYSTEM, parseModel} from "./policy.mjs";
import {relayChat} from "./stream.mjs";
export function makeHandler(env,fetch=globalThis.fetch){
const url = env("SUPABASE_URL") || "";
function apiKey(){
 const supplied=env("JARVIS_SUPABASE_PUBLIC_KEY");if(supplied)return supplied;
 try{const values=Object.values(JSON.parse(env("SUPABASE_PUBLISHABLE_KEYS")||"{}"));const modern=values.find(v=>typeof v==="string"&&v.startsWith("sb_publishable_"));if(modern)return modern;}catch{}
 return env("SUPABASE_ANON_KEY")||"";
}
const anon=apiKey();
const key = env("NVIDIA_API_KEY") || "";
const model = env("NVIDIA_MODEL") || "nvidia/nemotron-3-ultra-550b-a55b";
const PLAN_THINKING=false;
// Keep the tested model as default. A smaller model may be opted in after live access checks.
const fastModel=env("NVIDIA_FAST_MODEL") || model;
const embedModel = env("NVIDIA_EMBED_MODEL") || "";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, apikey, content-type, x-client-info","Access-Control-Allow-Methods":"POST, OPTIONS"};
function json(body,status=200){return new Response(JSON.stringify(body),{status,headers:{...cors,"Content-Type":"application/json","Cache-Control":"no-store"}})}
async function sb(path,token,init={}){
 const response=await fetch(url+path,{...init,headers:{"apikey":anon,"Authorization":"Bearer "+token,"Content-Type":"application/json",...(init.headers||{})},signal:AbortSignal.timeout(12000)});
 if(!response.ok)throw Error("Cloud request failed ("+response.status+")");
 const body=await response.text();return body?JSON.parse(body):null;
}
async function embedding(text,kind){
 if(!embedModel)throw Error("Semantic embedding model not configured");
 const r=await fetch("https://integrate.api.nvidia.com/v1/embeddings",{method:"POST",headers:{Authorization:"Bearer "+key,"Content-Type":"application/json"},body:JSON.stringify({model:embedModel,input:[text],input_type:kind,encoding_format:"float",truncate:"END"}),signal:AbortSignal.timeout(25000)});
 if(!r.ok)throw Error("Embedding provider unavailable");
 const v=(await r.json()).data?.[0]?.embedding;
 if(!Array.isArray(v)||v.length!==1024||!v.every((x)=>typeof x==="number"&&Number.isFinite(x)))throw Error("Embedding model must return 1024 finite values");
 return v;
}
return async req=>{
 if(req.method==="OPTIONS")return new Response(null,{headers:cors});
 if(req.method!=="POST")return json({error:"Method not allowed"},405);
 const token=req.headers.get("Authorization")?.match(/^Bearer (\S+)$/i)?.[1];
 if(!token||!url||!anon)return json({error:"Sign in to JARVIS first."},401);
 let user;
 try {user=await sb("/auth/v1/user",token);} catch{return json({error:"Invalid or expired session."},401);}
 if(!user?.id)return json({error:"Invalid session."},401);
 // Optional owner allowlist, useful for a single-person deployment.
 const allowed=(env("JARVIS_ALLOWED_USER_IDS")||"").split(",").map(x=>x.trim()).filter(Boolean);
 if(allowed.length&&!allowed.includes(user.id))return json({error:"This account is not authorised."},403);
 try{if(await sb("/rest/v1/rpc/jarvis_access",token,{method:"POST",body:"{}"})!==true)return json({error:"This account has not been enrolled as the JARVIS owner."},403);}catch{return json({error:"JARVIS owner authorisation could not be checked."},503);}
 try {
  const raw=await req.text();if(raw.length>30000)return json({error:"Request too large"},413);
  const b=JSON.parse(raw);
  const mode=b.mode||"plan";
  if(!["plan","skill","chat","chat_stream","screen","embed","semantic","status"].includes(mode))return json({error:"Invalid mode"},400);
  if(mode==="status")return json({configured:!!(key&&model),model,fast_model:fastModel,embedding_configured:!!embedModel,owner_enrolled:true});
  if(!key)return json({error:"NVIDIA_API_KEY not configured on server."},503);
  if(!model&&!["embed","semantic"].includes(mode))return json({error:"Set NVIDIA_MODEL to an active model available to your API key."},503);
  if(!await sb("/rest/v1/rpc/consume_jarvis_quota",token,{method:"POST",body:"{}"}))return json({error:"AI request limit reached. Try in a minute."},429);
  if(mode==="embed"){
   if(typeof b.id!=="string"||!/^[0-9a-f-]{36}$/i.test(b.id))return json({error:"Invalid memory ID"},400);
   const rows=await sb("/rest/v1/memories?select=id,content&id=eq."+encodeURIComponent(b.id),token);
   if(!rows?.length)return json({error:"Memory not found"},404);
   const vector=await embedding(rows[0].content,"passage");
   await sb("/rest/v1/memories?id=eq."+encodeURIComponent(b.id),token,{method:"PATCH",body:JSON.stringify({embedding:vector})});
   return json({ok:true});
  }
  if(typeof b.text!=="string"||!b.text.trim()||b.text.length>10000)return json({error:"Invalid text"},400);
  if(mode==="semantic"){
   const vector=await embedding(b.text,"query");
   return json({memories:await sb("/rest/v1/rpc/match_memories",token,{method:"POST",body:JSON.stringify({query_embedding:vector,match_count:5})})});
  }
  let memory=[];
  // Never share saved facts unless the owner enables context use on the client.
  if(b.use_memory===true&&mode!=="screen"){
   try {
    if(embedModel){const vector=await embedding(b.text,"query");memory=await sb("/rest/v1/rpc/match_memories",token,{method:"POST",body:JSON.stringify({query_embedding:vector,match_count:5})});}
    if(!memory.length)memory=await sb("/rest/v1/memories?select=content&order=updated_at.desc&limit=5",token);
   }catch{memory=[];}
  }
  const allowedActions=mode==="skill"?[...SAFE_SKILL]:[...AI_ACTIONS];
  const sys=SYSTEM+(mode==="chat"||mode==="chat_stream"||mode==="screen"?" Reply with plain text only, no actions.":" Allowed actions: "+allowedActions.join(", ")+". Arguments: alarm HH:mm, timer seconds, app label or search text, other target as plain text. For multiple steps, describe and propose only.");
  const payload=JSON.stringify({user_request:b.text,reference_memory:memory,reference_history:typeof b.history==="string"?b.history.slice(-4000):""});
  const streaming=mode==="chat_stream";
  const abort=new AbortController();
  const signal=AbortSignal.any([req.signal,abort.signal,AbortSignal.timeout(50000)]);
  // Smaller model only for simple ASCII chat; keep Ultra for plans and multilingual inputs.
  let chosen=streaming&&b.fast!==false&&/^[\x00-\x7F]*$/.test(b.text)?fastModel:model;
  const invoke=selected=>fetch("https://integrate.api.nvidia.com/v1/chat/completions",{method:"POST",headers:{Authorization:"Bearer "+key,"Content-Type":"application/json"},body:JSON.stringify({model:selected,messages:[{role:"system",content:sys+(streaming?" Speak naturally, lead with the answer, use short sentences, and keep the response concise.": "")},{role:"user",content:payload}],temperature:.2,top_p:.7,max_tokens:streaming?350:1200,stream:streaming,...(selected.startsWith("nvidia/nemotron-3-")?{chat_template_kwargs:{enable_thinking:PLAN_THINKING}}:{})}),signal});
  let r=await invoke(chosen);
  if(streaming&&chosen!==model&&[400,403,404].includes(r.status)){try{await r.body?.cancel();}catch{}chosen=model;r=await invoke(chosen);}
  if(!r.ok){abort.abort();return json({error:"NVIDIA request failed ("+r.status+"). Check model access and quota."},502);}
  if(streaming){
   if(!r.body||!r.headers.get("content-type")?.includes("text/event-stream")){abort.abort();return json({error:"Provider does not support streaming for this response."},502);}
   return relayChat(r,abort,{...cors,"X-Jarvis-Model":chosen});
  }
  const result=await r.json();
  try{return json(parseModel(result.choices?.[0]?.message?.content,mode));}
  catch{return json({reply:"I could not validate that plan, sir. Please rephrase the request.",actions:[]});}
 }catch(e){return json({error:e instanceof SyntaxError?"Invalid JSON":"JARVIS cloud request failed. Check configuration and try again."},500);}
};
}
