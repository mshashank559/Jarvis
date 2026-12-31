package personal.jarvis;
import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class AlarmScheduler {
 record Item(int id,long at,String type,String label){}
 private final Context ctx;
 AlarmScheduler(Context c){ctx=c;}
 private android.content.SharedPreferences prefs(){return ctx.getSharedPreferences("spoken_alarms",0);}
 boolean allowed(){return Build.VERSION.SDK_INT<31||ctx.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 synchronized List<Item> list(){List<Item> list=new ArrayList<>();for(Object v:prefs().getAll().values())try{JSONObject j=new JSONObject(v.toString());list.add(new Item(j.getInt("id"),j.getLong("at"),j.getString("type"),j.getString("label")));}catch(Exception ignored){}list.sort(Comparator.comparingLong(Item::at));return list;}
 private PendingIntent trigger(int id){return PendingIntent.getBroadcast(ctx,id,new Intent(ctx,AlarmReceiver.class).setAction("FIRE").putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 synchronized Item schedule(String type,String arg)throws Exception{
  if(!allowed())throw new Exception("Allow exact alarms in Android Settings first.");
  long when;
  if(type.equals("timer")) {long seconds=Long.parseLong(arg);if(seconds<1||seconds>86400)throw new Exception("Timer must be 1 second to 24 hours.");when=System.currentTimeMillis()+seconds*1000;}
  else{LocalTime time=LocalTime.parse(arg,DateTimeFormatter.ofPattern("HH:mm"));ZonedDateTime now=ZonedDateTime.now();ZonedDateTime date=now.toLocalDate().atTime(time).atZone(now.getZone());if(!date.isAfter(now))date=date.plusDays(1);when=date.toInstant().toEpochMilli();}
  int id;Set<Integer> existing=new HashSet<>();for(Item i:list())existing.add(i.id());do{id=new Random().nextInt(Integer.MAX_VALUE-100)+100;}while(existing.contains(id));
  Item item=new Item(id,when,type,type.equals("timer")?"Timer":type.equals("briefing")?"Daily briefing":"Wake up");
  JSONObject j=new JSONObject().put("id",id).put("at",when).put("type",type).put("label",item.label());
  if(!prefs().edit().putString("a"+id,j.toString()).commit())throw new Exception("Cannot persist alarm.");
  try{register(item);}catch(Exception e){prefs().edit().remove("a"+id).apply();throw e;}
  return item;
 }
 private void register(Item i){
  AlarmManager am=ctx.getSystemService(AlarmManager.class);
  am.setAlarmClock(new AlarmManager.AlarmClockInfo(i.at(),Notifications.main(ctx,i.id())),trigger(i.id()));
 }
 synchronized void cancel(int id){ctx.getSystemService(AlarmManager.class).cancel(trigger(id));prefs().edit().remove("a"+id).commit();}
 synchronized Item consume(int id){for(Item i:list())if(i.id()==id){if(i.at()>System.currentTimeMillis()+1000)return null;cancel(id);if(i.type().equals("briefing")){try{schedule("briefing",Instant.ofEpochMilli(i.at()).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")));}catch(Exception ignored){}}return i;}return null;}
 synchronized void restore(){if(!allowed())return;for(Item i:list()){if(i.at()>System.currentTimeMillis())try{register(i);}catch(Exception ignored){}else{cancel(i.id());if(i.type().equals("briefing"))try{schedule("briefing",Instant.ofEpochMilli(i.at()).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")));}catch(Exception ignored){}}}}
 static String time(long millis){return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a",Locale.UK));}
}
