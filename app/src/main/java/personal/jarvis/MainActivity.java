package personal.jarvis;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
 private Controller core;private TextView status,reply,cloudStatus,log;private LinearLayout page;private ScrollView scroll;private EditText command;private Orbit orbit;private int screen=0;
 private static final int LOGIN_SCREEN=4;private boolean loginBusy=false;
 @Override public void onCreate(Bundle b){super.onCreate(b);Ui.shell(this);core=Controller.get(this);if(core.cloud.signedIn()){enterAssistant();if(Intent.ACTION_ASSIST.equals(getIntent().getAction()))startMic("LISTEN");}else loginScreen();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(Intent.ACTION_ASSIST.equals(i.getAction())){if(core.cloud.signedIn()){dashboard();startMic("LISTEN");}else if(screen!=LOGIN_SCREEN)loginScreen();}}
 private void enterAssistant(){dashboard();if(Build.VERSION.SDK_INT>=33&&!has(Manifest.permission.POST_NOTIFICATIONS)&&!getPreferences(0).getBoolean("notification_prompted",false)){getPreferences(0).edit().putBoolean("notification_prompted",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},80);}}
 private void loginScreen(){
  screen=LOGIN_SCREEN;
  ScrollView root=new ScrollView(this);root.setFillViewport(true);root.setBackgroundColor(Ui.BG);
  LinearLayout content=Ui.col(this);content.setGravity(Gravity.CENTER);content.setPadding(Ui.dp(this,24),Ui.dp(this,32),Ui.dp(this,24),Ui.dp(this,32));root.addView(content);
  TextView brand=Ui.title(this,"JARVIS",36);brand.setLetterSpacing(.18f);brand.setGravity(Gravity.CENTER);brand.setTextColor(Ui.CYAN);Ui.add(content,brand,0);
  TextView intro=Ui.label(this,"Your personal assistant",16,Ui.MUTED);intro.setGravity(Gravity.CENTER);Ui.add(content,intro,6);
  LinearLayout form=card();Ui.add(form,Ui.title(this,"Welcome, sir.",24),0);Ui.add(form,Ui.label(this,"Sign in with your JARVIS account. Your session will be remembered securely on this device.",14,Ui.MUTED),8);
  EditText email=Ui.field(this,"Email address");email.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setAutofillHints(View.AUTOFILL_HINT_EMAIL_ADDRESS);Ui.add(form,email,18);
  EditText pw=Ui.field(this,"Password");pw.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);pw.setSaveEnabled(false);pw.setAutofillHints(View.AUTOFILL_HINT_PASSWORD);pw.setImeOptions(EditorInfo.IME_ACTION_GO);Ui.add(form,pw,10);
  TextView note=Ui.label(this,"",13,Ui.MUTED);note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  Button sign=Ui.button(this,"Sign in",()->{},true);
  sign.setOnClickListener(v->{
   if(loginBusy)return;String account=email.getText().toString().trim(),password=pw.getText().toString();
   if(account.isEmpty()||password.isEmpty()){note.setText("Enter your email and password.");return;}
   loginBusy=true;sign.setEnabled(false);sign.setText("Signing in…");note.setText("Connecting securely…");pw.setText("");
   core.cloudTask("sign_in",core.cloud.url(),core.cloud.publicKey(),account,password,(ok,msg)->{
    loginBusy=false;if(isDestroyed()||isFinishing())return;
    if(ok&&core.cloud.signedIn()){enterAssistant();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    else{sign.setEnabled(true);sign.setText("Sign in");note.setText(msg);}
   });
  });
  pw.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_GO){sign.performClick();return true;}return false;});Ui.add(form,sign,14);Ui.add(form,note,8);Ui.add(content,form,25);
  setContentView(root);
 }
 @Override public void onResume(){super.onResume();core.attach(this);}
 @Override public void onPause(){core.detach(this);super.onPause();}
 private boolean has(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
 private void permission(String p){if(!has(p))requestPermissions(new String[]{p},81);else Toast.makeText(this,"Permission already granted",Toast.LENGTH_SHORT).show();}
 private void frame(String title){
  LinearLayout base=Ui.col(this);base.setBackgroundColor(Ui.BG);base.setPadding(Ui.dp(this,16),Ui.dp(this,12),Ui.dp(this,16),Ui.dp(this,10));
  LinearLayout head=Ui.row(this);TextView logo=Ui.title(this,"JARVIS",27);logo.setTextColor(Ui.CYAN);logo.setLetterSpacing(.17f);head.addView(logo,new LinearLayout.LayoutParams(0,-2,1));TextView tag=Ui.label(this,"PERSONAL INTELLIGENCE",10,Ui.MUTED);head.addView(tag);Ui.add(base,head,0);
  scroll=new ScrollView(this);scroll.setFillViewport(true);page=Ui.col(this);page.setPadding(Ui.dp(this,2),Ui.dp(this,5),Ui.dp(this,2),Ui.dp(this,10));scroll.addView(page);base.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout nav=Ui.row(this);
  String[] navs={"Assistant","Memory","Skills","Settings"};Runnable[] r={this::dashboard,this::memory,this::skills,this::settings};
  for(int k=0;k<navs.length;k++){Button b=Ui.button(this,navs[k],r[k],screen==k);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1);p.setMargins(2,0,2,0);nav.addView(b,p);}
  Ui.add(base,nav,8);setContentView(base);
 }
 private LinearLayout card(){LinearLayout l=Ui.col(this);l.setPadding(Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16),Ui.dp(this,14));l.setBackground(Ui.bg(this,Ui.PANEL,Ui.STROKE,18));return l;}
 private void dashboard(){
  screen=0;frame("Assistant");LinearLayout hero=card();TextView h=Ui.label(this,"SYSTEM  /  LIVE",11,Ui.MUTED);h.setLetterSpacing(.12f);Ui.add(hero,h,0);
  orbit=new Orbit();hero.addView(orbit,new LinearLayout.LayoutParams(-1,Ui.dp(this,182)));
  status=Ui.title(this,core.state(),19);status.setGravity(Gravity.CENTER);status.setTextColor(Ui.CYAN);Ui.add(hero,status,1);
  cloudStatus=Ui.label(this,"",12,Ui.MUTED);cloudStatus.setGravity(Gravity.CENTER);Ui.add(hero,cloudStatus,7);Ui.add(page,hero,10);
  reply=Ui.label(this,core.last(),16,Ui.TEXT);reply.setPadding(Ui.dp(this,12),Ui.dp(this,8),Ui.dp(this,12),Ui.dp(this,8));Ui.add(page,reply,10);
  command=Ui.field(this,"Ask or give an instruction");command.setImeOptions(EditorInfo.IME_ACTION_SEND);command.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_SEND){send();return true;}return false;});Ui.add(page,command,6);
  LinearLayout actions=Ui.row(this);Button speak=Ui.button(this,"Speak",()->startMic("LISTEN"),true);Button send=Ui.button(this,"Send",this::send,false);Button stop=Ui.button(this,"Stop",()->core.submit("stop"),false);for(Button b:new Button[]{speak,send,stop}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1);p.setMargins(3,0,3,0);actions.addView(b,p);}Ui.add(page,actions,10);
  LinearLayout wake=card();Ui.add(wake,Ui.title(this,"Hands-free standby",17),0);Ui.add(wake,Ui.label(this,"Say “Hey Jarvis” after enabling. The microphone notification stays visible.",13,Ui.MUTED),5);Ui.add(wake,Ui.button(this,AssistantService.active==null?"Enable wake word":"Enable / restart wake word",()->startMic("ENABLE"),false),12);Ui.add(wake,Ui.button(this,"Disable background microphone",()->{stopService(new Intent(this,AssistantService.class));core.status("Standby");},false),7);Ui.add(page,wake,14);
  Ui.add(page,Ui.title(this,"Quick actions",17),16);String[] items={"Open camera","Show memories","List alarms","Morning briefing","Open gallery","List skills"};for(int i=0;i<items.length;i+=2){LinearLayout row=Ui.row(this);for(int j=i;j<i+2;j++){String x=items[j];Button b=Ui.button(this,x,()->core.submit(x),false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,44),1);p.setMargins(3,0,3,0);row.addView(b,p);}Ui.add(page,row,7);}
  Ui.add(page,Ui.title(this,"Session activity",17),17);log=Ui.label(this,"",12,Ui.MUTED);log.setTextIsSelectable(true);Ui.add(page,log,7);refresh();
 }
 private void send(){String v=command.getText().toString().trim();if(!v.isEmpty()){command.setText("");core.submit(v);}}
 private void startMic(String action){
  if(!has(Manifest.permission.RECORD_AUDIO)){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},82);Toast.makeText(this,"After allowing microphone, tap again to begin.",Toast.LENGTH_SHORT).show();return;}
  try{startForegroundService(new Intent(this,AssistantService.class).setAction(action));}catch(Exception e){core.status("Android blocked microphone start: "+e.getMessage());}
 }
 void refresh(){
  if(screen==LOGIN_SCREEN){if(!loginBusy&&core.cloud.signedIn())enterAssistant();return;}
  if(!core.cloud.signedIn()){loginScreen();return;}
  if(screen==0&&status!=null){status.setText(core.state());reply.setText(core.last());cloudStatus.setText((core.cloud.signedIn()?"Cloud account connected":"Local mode • AI not connected")+"  /  "+(AssistantService.active!=null?"Mic service on"+AssistantService.active.latencyLabel():"Mic off"));log.setText(String.join("\n\n",core.transcript()));if(orbit!=null)orbit.invalidate();}
 }
 private void memory(){
  screen=1;frame("Memory");Ui.add(page,Ui.title(this,"Your memory",28),14);Ui.add(page,Ui.label(this,"Only information you explicitly save is stored. Sign in to sync across devices.",14,Ui.MUTED),7);
  EditText e=Ui.field(this,"What should I remember?");Ui.add(page,e,16);Ui.add(page,Ui.button(this,"Save memory",()->{String value=e.getText().toString();e.setText("");dashboard();core.submit("remember "+value);},true),10);
  EditText q=Ui.field(this,"Find a memory");Ui.add(page,q,14);Ui.add(page,Ui.button(this,"Recall",()->{String s=q.getText().toString().trim();dashboard();core.submit(s.isEmpty()?"recall memories":"recall "+s);},false),8);
  Ui.add(page,Ui.button(this,"Sync cloud memories",()->{dashboard();core.cloudTask("sync","","","","");},false),9);
  Ui.add(page,Ui.label(this,"Saved items",15,Ui.CYAN),20);LinearLayout list=Ui.col(this);Ui.add(page,list,3);String owner=core.cloud.owner();
  core.io.execute(()->{List<MemoryStore.Row> rows=core.store.rows(owner,"memories",false);runOnUiThread(()->{if(screen!=1)return;if(rows.isEmpty())Ui.add(list,Ui.label(this,"No saved information.",14,Ui.MUTED),6);for(MemoryStore.Row row:rows){LinearLayout card=card();Ui.add(card,Ui.label(this,row.data(),16,Ui.TEXT),0);LinearLayout buttons=Ui.row(this);Button edit=Ui.button(this,"Edit",()->{EditText input=Ui.field(this,"New memory");input.setText(row.data());new AlertDialog.Builder(this).setTitle("Update memory").setView(input).setPositiveButton("Review",(d,w)->{dashboard();core.submit("update memory "+row.id()+" => "+input.getText());}).setNegativeButton("Cancel",null).show();},false);Button del=Ui.button(this,"Forget",()->{dashboard();core.submit("forget "+row.id());},false);buttons.addView(edit,new LinearLayout.LayoutParams(0,-2,1));buttons.addView(del,new LinearLayout.LayoutParams(0,-2,1));Ui.add(card,buttons,8);Ui.add(list,card,8);}});});
 }
 private void skills(){
  screen=2;frame("Skills");Ui.add(page,Ui.title(this,"Skill library",28),14);Ui.add(page,Ui.label(this,"Create a reusable, validated workflow. JARVIS will ask you to approve it before saving or executing it.",14,Ui.MUTED),8);
  EditText e=Ui.field(this,"e.g. Morning: open Calendar; search weather");e.setSingleLine(false);Ui.add(page,e,14);Ui.add(page,Ui.button(this,"Propose a new skill",()->{String s=e.getText().toString();dashboard();core.submit("learn skill "+s);},true),10);
  LinearLayout list=Ui.col(this);Ui.add(page,list,16);String owner=core.cloud.owner();core.io.execute(()->{List<MemoryStore.Row> rows=core.store.rows(owner,"skills",false);runOnUiThread(()->{if(screen!=2)return;for(MemoryStore.Row row:rows){LinearLayout card=card();Ui.add(card,Ui.title(this,row.name(),18),0);Ui.add(card,Ui.label(this,row.data(),12,Ui.MUTED),5);Ui.add(card,Ui.button(this,"Run skill",()->{dashboard();core.submit("run skill "+row.id());},true),8);Ui.add(card,Ui.button(this,"Delete skill",()->{dashboard();core.submit("delete skill "+row.id());},false),8);Ui.add(list,card,8);}if(rows.isEmpty())Ui.add(list,Ui.label(this,"No approved skills yet.",14,Ui.MUTED),5);});});
 }
 private void settings(){
  screen=3;frame("Settings");Ui.add(page,Ui.title(this,"Configuration",28),14);
  LinearLayout c=card();Ui.add(c,Ui.title(this,"Cloud account",18),0);Ui.add(c,Ui.label(this,"Supabase public configuration only. Your NVIDIA key is configured on the server.",13,Ui.MUTED),6);
  EditText url=Ui.field(this,"https://your-project.supabase.co");url.setText(core.cloud.url());Ui.add(c,url,10);
  EditText key=Ui.field(this,"Supabase publishable key");key.setText(core.cloud.publicKey());Ui.add(c,key,8);
  EditText email=Ui.field(this,"Account email");email.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);Ui.add(c,email,8);
  EditText pw=Ui.field(this,"Account password");pw.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);Ui.add(c,pw,8);
  Ui.add(c,Ui.button(this,"Connect and sign in",()->{String p=pw.getText().toString();pw.setText("");core.cloudTask("sign_in",url.getText().toString(),key.getText().toString(),email.getText().toString(),p);dashboard();},true),10);
  Ui.add(c,Ui.button(this,"Sync now",()->{dashboard();core.cloudTask("sync","","","","");},false),7);Ui.add(c,Ui.button(this,"Copy guest memory to my cloud account",()->new AlertDialog.Builder(this).setTitle("Copy explicitly saved guest items?").setMessage("Copies guest memories and approved skills to your signed-in account. Guest data is retained.").setNegativeButton("Cancel",null).setPositiveButton("Copy",(d,w)->{dashboard();core.cloudTask("transfer_guest","","","","");}).show(),false),7);Ui.add(c,Ui.button(this,"Sign out",()->{stopService(new Intent(this,AssistantService.class));core.cloudTask("sign_out","","","","",(ok,msg)->{if(isDestroyed()||isFinishing())return;loginScreen();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});},false),7);
  toggle(c,"Use saved memory as AI context","use_memory",false);toggle(c,"Enable semantic memory (server embedding model)","embeddings",false);toggle(c,"Suggest reusable skills after plans","suggest_skills",true);Ui.add(page,c,14);
  LinearLayout v=card();Ui.add(v,Ui.title(this,"Voice & language",18),0);Ui.add(v,Ui.label(this,"UK English is the default. JARVIS prefers higher-quality local voices; preview and select your preferred voice. Online voices may sound more natural but can add delay.",13,Ui.MUTED),5);
  EditText language=Ui.field(this,"BCP-47 language, e.g. en-GB or hi-IN");language.setText(getSharedPreferences("settings",0).getString("language","en-GB"));Ui.add(v,language,8);
  Ui.add(v,Ui.button(this,"Save language",()->{String s=language.getText().toString().trim();if(Locale.forLanguageTag(s).getLanguage().isEmpty()){Toast.makeText(this,"Enter a valid language tag",Toast.LENGTH_SHORT).show();return;}getSharedPreferences("settings",0).edit().putString("language",s).apply();Toast.makeText(this,"Language saved",Toast.LENGTH_SHORT).show();},false),7);
  Ui.add(v,Ui.button(this,"Choose installed English voice",()->{List<String> voices=core.voice.voices();if(voices.isEmpty()){Toast.makeText(this,"Install voices in Android text-to-speech settings",Toast.LENGTH_LONG).show();return;}new AlertDialog.Builder(this).setTitle("Select and preview voice").setItems(voices.toArray(new String[0]),(d,i)->{String n=voices.get(i).split(" \\| ",2)[0];getSharedPreferences("settings",0).edit().putString("voice",n).apply();core.say("Good day, sir. JARVIS at your service.");}).show();},false),7);
  Ui.add(v,Ui.button(this,"Preview voice",()->core.say("Good day, sir. All available systems are ready."),false),7);toggle(v,"Continue conversation for up to three follow-up turns","conversation",true);toggle(v,"Prefer on-device command recognition","offline_stt",true);toggle(v,"Hands-free interruption (device-dependent)","barge_in",true);toggle(v,"Allow online TTS voices (may be slower)","voice_network",false);toggle(v,"Auto-detect supported speech languages (Android 14+)","auto_language",false);Ui.add(page,v,14);
  LinearLayout p=card();Ui.add(p,Ui.title(this,"Phone permissions",18),0);
  Ui.add(p,Ui.button(this,"Microphone",()->permission(Manifest.permission.RECORD_AUDIO),false),8);
  Ui.add(p,Ui.button(this,"Notifications",()->permission(Manifest.permission.POST_NOTIFICATIONS),false),8);
  Ui.add(p,Ui.button(this,"Glowing screen overlay",()->openSetting(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true),false),8);
  Ui.add(p,Ui.button(this,"Read notifications on request",()->openSetting(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,false),false),8);
  Ui.add(p,Ui.button(this,"Enable screen control",()->openSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS,false),false),8);
  Ui.add(p,Ui.button(this,"Camera",()->permission(Manifest.permission.CAMERA),false),8);
  Ui.add(p,Ui.button(this,"Gallery photos",()->permission(Manifest.permission.READ_MEDIA_IMAGES),false),8);
  Ui.add(p,Ui.button(this,"Contacts",()->permission(Manifest.permission.READ_CONTACTS),false),8);
  Ui.add(p,Ui.button(this,"Direct calls",()->permission(Manifest.permission.CALL_PHONE),false),8);
  Ui.add(p,Ui.button(this,"Spoken exact alarms",()->openSetting(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,true),false),8);
  Ui.add(p,Ui.button(this,"Android default assistant settings",this::requestAssistantRole,false),8);
  Ui.add(p,Ui.button(this,"Battery optimization settings",()->openSetting(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,false),false),8);
  Ui.add(page,p,12);
 }
 private void toggle(LinearLayout p,String label,String name,boolean def){Switch s=new Switch(this);s.setText(label);s.setTextColor(Ui.TEXT);s.setChecked(getSharedPreferences("settings",0).getBoolean(name,def));s.setOnCheckedChangeListener((b,v)->getSharedPreferences("settings",0).edit().putBoolean(name,v).apply());Ui.add(p,s,11);}
 private void requestAssistantRole(){
  try{android.app.role.RoleManager manager=getSystemService(android.app.role.RoleManager.class);
   if(manager!=null&&manager.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)){
    if(manager.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT)){Toast.makeText(this,"JARVIS is the selected assistant.",Toast.LENGTH_SHORT).show();return;}
    startActivityForResult(manager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_ASSISTANT),93);return;
   }
  }catch(Exception ignored){}
  openSetting(Settings.ACTION_VOICE_INPUT_SETTINGS,false);
 }
 private void openSetting(String action,boolean pkg){try{Intent i=new Intent(action);if(pkg)i.setData(Uri.parse("package:"+getPackageName()));startActivity(i);}catch(Exception e){Toast.makeText(this,"Setting unavailable on this phone.",Toast.LENGTH_SHORT).show();}}
 private class Orbit extends View {
  Paint p=new Paint(3);Orbit(){super(MainActivity.this);setContentDescription("JARVIS status visual");}
  protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.78f;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(0xff285467);c.drawCircle(x,y,r,p);c.drawCircle(x,y,r*.78f,p);c.drawCircle(x,y,r*.52f,p);
   for(int i=0;i<48;i++){double a=i*Math.PI/24;float a1=r*.92f,a2=r*(i%4==0?1.06f:1.01f);p.setColor(i%4==0?Ui.CYAN:0xff356171);c.drawLine(x+(float)Math.cos(a)*a1,y+(float)Math.sin(a)*a1,x+(float)Math.cos(a)*a2,y+(float)Math.sin(a)*a2,p);}
   p.setColor(Ui.CYAN);p.setStrokeWidth(3);c.drawArc(x-r*.88f,y-r*.88f,x+r*.88f,y+r*.88f,-90,75,false,p);c.drawArc(x-r*.88f,y-r*.88f,x+r*.88f,y+r*.88f,90,75,false,p);p.setStyle(Paint.Style.FILL);p.setColor(0xff6be8f5);c.drawCircle(x,y,r*.22f,p);p.setColor(0xff123247);c.drawCircle(x,y,r*.15f,p);}
 }
}
