package personal.jarvis;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.speech.tts.*;
import java.util.*;

public class SpokenAlarmService extends Service {
 private TextToSpeech tts;private final Handler main=new Handler(Looper.getMainLooper());private String message;private int repetitions=0;private boolean ended=false;
 private AudioManager audio;private AudioFocusRequest focus;
 @Override public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  Notifications.setup(this);message=i==null?"Wake up, sir.":i.getStringExtra("message");if(message==null)message="Wake up, sir.";
  PendingIntent stop=PendingIntent.getService(this,10,new Intent(this,SpokenAlarmService.class).setAction("STOP"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification n=new Notification.Builder(this,Notifications.ALARMS).setSmallIcon(R.drawable.jarvis_icon).setContentTitle("JARVIS spoken alarm").setContentText(message).setCategory(Notification.CATEGORY_ALARM).setContentIntent(Notifications.main(this,11)).addAction(new Notification.Action.Builder(null,"Dismiss",stop).build()).setOngoing(true).build();
  try{startForeground(22,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);}catch(Exception e){Notifications.action(this,new Intent(this,MainActivity.class),message);stopSelf();return START_NOT_STICKY;}
  repetitions=0;ended=false;if(tts!=null){tts.stop();tts.shutdown();}
  if(AssistantService.active!=null)AssistantService.active.processing();
  audio=getSystemService(AudioManager.class);AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
  focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(aa).setOnAudioFocusChangeListener(x->{}).build();audio.requestAudioFocus(focus);
  tts=new TextToSpeech(this,status->main.post(()->{
   if(ended)return;if(status!=TextToSpeech.SUCCESS){fallback();return;}
   tts.setAudioAttributes(aa);int lang=tts.setLanguage(Locale.UK);if(lang<0){fallback();return;}String selected=getSharedPreferences("settings",0).getString("voice","");
   if(tts.getVoices()!=null)for(android.speech.tts.Voice v:tts.getVoices())if(v.getName().equals(selected)&&v.getLocale().getLanguage().equals("en")){tts.setVoice(v);break;}
   tts.setPitch(.87f);tts.setSpeechRate(.90f);tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
    public void onStart(String id){}public void onDone(String id){main.postDelayed(()->{if(!ended){if(repetitions<3)speak();else stopSelf();}},3000);}public void onError(String id){main.post(()->fallback());}
   });speak();
  }));
  main.postDelayed(()->{if(!ended)stopSelf();},60000);return START_NOT_STICKY;
 }
 private void speak(){if(ended)return;repetitions++;if(tts.speak(message,TextToSpeech.QUEUE_FLUSH,null,"alarm-"+repetitions)==TextToSpeech.ERROR)fallback();}
 private void fallback(){Notifications.action(this,new Intent(this,MainActivity.class),message+" Voice playback unavailable; check your TTS voice.");stopSelf();}
 public void onDestroy(){ended=true;main.removeCallbacksAndMessages(null);if(tts!=null){tts.stop();tts.shutdown();}if(audio!=null&&focus!=null)audio.abandonAudioFocusRequest(focus);if(AssistantService.active!=null)AssistantService.active.endConversation();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
 public IBinder onBind(Intent i){return null;}
}
