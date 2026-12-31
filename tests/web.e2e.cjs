const { chromium }=require("playwright");
const assert=require("node:assert/strict");const path=require("node:path");const {pathToFileURL}=require("node:url");
(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH||"/usr/bin/chromium",headless:true,args:["--no-sandbox"]});
 const page=await browser.newPage({viewport:{width:1280,height:900}});const errors=[];page.on("pageerror",e=>errors.push(e.message));let checks=0;
 const expect=async(locator,text)=>{await locator.waitFor();for(let i=0;i<40;i++){if((await locator.textContent()).includes(text)){checks++;return;}await page.waitForTimeout(100)}throw Error("Expected "+text+" in "+await locator.textContent())};
 const command=async text=>{await page.locator("#command").fill(text);await page.locator("#commandForm button").click()};
 const tab=async name=>page.locator('[data-tab="'+name+'"]').click();
 try{
  await page.goto(pathToFileURL(path.resolve(__dirname,"../web/index.html")).href);
  await tab("settings");await page.locator("#spoken").uncheck();await tab("assistant");
  await expect(page.locator("#reply"),"Ready to receive");
  await command("remember My meeting is at nine");await expect(page.locator("#reply"),"Memory saved in this browser");
  await command("recall meeting");await expect(page.locator("#reply"),"My meeting is at nine");
  await tab("memory");await expect(page.locator("#memories"),"My meeting is at nine");
  await page.locator("#memorySearch").fill("not-found");await expect(page.locator("#memories"),"No saved items");
  await page.locator("#memorySearch").clear();await expect(page.locator("#memories"),"My meeting is at nine");
  await tab("skills");await page.locator("#skillInput").fill("Focus: recall; timer 1 second");await page.locator("#proposeSkill").click();await expect(page.locator("#planTitle"),"Approve skill: Focus");await page.locator("#planAccept").click();await expect(page.locator("#reply"),"Skill saved");
  await tab("skills");await expect(page.locator("#skillList"),"Focus");
  await page.locator("#skillList button").filter({hasText:"Run"}).click();await expect(page.locator("#planTitle"),"Run Focus");await page.locator("#planAccept").click();await expect(page.locator("#reply"),"My meeting is at nine");
  await page.locator("#planAccept").click();await expect(page.locator("#reply"),"Page timer started");await expect(page.locator("#reply"),"timer has finished");
  await command("open WhatsApp");await expect(page.locator("#reply"),"requires the native JARVIS project");
  await tab("memory");page.once("dialog",d=>d.accept());await page.locator("#memories button").filter({hasText:"Delete"}).click();await expect(page.locator("#memories"),"No saved items");
  // Mocked Supabase responses: no external network or real credentials.
  await page.route("https://test.supabase.co/**",async route=>{const req=route.request();let body;if(req.method()==="OPTIONS")return route.fulfill({status:204,headers:{"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"*","Access-Control-Allow-Methods":"GET,POST,DELETE,OPTIONS"}});
   if(req.url().includes("auth/v1/token"))body={user:{id:"test-account"},access_token:"fake-token",expires_in:3600};
   else if(req.url().includes("/rpc/jarvis_access"))body=true;
   else if(req.url().includes("functions/v1/jarvis"))body={reply:"Here is the proposed native plan.",actions:[{type:"open_app",arg:"Calendar"}]};
   else if(req.url().includes("rest/v1/memories"))body=[{id:"test-memory",content:"Cloud-only memory"}];else body=[];
   await route.fulfill({status:200,contentType:"application/json",headers:{"Access-Control-Allow-Origin":"*"},body:JSON.stringify(body)});
  });
  await tab("settings");await page.locator("#url").fill("https://test.supabase.co");await page.locator("#key").fill("sb_publishable_test");await page.locator("#email").fill("test@example.invalid");await page.locator("#password").fill("test-password");await page.locator("#login").click();await expect(page.locator("#cloudNote"),"Signed in");
  await tab("memory");await expect(page.locator("#memories"),"Cloud-only memory");await tab("assistant");await command("Plan my morning");await expect(page.locator("#planSteps"),"open app — Calendar");assert.equal(await page.locator("#planAccept").isDisabled(),true);checks++;
  await page.locator("#planCancel").click();await tab("settings");await page.locator("#logout").click();await expect(page.locator("#cloudNote"),"Signed out");await tab("assistant");
  if(process.env.JARVIS_SCREENSHOT_DIR){await page.screenshot({path:process.env.JARVIS_SCREENSHOT_DIR+"/desktop.png",fullPage:true});}
  await page.setViewportSize({width:390,height:844});await page.reload();assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true);checks++;
  if(process.env.JARVIS_SCREENSHOT_DIR)await page.screenshot({path:process.env.JARVIS_SCREENSHOT_DIR+"/mobile.png",fullPage:true});
  assert.deepEqual(errors,[]);checks++;
  console.log(checks+" browser end-to-end checks passed (local features and mocked cloud)");
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
