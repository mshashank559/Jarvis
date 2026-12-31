import test from "node:test";
import assert from "node:assert/strict";
import {makeHandler} from "../supabase/functions/jarvis/handler.mjs";
const environment={SUPABASE_URL:"https://test.supabase.co",SUPABASE_ANON_KEY:"publishable-test",NVIDIA_API_KEY:"secret-test",NVIDIA_MODEL:"test-model"};
const response=(x,status=200)=>new Response(JSON.stringify(x),{status,headers:{"content-type":"application/json"}});
const request=(body,token="user-token")=>new Request("https://example.invalid",{method:"POST",headers:{"Content-Type":"application/json",...(token?{Authorization:"Bearer "+token}:{})},body:JSON.stringify(body)});
function harness(options={}){
 const calls=[];const env={...environment,...options.env};
 const fetch=async(url,init)=>{
  calls.push({url,init});
  if(url.endsWith("/auth/v1/user"))return response(options.badUser?{error:"bad"}:{id:"owner-id"},options.badUser?401:200);
  if(url.endsWith("/rpc/jarvis_access"))return response(!options.notEnrolled);
  if(url.endsWith("/rpc/consume_jarvis_quota"))return response(!options.quota);
  if(url.includes("/rest/v1/memories?"))return response([{id:"id",content:"explicit memory"}]);
  if(url.includes("/v1/embeddings"))return response({data:[{embedding:Array(options.badVector?12:1024).fill(.1)}]});
  if(url.endsWith("/rpc/match_memories"))return response([{content:"matching memory",similarity:.8}]);
  if(url.includes("/v1/chat/completions")){
   if(JSON.parse(init.body).stream&&!options.providerError){
    const frames=options.streamFrames??["data: "+JSON.stringify({choices:[{delta:{reasoning_content:"PRIVATE REASONING"}}]})+"\n\n",
     "data: "+JSON.stringify({choices:[{delta:{content:"Hello, sir. "}}]})+"\n\n",
     "data: "+JSON.stringify({choices:[{delta:{content:"How can I help?"}}]})+"\n\n","data: [DONE]\n\n"];
    return new Response(new ReadableStream({start(c){for(const f of frames)c.enqueue(new TextEncoder().encode(f));c.close();}}),{headers:{"content-type":"text/event-stream"}});
   }
   return response({choices:[{message:{content:options.modelText??'{"reply":"Ready, sir.","actions":[{"type":"open_app","arg":"Calendar"}]}'}}]},options.providerError?429:200);
  }
  throw Error("Unexpected URL "+url);
 };
 return {handler:makeHandler(name=>env[name],fetch),calls};
}
test("reject unsigned request without outbound calls",async()=>{const {handler,calls}=harness();assert.equal((await handler(request({text:"hello"},""))).status,401);assert.equal(calls.length,0);});
test("expired session does not call provider",async()=>{const {handler,calls}=harness({badUser:true});assert.equal((await handler(request({text:"hello"}))).status,401);assert.equal(calls.length,1);});
test("authenticated valid action plan",async()=>{const {handler,calls}=harness();const r=await handler(request({text:"open Calendar"}));assert.equal(r.status,200);assert.equal((await r.json()).actions[0].type,"open_app");assert.equal(calls.find(x=>x.url.includes("/chat/completions")).init.headers.Authorization,"Bearer secret-test");assert.equal(calls[0].init.headers.Authorization,"Bearer user-token");});
test("rate limit blocks provider",async()=>{const {handler,calls}=harness({quota:true});assert.equal((await handler(request({text:"hello"}))).status,429);assert.equal(calls.length,3);});
test("disallows unauthorized owner",async()=>{const {handler,calls}=harness({env:{JARVIS_ALLOWED_USER_IDS:"different-id"}});assert.equal((await handler(request({text:"hello"}))).status,403);assert.equal(calls.length,1);});
test("does not fetch memory by default",async()=>{const {handler,calls}=harness();await handler(request({text:"hello"}));assert.ok(!calls.some(c=>c.url.includes("/memories?")));});
test("fetches explicit stored memory only with opt in",async()=>{const {handler,calls}=harness();await handler(request({text:"hello",use_memory:true}));assert.ok(calls.some(c=>c.url.includes("/memories?")));const provider=calls.find(c=>c.url.includes("chat/completions"));assert.ok(provider.init.body.includes("explicit memory"));});
test("screen explanation never fetches saved memory or returns actions",async()=>{const {handler,calls}=harness();const r=await handler(request({mode:"screen",text:"error",use_memory:true}));assert.deepEqual((await r.json()).actions,[]);assert.ok(!calls.some(c=>c.url.includes("/memories?")));});
test("rejects provider generated unsafe actions",async()=>{const {handler}=harness({modelText:'{"reply":"ok","actions":[{"type":"shell","arg":"x"}]}'});const r=await handler(request({text:"anything"}));assert.deepEqual((await r.json()).actions,[]);});
test("provider unavailable returns an error",async()=>{const {handler}=harness({providerError:true});assert.equal((await handler(request({text:"hello"}))).status,502);});
test("missing NVIDIA key reports configuration error",async()=>{const {handler}=harness({env:{NVIDIA_API_KEY:""}});assert.equal((await handler(request({text:"hello"}))).status,503);});
test("optional semantic lookup",async()=>{const {handler}=harness({env:{NVIDIA_EMBED_MODEL:"embedding-model"}});const r=await handler(request({mode:"semantic",text:"meeting"}));assert.equal(r.status,200);assert.equal((await r.json()).memories[0].content,"matching memory");});
test("rejects incompatible embedding dimensions",async()=>{const {handler}=harness({env:{NVIDIA_EMBED_MODEL:"embedding-model"},badVector:true});assert.equal((await handler(request({mode:"semantic",text:"meeting"}))).status,500);});
test("rejects oversized prompt",async()=>{const {handler}=harness();assert.equal((await handler(request({text:"x".repeat(10001)}))).status,400);});
test("defaults to the owner selected active Nemotron model",async()=>{const {handler,calls}=harness({env:{NVIDIA_MODEL:""}});assert.equal((await handler(request({text:"hello"}))).status,200);const b=JSON.parse(calls.find(x=>x.url.includes("/chat/completions")).init.body);assert.equal(b.model,"nvidia/nemotron-3-ultra-550b-a55b");assert.equal(b.chat_template_kwargs.enable_thinking,false);});
test("rejects a signed-in but unenrolled account",async()=>{const {handler,calls}=harness({notEnrolled:true});assert.equal((await handler(request({text:"hello"}))).status,403);assert.equal(calls.length,2);});
test("uses modern hosted publishable-key dictionary",async()=>{const {handler,calls}=harness({env:{SUPABASE_ANON_KEY:"",SUPABASE_PUBLISHABLE_KEYS:'{"default":"sb_publishable_mock"}'}});assert.equal((await handler(request({text:"hello"}))).status,200);assert.equal(calls[0].init.headers.apikey,"sb_publishable_mock");});
test("status does not spend NVIDIA quota and never returns the key",async()=>{const {handler,calls}=harness();const r=await handler(request({mode:"status"}));const data=await r.json();assert.equal(data.configured,true);assert.equal(data.owner_enrolled,true);assert.equal(calls.length,2);assert.ok(!JSON.stringify(data).includes("secret-test"));});

const frames=async r=>(await r.text()).trim().split("\n").filter(Boolean).map(JSON.parse);
const sse=content=>"data: "+JSON.stringify({choices:[{delta:{content}}]})+"\n\n";
test("stream authenticated text deltas without reasoning or actions",async()=>{const {handler,calls}=harness();const r=await handler(request({mode:"chat_stream",text:"hello"}));assert.equal(r.status,200);assert.match(r.headers.get("content-type"),/ndjson/);const f=await frames(r);assert.deepEqual(f,[{delta:"Hello, sir. "},{delta:"How can I help?"},{done:true}]);assert.ok(!JSON.stringify(f).includes("PRIVATE"));const body=JSON.parse(calls.find(x=>x.url.includes("/chat/completions")).init.body);assert.equal(body.stream,true);assert.equal(body.max_tokens,350);});
test("stream blocks unauthenticated, unapproved and quota-exceeded users",async()=>{for(const [opts,token,expected] of [[{},"",401],[{notEnrolled:true},"user",403],[{quota:true},"user",429]]){const {handler,calls}=harness(opts);assert.equal((await handler(request({mode:"chat_stream",text:"hello"},token))).status,expected);assert.ok(!calls.some(x=>x.url.includes("chat/completions")));}});
test("stream frames may split and hidden think markup never escapes",async()=>{const wire=sse("Hi. <th")+sse("ink>hidden")+sse("</think> Welcome.")+"data: [DONE]\n\n";const {handler}=harness({streamFrames:[wire.slice(0,19),wire.slice(19,55),wire.slice(55)]});const f=await frames(await handler(request({mode:"chat_stream",text:"hello"})));assert.equal(f.filter(x=>x.delta).map(x=>x.delta).join(""),"Hi.  Welcome.");assert.equal(f.at(-1).done,true);});
test("truncated provider stream reports error rather than successful done",async()=>{const {handler}=harness({streamFrames:[sse("partial")]});const f=await frames(await handler(request({mode:"chat_stream",text:"hello"})));assert.deepEqual(f,[{delta:"partial"},{error:"Voice response interrupted or unavailable."}]);});
test("stream error before provider connection retains HTTP failure",async()=>{const {handler}=harness({providerError:true});assert.equal((await handler(request({mode:"chat_stream",text:"hello"}))).status,502);});
test("stream memory stays opt-in",async()=>{const {handler,calls}=harness();await frames(await handler(request({mode:"chat_stream",text:"hello"})));assert.ok(!calls.some(c=>c.url.includes("/memories?")));});

test("optional fast voice route uses the configured smaller model, Ultra retained for multilingual and plans",async()=>{const {handler,calls}=harness({env:{NVIDIA_FAST_MODEL:"nvidia/nemotron-3-nano-30b-a3b"}});await frames(await handler(request({mode:"chat_stream",text:"hello"})));await frames(await handler(request({mode:"chat_stream",text:"नमस्ते"})));await handler(request({mode:"plan",text:"open calendar"}));const models=calls.filter(x=>x.url.includes("/chat/completions")).map(x=>JSON.parse(x.init.body).model);assert.deepEqual(models,["nvidia/nemotron-3-nano-30b-a3b","test-model","test-model"]);});

test("default stream model is the verified primary rather than an unverified fast model",async()=>{const {handler,calls}=harness();await frames(await handler(request({mode:"chat_stream",text:"hello"})));const b=JSON.parse(calls.find(x=>x.url.includes("/chat/completions")).init.body);assert.equal(b.model,"test-model");});
