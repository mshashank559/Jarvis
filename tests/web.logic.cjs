const fs=require("node:fs"),vm=require("node:vm"),assert=require("node:assert/strict"),{webcrypto}=require("node:crypto");
const markup=fs.readFileSync(require("node:path").join(__dirname,"../web/index.html"),"utf8");
const code=markup.match(/<script>([\s\S]+)<\/script>/)[1];
class El{
 constructor(tag="div"){this.tagName=tag;this.children=[];this.value="";this.checked=false;this.hidden=false;this.disabled=false;this.dataset={};this.classList={toggle(){}};this._text="";}
 set textContent(s){this._text=String(s);this.children=[]}get textContent(){return this._text+this.children.map(e=>typeof e==="string"?e:e.textContent).join("")}
 append(...children){this.children.push(...children)}replaceChildren(...children){this.children=children;this._text=""}
 add(child){this.append(child)}get firstChild(){const self=this;return {remove(){self.children.shift()}}}
 setAttribute(k,v){this[k]=v}
}
const elements=new Map([...markup.matchAll(/\bid="([^"]+)"/g)].map(m=>[m[1],new El()]));
const mem=new Map(), tabs=["assistant","memory","skills","settings"].map(id=>elements.get(id));
const nav=tabs.map((e,i)=>Object.assign(new El("button"),{dataset:{tab:["assistant","memory","skills","settings"][i]}}));
const document={getElementById:id=>elements.get(id),querySelectorAll:query=>query===".section"?tabs:query===".nav button"?nav:[],createElement:tag=>new El(tag)};
elements.get("language").value="en-GB";
const fetchCalls=[];let nvidiaConfigured=false;let cloudRows=[{id:"1",content:"Remote saved fact"}];
const mockedFetch=async(url,init)=>{fetchCalls.push({url,init});let obj;
 if(url.includes("auth/v1/token"))obj={user:{id:"test-user"},access_token:"fake-access",expires_in:3600};
 else if(url.includes("/rpc/jarvis_access"))obj=true;
 else if(url.includes("functions/v1/jarvis")){const mode=JSON.parse(init.body).mode;obj=mode==="status"?{configured:nvidiaConfigured,model:"test"}:mode==="chat"?{reply:"JARVIS READY",actions:[]}:{reply:"Native plan",actions:[{type:"open_app",arg:"Calendar"}]};}
 else if(url.includes("/rest/v1/memories"))obj=cloudRows;else obj=[];
 return new Response(JSON.stringify(obj),{status:200});
};
const env={document,console,crypto:webcrypto,URL,AbortSignal,fetch:mockedFetch,Response,JSON,Date,Math,setTimeout,clearTimeout,setInterval,clearInterval,localStorage:{getItem:k=>mem.get(k)||null,setItem:(k,v)=>mem.set(k,v)},confirm:()=>true,prompt:()=>null,alert:x=>{throw Error(x)},Option:function(text,value){return Object.assign(new El("option"),{textContent:text,value})}};env.window=env;env.open=()=>null;
const ctx=vm.createContext(env);vm.runInContext(code,ctx);
const run=x=>vm.runInContext(x,ctx);const txt=id=>elements.get(id).textContent;let n=0;const check=(x)=>{assert.ok(x);n++};
(async()=>{
 await run('submit("remember My review is Friday")');check(txt("reply").includes("saved in this browser"));
 await run('submit("recall review")');check(txt("reply").includes("My review is Friday"));
 check((await run('records("memories")')).length===1);
 await run('learn("Focus: recall; timer 1 second")');check(txt("planTitle").includes("Approve skill: Focus"));
 await elements.get("planAccept").onclick();check(txt("reply").includes("Skill saved"));
 const skills=await run('records("skills")');check(skills.length===1&&skills[0].approved);
 run('showPlan([{type:"open_app",arg:"Calendar"}],"Native task","run")');check(elements.get("planAccept").disabled);
 run('closePlan()');await run('submit("open WhatsApp")');check(txt("reply").includes("requires the native"));
 await run('submit("timer 1 second")');check(txt("reply").includes("Page timer started"));await new Promise(r=>setTimeout(r,1150));check(txt("reply").includes("timer has finished"));
 elements.get("url").value="https://test.supabase.co";elements.get("key").value="sb_publishable_test";elements.get("email").value="test@example.invalid";elements.get("password").value="fake";
 await elements.get("login").onclick();check(txt("cloudNote").includes("Signed in"));check(elements.get("password").value==="");
 await elements.get("testAI").onclick();check(txt("cloudNote").includes("NVIDIA secret is not configured"));
 nvidiaConfigured=true;await elements.get("testAI").onclick();check(txt("cloudNote").includes("Live AI check: JARVIS READY"));
 const remote=await run('records("memories")');check(remote[0].content==="Remote saved fact");
 await run('submit("plan my day")');check(txt("planSteps").includes("Calendar"));check(elements.get("planAccept").disabled);
 check(fetchCalls.some(r=>r.url.includes("/functions/v1/jarvis")&&r.init.headers.Authorization==="Bearer fake-access"));
 elements.get("logout").onclick();check((await run('records("memories")'))[0].content==="My review is Friday");
 console.log(n+" web console logic checks passed with mocked DOM and network");
})().catch(e=>{console.error(e);process.exitCode=1});
