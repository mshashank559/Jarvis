package personal.jarvis;
import android.app.*;
import android.content.*;
import android.media.*;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.NoiseSuppressor;
import android.os.*;
import android.speech.*;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Local wake model, microphone foreground service, short command recognition sessions. */
public class AssistantService extends Service {
 static AssistantService active;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private volatile boolean wakeRunning=false,bargeRunning=false,bargeCaptured=false,closed=false;
 private volatile AudioRecord record; private Model model;private Future<?> wakeTask;private volatile int generation=0;
 private SpeechRecognizer speech;private RimOverlay rim;private Controller core;
 private boolean continuous=false,recognizing=false,busy=false,networkFallback=false;private int speechFailures=0,followupBudget=0;private long endSpeechAt=0,lastLatency=-1;
 @Override public void onCreate(){super.onCreate();active=this;core=Controller.get(this);rim=new RimOverlay(this);Notifications.setup(this);}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  String action=intent==null?"":intent.getAction();
  if("STOP".equals(action)){stopSelf();return START_NOT_STICKY;}
  try{if(Build.VERSION.SDK_INT>=30)startForeground(21,Notifications.assistant(this,"Ready — listening only when enabled"),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);else startForeground(21,Notifications.assistant(this,"Ready"));}
  catch(Exception e){core.status("Microphone permission or foreground launch is required.");stopSelf();return START_NOT_STICKY;}
  if("LISTEN".equals(action)){beginConversation();listenNow();return START_NOT_STICKY;}
  if("ENABLE".equals(action)){continuous=true;startWake();return START_NOT_STICKY;}
  return START_NOT_STICKY;
 }
 private void notifyState(String s){getSystemService(NotificationManager.class).notify(21,Notifications.assistant(this,s));core.status(s);}
 private void copyAsset(String from,File to)throws Exception{
  String[] children=getAssets().list(from);
  if(children!=null&&children.length>0){if(!to.exists()&&!to.mkdirs())throw new IOException("Cannot create model folder");for(String child:children)copyAsset(from+"/"+child,new File(to,child));}
  else {try(InputStream in=getAssets().open(from);OutputStream out=new FileOutputStream(to)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
 }
 private void loadModel()throws Exception{
  if(model==null){File folder=new File(getFilesDir(),"wake-model");if(!new File(folder,"am/final.mdl").isFile())copyAsset("wake-model",folder);model=new Model(folder.getAbsolutePath());}
 }
 String latencyLabel(){return lastLatency>=0?" · onset "+lastLatency+" ms":"";}
 void firstAudio(){if(endSpeechAt>0){lastLatency=SystemClock.elapsedRealtime()-endSpeechAt;endSpeechAt=0;core.status(core.state());}}
 private void startWake(){
  if(!continuous||closed||wakeRunning||bargeRunning||recognizing||busy)return;
  wakeRunning=true;int run=++generation;rim.hide();notifyState("Wake word: Hey Jarvis");
  wakeTask=worker.submit(()->{
   AudioRecord local=null;Recognizer rec=null;
   try{
    loadModel();
    if(!wakeRunning||run!=generation||closed)return;
    rec=new Recognizer(model,16000,"[\"hey jarvis\",\"jarvis\",\"[unk]\"]");
    int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
    local=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));
    if(local.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Microphone unavailable");
    record=local;local.startRecording();short[] buffer=new short[640];
    while(wakeRunning&&run==generation&&!closed){
     int count=local.read(buffer,0,buffer.length);
     if(count<0)throw new IOException("Microphone interrupted");
     if(count==0)continue;
     boolean end=rec.acceptWaveForm(buffer,count);
     JSONObject found=new JSONObject(end?rec.getResult():rec.getPartialResult());String text=found.optString(end?"text":"partial").trim();
     if(text.equals("hey jarvis")||text.equals("jarvis")){
      wakeRunning=false;main.post(()->{if(run==generation&&!closed){rim.show("Listening");beginConversation();listenNow();}});break;
     }
    }
   }catch(Exception e){main.post(()->{if(run==generation&&!closed){continuous=false;wakeRunning=false;notifyState("Offline wake model unavailable. Use Speak, or include the Vosk model before building.");}});}
   finally{if(local!=null){try{local.stop();}catch(Exception ignored){}local.release();}if(record==local)record=null;if(rec!=null)rec.close();}
  });
 }
 private void stopWake(){wakeRunning=false;bargeRunning=false;bargeCaptured=false;++generation;AudioRecord r=record;if(r!=null)try{r.stop();}catch(Exception ignored){}}
 /** Echo-aware local barge-in. Full utterance capture is enabled only for English with AEC.
  * On unsupported hardware/languages, "Jarvis"/"stop" switches to normal recognition. No raw audio storage.
  */
 private void startBarge(){
  if(closed||bargeRunning||!busy||!getSharedPreferences("settings",0).getBoolean("barge_in",true)||getSystemService(KeyguardManager.class).isDeviceLocked())return;
  int mode=getSystemService(AudioManager.class).getMode();if(mode==AudioManager.MODE_IN_CALL||mode==AudioManager.MODE_IN_COMMUNICATION)return;
  bargeRunning=true;bargeCaptured=false;int run=++generation;
  worker.submit(()->{
   AudioRecord local=null;Recognizer rec=null;AcousticEchoCanceler aec=null;NoiseSuppressor ns=null;boolean captured=false;long deadline=0;
   try{
    loadModel();if(closed||!bargeRunning||run!=generation)return;
    int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
    local=new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));
    if(local.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Interruption microphone unavailable");
    boolean echoCancelled=false;
    if(AcousticEchoCanceler.isAvailable())try{aec=AcousticEchoCanceler.create(local.getAudioSessionId());if(aec!=null){aec.setEnabled(true);echoCancelled=aec.getEnabled();}}catch(Exception ignored){}
    if(NoiseSuppressor.isAvailable())try{ns=NoiseSuppressor.create(local.getAudioSessionId());if(ns!=null)ns.setEnabled(true);}catch(Exception ignored){}
    boolean open=echoCancelled&&getSharedPreferences("settings",0).getString("language","en-GB").toLowerCase(Locale.ROOT).startsWith("en");
    rec=open?new Recognizer(model,16000):new Recognizer(model,16000,"[\"hey jarvis\",\"jarvis\",\"stop\",\"wait\",\"hold on\",\"[unk]\"]");
    record=local;local.startRecording();short[] buffer=new short[640];
    while(bargeRunning&&run==generation&&!closed){
     int count=local.read(buffer,0,buffer.length);if(count<0)break;if(count==0)continue;
     boolean end=rec.acceptWaveForm(buffer,count);JSONObject result=new JSONObject(end?rec.getResult():rec.getPartialResult());String text=result.optString(end?"text":"partial").trim();
     if(!captured&&VoiceTurn.shouldInterrupt(text,core.voice.echoText(),open)){
      captured=true;bargeCaptured=true;deadline=SystemClock.elapsedRealtime()+6500;
      if(!open){
       main.post(()->{if(run==generation&&!closed){core.bargeInterrupt();listenNow();}});break;
      }
      main.post(()->{if(run==generation&&!closed){core.bargeInterrupt();busy=false;recognizing=true;rim.show("Listening");notifyState("Interrupted — listening");}});
     }
     if(captured&&end){
      String full=text;main.post(()->{if(run!=generation||closed)return;if(full.isBlank()||VoiceTurn.keyword(full)){listenNow();return;}endSpeechAt=SystemClock.elapsedRealtime();recognizing=false;core.submit(full);});break;
     }
     if(captured&&SystemClock.elapsedRealtime()>deadline){main.post(()->{if(run==generation&&!closed)listenNow();});break;}
    }
   }catch(Exception e){if(captured)main.post(()->{if(run==generation&&!closed)listenNow();});}
   finally{
    if(local!=null){try{local.stop();}catch(Exception ignored){}if(aec!=null)aec.release();if(ns!=null)ns.release();local.release();}
    if(record==local)record=null;if(rec!=null)rec.close();
    if(run==generation){bargeRunning=false;if(!captured)bargeCaptured=false;}
   }
  });
 }
 private void beginConversation(){followupBudget=getSharedPreferences("settings",0).getBoolean("conversation",true)?3:0;}
 void endConversation(){followupBudget=0;recognizing=false;busy=false;main.removeCallbacksAndMessages(null);stopWake();if(speech!=null)speech.cancel();finished(false);}
 void listenNow(){
  if(closed)return;stopWake();core.interrupt();busy=false;recognizing=true;networkFallback=false;endSpeechAt=0;rim.show("Listening");notifyState("Listening for a command");
  // Wait for the local microphone loop to release before starting the recognizer.
  int run=generation;worker.submit(()->main.post(()->{if(!closed&&recognizing&&run==generation)beginSpeech();}));
 }
 private void beginSpeech(){
  try{
   if(speech!=null){SpeechRecognizer old=speech;speech=null;old.cancel();old.destroy();}
   boolean offline=!networkFallback&&getSharedPreferences("settings",0).getBoolean("offline_stt",true)&&Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
   if(offline)speech=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
   else if(SpeechRecognizer.isRecognitionAvailable(this))speech=SpeechRecognizer.createSpeechRecognizer(this);
   else throw new IllegalStateException("Speech recognition unavailable");
   final SpeechRecognizer session=speech;
   speech.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){}
    public void onBeginningOfSpeech(){}
    public void onRmsChanged(float rms){}
    public void onBufferReceived(byte[] b){}
    public void onEndOfSpeech(){if(speech==session&&recognizing){endSpeechAt=SystemClock.elapsedRealtime();rim.show("Processing");}}
    public void onError(int e){if(!recognizing||speech!=session)return;if(offline&&!networkFallback&&(e==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||e==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE||e==SpeechRecognizer.ERROR_CLIENT)&&SpeechRecognizer.isRecognitionAvailable(AssistantService.this)){networkFallback=true;main.post(()->{if(recognizing&&speech==session)beginSpeech();});return;}recognizing=false;rim.hide();notifyState("Speech recognition error "+e);speechFailures++;followupBudget=0;if(core.awaitingConfirmation())core.expireConfirmation();main.postDelayed(()->startWake(),Math.min(3000,speechFailures*400L));}
    public void onResults(Bundle b){if(!recognizing||speech!=session)return;recognizing=false;speechFailures=0;ArrayList<String> list=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(list==null||list.isEmpty()){startWake();return;}rim.show("Processing");core.submit(list.get(0));}
    public void onPartialResults(Bundle b){}
    public void onLanguageDetection(Bundle b){if(speech==session&&Build.VERSION.SDK_INT>=34&&getSharedPreferences("settings",0).getBoolean("auto_language",false)){String lang=b.getString(SpeechRecognizer.DETECTED_LANGUAGE);if(lang!=null&&!java.util.Locale.forLanguageTag(lang).getLanguage().isEmpty())getSharedPreferences("settings",0).edit().putString("language",lang).apply();}}
    public void onEvent(int e,Bundle b){}
   });
   Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,getSharedPreferences("settings",0).getString("language","en-GB")).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1).putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,450L).putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,250L);
   if(Build.VERSION.SDK_INT>=34&&getSharedPreferences("settings",0).getBoolean("auto_language",false))i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION,true).putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_BALANCED);
   if(offline)i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);speech.startListening(i);if(model==null)worker.submit(()->{try{loadModel();}catch(Exception ignored){}});
  }catch(Exception e){recognizing=false;notifyState("Speech recognition unavailable: "+e.getMessage());startWake();}
 }
 void processing(){busy=true;stopWake();recognizing=false;if(speech!=null)speech.cancel();rim.show("Processing");}
 void speaking(){busy=true;stopWake();recognizing=false;if(speech!=null)speech.cancel();rim.show("Speaking");startBarge();}
 void finished(boolean confirm){
  if(closed||bargeCaptured)return;stopWake();busy=false;rim.hide();if(confirm){main.postDelayed(()->{if(!closed&&!busy&&!recognizing)listenNow();},100);}
  else if(followupBudget>0){followupBudget--;main.postDelayed(()->{if(!closed&&!busy&&!recognizing)listenNow();},140);}
  else if(continuous)startWake();else notifyState("Standby — tap Speak or enable wake word");
 }
 @Override public void onDestroy(){
  closed=true;continuous=false;stopWake();if(speech!=null){speech.cancel();speech.destroy();speech=null;}rim.hide();core.expireConfirmation();
  worker.submit(()->{if(model!=null){model.close();model=null;}});worker.shutdown();active=null;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
 }
 @Override public IBinder onBind(Intent i){return null;}
}
