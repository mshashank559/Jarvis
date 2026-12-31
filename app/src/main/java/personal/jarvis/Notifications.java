package personal.jarvis;
import android.app.*;
import android.content.*;
import android.os.Build;

final class Notifications {
 static final String ASSIST="jarvis_assistant", TASKS="jarvis_tasks", ALARMS="jarvis_spoken_alarm";
 static void setup(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel(ASSIST,"JARVIS microphone",NotificationManager.IMPORTANCE_LOW));
  n.createNotificationChannel(new NotificationChannel(TASKS,"JARVIS actions",NotificationManager.IMPORTANCE_HIGH));
  NotificationChannel a=new NotificationChannel(ALARMS,"Spoken alarms",NotificationManager.IMPORTANCE_HIGH);a.setSound(null,null);a.enableVibration(false);n.createNotificationChannel(a);
 }
 static PendingIntent main(Context c,int id){return PendingIntent.getActivity(c,id,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static Notification assistant(Context c,String detail){
  PendingIntent stop=PendingIntent.getService(c,5,new Intent(c,AssistantService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  return new Notification.Builder(c,ASSIST).setSmallIcon(personal.jarvis.R.drawable.jarvis_icon).setContentTitle("JARVIS").setContentText(detail).setContentIntent(main(c,3)).setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE).addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build();
 }
 static void action(Context c,Intent i,String message){
  setup(c);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);int id=(int)(System.nanoTime()&0x7fffffff);
  PendingIntent p=PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  c.getSystemService(NotificationManager.class).notify(id,new Notification.Builder(c,TASKS).setSmallIcon(personal.jarvis.R.drawable.jarvis_icon).setContentTitle("JARVIS needs your attention").setContentText(message).setContentIntent(p).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build());
 }
}
