package personal.jarvis;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){new AlarmScheduler(c).restore();}
}
