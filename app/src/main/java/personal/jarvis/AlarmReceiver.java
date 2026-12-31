package personal.jarvis;
import android.content.*;
public class AlarmReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){
  AlarmScheduler.Item item=new AlarmScheduler(c).consume(i.getIntExtra("id",-1));if(item==null)return;
  String message=item.type().equals("timer")?"Sir, your timer has finished.":"Wake up, sir. It is "+java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("h:mm a",java.util.Locale.UK))+". Time to begin your day.";
  if(item.type().equals("briefing"))message="Good morning, sir. It is "+java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("h:mm a",java.util.Locale.UK))+". You have "+new AlarmScheduler(c).list().stream().filter(x->!x.type().equals("briefing")).count()+" additional JARVIS alarms or timers. Shall we begin the day?";
  try {c.startForegroundService(new Intent(c,SpokenAlarmService.class).putExtra("message",message));}
  catch(Exception e){Notifications.action(c,new Intent(c,MainActivity.class),message+" Android blocked spoken playback.");}
 }
}
