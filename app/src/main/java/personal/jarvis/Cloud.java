package personal.jarvis;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.regex.Pattern;

/** HTTPS only. The provider secret lives on the Edge Function, never on the phone. */
final class Cloud {
 private final SharedPreferences prefs;
 private static final String KEY_ALIAS="jarvis.cloud.session.v1";
 private String access=""; private volatile String refresh="",uid="";
 private long expires=0;
 Cloud(Context c){prefs=c.getSharedPreferences("cloud",0);restore();}
 String url(){return prefs.getString("url",ProjectConfig.URL);}
 String publicKey(){return prefs.getString("public",ProjectConfig.PUBLISHABLE_KEY);}
 String owner(){return uid.isEmpty()?"local":uid;}
 boolean signedIn(){return !uid.isEmpty()&&!refresh.isEmpty();}
 boolean configured(){return !url().isEmpty()&&!publicKey().isEmpty();}
 synchronized void configure(String base,String key)throws Exception{
  base=base.trim().replaceAll("/+$","");
  URI u=URI.create(base);
  if(!"https".equals(u.getScheme())||u.getHost()==null||!u.getHost().endsWith(".supabase.co")||u.getPort()!=-1||u.getUserInfo()!=null||!u.getPath().isEmpty()||u.getQuery()!=null||u.getFragment()!=null)throw new Exception("Use your https://project.supabase.co URL.");
  if(!(key.startsWith("sb_publishable_")||key.startsWith("eyJ"))||key.length()>2000)throw new Exception("Use the publishable key, never the secret key.");
  // Legacy JWT must explicitly be anon, not service_role.
  if(key.startsWith("eyJ")) {String[] p=key.split("\\.");if(p.length!=3||!"anon".equals(new JSONObject(new String(Base64.decode(p[1],Base64.URL_SAFE|Base64.NO_WRAP),StandardCharsets.UTF_8)).optString("role")))throw new Exception("Legacy key must have anon role.");}
  if(!base.equals(url())||!key.equals(publicKey())) signOut();
  prefs.edit().putString("url",base).putString("public",key).apply();
 }
 synchronized void signIn(String email,String password)throws Exception{
  if(!configured())throw new Exception("Configure Supabase first.");
  JSONObject b=new JSONObject().put("email",email).put("password",password);
  JSONObject session=new JSONObject(request("POST","/auth/v1/token?grant_type=password",b,null,null));
  String nextAccess=session.getString("access_token");
  try{
   if(!"true".equals(request("POST","/rest/v1/rpc/jarvis_access",new JSONObject(),nextAccess,null).trim()))throw new Exception("This account has not been enrolled as the JARVIS owner yet.");
   applySession(session); // Persist only an owner-verified session.
  }catch(Exception e){try{request("POST","/auth/v1/logout?scope=local",null,nextAccess,null);}catch(Exception ignored){}signOut();throw e;}
 }
 synchronized void signOut(){access="";refresh="";uid="";expires=0;prefs.edit().remove("session").apply();}
 synchronized boolean logout(){
  boolean revoked=true;
  try{if(signedIn())request("POST","/auth/v1/logout?scope=local",null,bearer(),null);}
  catch(Exception e){revoked=false;}
  finally{signOut();}
  return revoked;
 }
 private static final class HttpFailure extends IOException {
  final int status;
  HttpFailure(int status,String message){super(message);this.status=status;}
 }
 private void applySession(JSONObject o)throws Exception{
  String nextAccess=o.getString("access_token"),nextRefresh=o.getString("refresh_token"),nextOwner=o.getJSONObject("user").getString("id");
  access=nextAccess;refresh=nextRefresh;uid=nextOwner;expires=System.currentTimeMillis()+o.optLong("expires_in",3600)*1000;
  persist();
 }
 private synchronized String bearer()throws Exception{
  if(!signedIn())throw new Exception("Sign in to Supabase first.");
  if(System.currentTimeMillis()+60000>=expires){
   try{applySession(new JSONObject(request("POST","/auth/v1/token?grant_type=refresh_token",new JSONObject().put("refresh_token",refresh),null,null)));}
   catch(HttpFailure e){if(e.status==400||e.status==401||e.status==403)signOut();throw e;}
  }
  return access;
 }
 private SecretKey key()throws Exception{
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  if(store.containsAlias(KEY_ALIAS))return (SecretKey)store.getKey(KEY_ALIAS,null);
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
  return gen.generateKey();
 }
 private void persist()throws Exception{
  JSONObject j=new JSONObject().put("a",access).put("r",refresh).put("u",uid).put("e",expires);
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());
  String value=Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(cipher.doFinal(j.toString().getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
  prefs.edit().putString("session",value).apply();
 }
 private void restore(){try{
  String raw=prefs.getString("session","");if(raw.isEmpty())return;String[] s=raw.split(":");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(s[0],Base64.NO_WRAP)));
  JSONObject o=new JSONObject(new String(c.doFinal(Base64.decode(s[1],Base64.NO_WRAP)),StandardCharsets.UTF_8));
  access=o.getString("a");refresh=o.getString("r");uid=o.getString("u");expires=o.getLong("e");
 }catch(Exception e){signOut();}}
 synchronized String request(String method,String path,JSONObject data,String token,String prefer)throws Exception{
  if(!configured()||!path.startsWith("/")||path.startsWith("//"))throw new Exception("Cloud not configured.");
  HttpURLConnection c=(HttpURLConnection)new URL(url()+path).openConnection();
  c.setInstanceFollowRedirects(false);c.setRequestMethod(method);c.setConnectTimeout(12000);c.setReadTimeout(65000);
  c.setRequestProperty("apikey",publicKey());c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Accept","application/json");
  if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
  if(prefer!=null)c.setRequestProperty("Prefer",prefer);
  try{
   if(data!=null){c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(data.toString().getBytes(StandardCharsets.UTF_8));}}
   int status=c.getResponseCode();InputStream stream=status>=200&&status<300?c.getInputStream():c.getErrorStream();
   String body="";if(stream!=null)try(InputStream in=stream;ByteArrayOutputStream buffer=new ByteArrayOutputStream()){
    byte[] bytes=new byte[4096];int count;while((count=in.read(bytes))!=-1){if(buffer.size()+count>4000000)throw new IOException("Response too large");buffer.write(bytes,0,count);}body=buffer.toString("UTF-8");
   }
   if(status<200||status>=300){String message="Cloud request failed ("+status+").";try{JSONObject err=new JSONObject(body);String m=err.optString("error",err.optString("msg",""));if(m.length()>0&&m.length()<180)message=m;}catch(Exception ignored){}throw new HttpFailure(status,message);}
   return body;
  }finally{c.disconnect();}
 }
 /** One cancelable text-only stream; no action data is accepted by this transport. */
 final class StreamCall {
  private volatile HttpURLConnection connection;private volatile boolean cancelled=false;
  void cancel(){cancelled=true;HttpURLConnection c=connection;if(c!=null)c.disconnect();}
  void run(String text,String history,boolean useMemory,java.util.function.Consumer<String> onDelta)throws Exception{
   final String token,base,api;
   synchronized(Cloud.this){if(cancelled)return;token=bearer();base=url();api=publicKey();}
   if(cancelled)return;
   HttpURLConnection c=(HttpURLConnection)new URL(base+"/functions/v1/jarvis").openConnection();connection=c;
   try{
    if(cancelled)return;c.setInstanceFollowRedirects(false);c.setRequestMethod("POST");c.setConnectTimeout(10000);c.setReadTimeout(55000);
    c.setRequestProperty("apikey",api);c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Accept","application/x-ndjson");c.setDoOutput(true);
    byte[] b=new JSONObject().put("mode","chat_stream").put("text",text).put("history",history).put("use_memory",useMemory).toString().getBytes(StandardCharsets.UTF_8);
    try(OutputStream out=c.getOutputStream()){out.write(b);}
    int status=c.getResponseCode();if(status!=200)throw new IOException("Voice gateway failed ("+status+").");
    String type=c.getContentType();if(type==null||!type.contains("application/x-ndjson"))throw new IOException("Voice streaming unavailable.");
    boolean done=false;int count=0;
    try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
     String line;while(!cancelled&&(line=in.readLine())!=null){
      if(line.length()>24000)throw new IOException("Voice response too large.");if(line.isBlank())continue;
      JSONObject frame=new JSONObject(line);if(frame.has("error"))throw new IOException(frame.optString("error","Voice response interrupted."));
      if(frame.optBoolean("done",false)){done=true;break;}
      String delta=frame.optString("delta","");count+=delta.length();if(count>4000)throw new IOException("Voice response too large.");
      if(!cancelled&&!delta.isEmpty())onDelta.accept(delta);
     }
    }
    if(!cancelled&&!done)throw new IOException("Voice response ended unexpectedly.");
   }finally{connection=null;c.disconnect();}
  }
 }
 StreamCall newStreamCall(){return new StreamCall();}
 synchronized JSONObject ai(String mode,String text,String history,boolean useMemory)throws Exception{
  return new JSONObject(request("POST","/functions/v1/jarvis",new JSONObject().put("mode",mode).put("text",text).put("history",history).put("use_memory",useMemory),bearer(),null));
 }
 synchronized void embed(String id)throws Exception {request("POST","/functions/v1/jarvis",new JSONObject().put("mode","embed").put("id",id),bearer(),null);}
 synchronized JSONArray list(String table)throws Exception{
  if(!table.equals("memories")&&!table.equals("skills"))throw new Exception("Unknown table");
  JSONArray all=new JSONArray();
  for(int offset=0;offset<10000;offset+=250){JSONArray page=new JSONArray(request("GET","/rest/v1/"+table+"?select="+(table.equals("memories")?"id,content,updated_at":"id,name,workflow,approved,updated_at")+"&order=id&limit=250&offset="+offset,null,bearer(),null));for(int i=0;i<page.length();i++)all.put(page.get(i));if(page.length()<250)return all;}
  throw new Exception("Cloud collection exceeds sync limit; no local replacement performed.");
 }
 synchronized void upsert(String table,JSONObject record)throws Exception{request("POST","/rest/v1/"+table+"?on_conflict=id",record,bearer(),"resolution=merge-duplicates,return=minimal");}
 synchronized void delete(String table,String id)throws Exception{if(!Pattern.matches("[0-9a-fA-F-]{36}",id))throw new Exception("Invalid id");request("DELETE","/rest/v1/"+table+"?id=eq."+id,null,bearer(),"return=minimal");}
}
