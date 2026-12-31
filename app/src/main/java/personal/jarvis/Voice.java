package personal.jarvis;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.*;

/** Warm TTS engine, streamed phrase queue, cancel-safe callbacks. All public mutation is on main. */
final class Voice {
 private final Context ctx;private final Handler main=new Handler(Looper.getMainLooper());
 private TextToSpeech tts;private boolean ready=false,failed=false,ended=true,first=true;private int turn=0;
 private final Set<String> pending=new LinkedHashSet<>();private final ArrayDeque<String> waiting=new ArrayDeque<>();
 private Runnable done,firstAudio;private String configured="",buffer="";
 private volatile String echo="";
 Voice(Context c){ctx=c;tts=new TextToSpeech(c,status->main.post(()->{
  ready=status==TextToSpeech.SUCCESS;
  if(ready){tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());configure();drain();}
  else {failed=true;waiting.clear();finishIfReady();}
 }));
 tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
  public void onStart(String id){main.post(()->{if(pending.contains(id)&&first){first=false;Runnable f=firstAudio;firstAudio=null;if(f!=null)f.run();}});}
  public void onDone(String id){main.post(()->finish(id));}
  public void onError(String id){main.post(()->finish(id));}
 });}
 private void configure(){
  if(!ready)return;
  android.content.SharedPreferences pref=ctx.getSharedPreferences("settings",0);
  String lang=pref.getString("language","en-GB"),selected=pref.getString("voice","");
  boolean online=pref.getBoolean("voice_network",false);
  String sig=lang+"|"+selected+"|"+online;if(sig.equals(configured))return;configured=sig;
  Locale loc=Locale.forLanguageTag(lang);if(tts.setLanguage(loc)<0){loc=Locale.UK;tts.setLanguage(loc);}
  android.speech.tts.Voice best=null;
  Set<android.speech.tts.Voice> voices=tts.getVoices();
  if(voices!=null)for(android.speech.tts.Voice v:voices){
   if(!v.getLocale().getLanguage().equals(loc.getLanguage())||(!online&&v.isNetworkConnectionRequired()))continue;
   if(v.getName().equals(selected)){best=v;break;}
   int score=v.getQuality()*4-v.getLatency()+(v.getLocale().getCountry().equals(loc.getCountry())?3000:0);
   if(best==null||score>best.getQuality()*4-best.getLatency()+(best.getLocale().getCountry().equals(loc.getCountry())?3000:0))best=v;
  }
  if(best!=null)tts.setVoice(best);tts.setPitch(.95f);tts.setSpeechRate(1.03f);
 }
 List<String> voices(){List<String> names=new ArrayList<>();if(ready&&tts.getVoices()!=null)for(android.speech.tts.Voice v:tts.getVoices())if(v.getLocale().getLanguage().equals("en"))names.add(v.getName()+" | "+v.getLocale()+(v.isNetworkConnectionRequired()?" · online":" · offline"));Collections.sort(names);return names;}
 boolean busy(){return !ended||!pending.isEmpty()||!waiting.isEmpty();}
 String echoText(){return echo;}
 void speak(String msg,Runnable finished){speak(msg,finished,null);}
 void speak(String msg,Runnable finished,Runnable started){begin(finished,started);append(msg);end();}
 void begin(Runnable finished,Runnable started){
  stop();done=finished;firstAudio=started;first=true;ended=false;configure();
 }
 void append(String text){
  if(ended||text==null||text.isEmpty())return;
  buffer+=text;flush(false);
 }
 private void flush(boolean finalChunk){
  // Emit a short phrase early; later chunks favour natural phrasing and a bounded queue.
  while(!buffer.isEmpty()){int n=VoiceTurn.boundary(buffer,echo.isEmpty(),finalChunk);if(n==0)break;
   String piece=buffer.substring(0,n).trim();buffer=buffer.substring(n);
   if(!piece.isEmpty()){if(piece.length()>3500)piece=piece.substring(0,3500);waiting.add(piece);echo=(echo+" "+piece);if(echo.length()>1600)echo=echo.substring(echo.length()-1600);}}
  drain();
 }
 void end(){if(ended)return;flush(true);ended=true;if(failed)waiting.clear();else if(!ready&&!waiting.isEmpty()){int t=turn;main.postDelayed(()->{if(turn==t&&!ready){waiting.clear();finishIfReady();}},5000);}finishIfReady();}
 private void drain(){
  if(failed){waiting.clear();finishIfReady();return;}if(!ready)return;configure();
  while(!waiting.isEmpty()){String piece=waiting.removeFirst(),id=turn+"-"+UUID.randomUUID();pending.add(id);
   if(tts.speak(piece,TextToSpeech.QUEUE_ADD,null,id)==TextToSpeech.ERROR)pending.remove(id);
   else main.postDelayed(()->finish(id),Math.min(180000,Math.max(35000,echo.length()*120L)));
  }
  finishIfReady();
 }
 private void finish(String id){if(!pending.remove(id))return;finishIfReady();}
 private void finishIfReady(){
  if(!ended||!pending.isEmpty()||!waiting.isEmpty())return;
  Runnable f=done;done=null;firstAudio=null;if(f!=null)f.run();
 }
 void stop(){turn++;ended=true;pending.clear();waiting.clear();buffer="";echo="";done=null;firstAudio=null;if(tts!=null)tts.stop();}
}
