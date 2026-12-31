package personal.jarvis;
import android.app.*;
import android.os.Bundle;
import android.service.notification.*;
import java.util.*;
public class NotificationAccess extends NotificationListenerService {
 static NotificationAccess active;
 @Override public void onListenerConnected(){active=this;}
 @Override public void onListenerDisconnected(){if(active==this)active=null;}
 @Override public void onDestroy(){if(active==this)active=null;super.onDestroy();}
 String read(){
  if(getSystemService(KeyguardManager.class).isDeviceLocked())return "Unlock your phone first.";
  // Read active notification titles only, no background persistence or provider transmission.
  StatusBarNotification[] items=getActiveNotifications();if(items==null||items.length==0)return "No active notifications.";
  List<String> titles=new ArrayList<>();for(StatusBarNotification s:items){
   if(s.getPackageName().equals(getPackageName())||s.getNotification().visibility==Notification.VISIBILITY_SECRET)continue;
   Bundle extras=s.getNotification().extras;if(extras==null)continue;CharSequence title=extras.getCharSequence(Notification.EXTRA_TITLE);
   if(title!=null&&!title.toString().isBlank())titles.add(s.getPackageName()+": "+title);if(titles.size()>=10)break;
  }return titles.isEmpty()?"No readable notification titles.":String.join("\n",titles);
 }
}
