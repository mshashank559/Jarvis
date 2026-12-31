// Convert provider's SSE to a small, text-only NDJSON protocol. Never relay reasoning or tool calls.
function visible(raw,final=false){
 const lower=raw.toLowerCase();let out="",i=0;
 while(i<raw.length){
  const start=lower.indexOf("<think>",i);
  if(start<0){let tail=raw.slice(i);if(!final){for(let n=Math.min(6,tail.length);n>0;n--){if("<think>".startsWith(tail.slice(-n).toLowerCase())){tail=tail.slice(0,-n);break;}}}return out+tail;}
  out+=raw.slice(i,start);
  const end=lower.indexOf("</think>",start+7);
  if(end<0)return out;
  i=end+8;
 }
 return out;
}
export function relayChat(upstream,abort,headers={}){
 const reader=upstream.body.getReader();const decoder=new TextDecoder();const encoder=new TextEncoder();
 let cancelled=false;
 const body=new ReadableStream({
  async start(controller){
   let lines="",raw="",emitted="",ended=false;
   const send=obj=>{if(!cancelled)controller.enqueue(encoder.encode(JSON.stringify(obj)+"\n"));};
   function emit(final=false){
    const text=visible(raw,final).slice(0,4000);
    if(!text.startsWith(emitted))throw Error("invalid stream");
    const delta=text.slice(emitted.length);if(delta){send({delta});emitted=text;}
   }
   function line(line){
    if(!line.startsWith("data:"))return;
    const data=line.slice(5).trim();
    if(data==="[DONE]"){ended=true;return;}
    if(!data)return;
    const obj=JSON.parse(data);if(obj.error)throw Error("provider error");
    const piece=obj.choices?.[0]?.delta?.content;
    if(typeof piece==="string"){raw+=piece;if(raw.length>16000)throw Error("output limit");emit();}
   }
   try{
    while(!ended&&!cancelled){
     const {value,done}=await reader.read();if(done){lines+=decoder.decode();if(lines.trim())line(lines);break;}
     lines+=decoder.decode(value,{stream:true});if(lines.length>100000)throw Error("frame limit");
     let pos;while((pos=lines.indexOf("\n"))!==-1&&!ended){line(lines.slice(0,pos).replace(/\r$/,""));lines=lines.slice(pos+1);}
    }
    if(!cancelled){if(!ended)throw Error("stream ended early");emit(true);if(!emitted.trim())throw Error("empty response");send({done:true});controller.close();}
   }catch(e){if(!cancelled){send({error:"Voice response interrupted or unavailable."});controller.close();}}
   finally{try{await reader.cancel();}catch{}abort.abort();}
  },
  cancel(){cancelled=true;abort.abort();return reader.cancel().catch(()=>{});}
 });
 return new Response(body,{status:200,headers:{...headers,"Content-Type":"application/x-ndjson; charset=utf-8","Cache-Control":"no-store"}});
}
