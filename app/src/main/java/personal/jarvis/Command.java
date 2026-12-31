package personal.jarvis;
import java.util.*;
import java.util.regex.*;
/** Pure Java parser and policy. Unknown requests go to the authenticated AI gateway. */
public record Command(String type, String arg) {
 public static final Set<String> TYPES=Set.of("open_app","search","private_browser","camera","gallery","trash_photo","delete_photo","hide_photo","uninstall","call","speaker","alarm","timer","list_alarms","cancel_alarm","remember","recall","forget","update_memory","list_skills","run_skill","create_skill","delete_skill","settings","screen_read","screen_tap","back","home","suggest","chat","stop","vault","notifications","briefing");
 public static final Set<String> SKILL_SAFE=Set.of("open_app","search","private_browser","settings","back","home","timer","camera","gallery","recall","suggest");
 public static final Set<String> CONFIRM=Set.of("trash_photo","delete_photo","hide_photo","uninstall","call","speaker","forget","update_memory","cancel_alarm","screen_tap","create_skill","delete_skill");
 public Command { if(!TYPES.contains(type)||arg==null||arg.length()>2500) throw new IllegalArgumentException("Unsupported action"); }
 public static Command parse(String raw) {
  String s=raw.trim().replaceFirst("(?i)^(hey\\s+)?jarvis[, :]*","").trim();
  String l=s.toLowerCase(Locale.ROOT);
  if(l.isEmpty())return new Command("chat","");
  if(l.matches("^(stop|cancel|sleep|stand down)$"))return new Command("stop","");
  if(l.equals("open camera"))return new Command("camera","preview");
  if(l.matches("^(take (a )?(photo|picture)|click (a )?photo|photo click karo|फोटो (खींचो|लो))$"))return new Command("camera","capture");
  if(l.matches("^(read notifications|show notifications|check notifications)$"))return new Command("notifications","");
  if(l.matches("^(turn speaker (on|off)|speakerphone (on|off))$"))return new Command("speaker",l.endsWith("on")?"on":"off");
  if(l.matches("^(open gallery|gallery|show photos)$"))return new Command("gallery","");
  if(l.matches("^(open vault|show hidden photos)$"))return new Command("vault","");
  if(l.matches("^(open (private|incognito)( browser| mode)?|private browser|incognito)$"))return new Command("private_browser","");
  if(l.matches("^(read screen|what is on (my|the) screen|explain this error)$"))return new Command("screen_read",l.equals("explain this error")?"explain":"");
  if(l.matches("^(go back|back)$"))return new Command("back","");
  if(l.matches("^(go home|home screen)$"))return new Command("home","");
  if(l.matches("^(recall memories|show memories|what do you remember)$"))return new Command("recall","");
  if(l.matches("^(list skills|show skills)$"))return new Command("list_skills","");
  if(l.matches("^(list alarms|show alarms|list timers)$"))return new Command("list_alarms","");
  if(l.matches("^(what should i do|suggest something|brief me|morning briefing)$"))return new Command("suggest","");
  Matcher m=Pattern.compile("(?i)^(?:set )?(alarm|daily briefing)(?: for| at)? (\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?$").matcher(s);
  if(m.matches()) {int h=Integer.parseInt(m.group(2)),min=m.group(3)==null?0:Integer.parseInt(m.group(3)); String ap=m.group(4); if(ap!=null){if(h<1||h>12)return new Command("chat",s);h=h%12+(ap.equalsIgnoreCase("pm")?12:0);} if(h<=23&&min<=59)return new Command(m.group(1).equalsIgnoreCase("alarm")?"alarm":"briefing",String.format(Locale.ROOT,"%02d:%02d",h,min));}
  m=Pattern.compile("(?i)^(?:set (?:a )?)?timer(?: for)? (\\d{1,6})\\s*(seconds?|minutes?|hours?|s|m|h)?$").matcher(s);
  if(m.matches()){long n=Long.parseLong(m.group(1));String u=m.group(2); if(u!=null&&u.toLowerCase(Locale.ROOT).startsWith("m"))n*=60;else if(u!=null&&u.toLowerCase(Locale.ROOT).startsWith("h"))n*=3600; if(n>=1&&n<=86400)return new Command("timer",Long.toString(n));}
  String[][] rules={{"update memory ","update_memory"},{"remember this ","remember"},{"remember ","remember"},{"save memory ","remember"},{"याद रखो ","remember"},{"ये याद रखो ","remember"},{"याद रखना ","remember"},{"yaad rakho ","remember"},{"yaad rakhna ","remember"},{"recuerda ","remember"},{"souviens-toi de ","remember"},{"merke dir ","remember"},{"lembre-se de ","remember"},{"মনে রাখো ","remember"},{"recall ","recall"},{"forget ","forget"},{"delete memory ","forget"},{"permanently delete photo ","delete_photo"},{"delete photo ","trash_photo"},{"trash photo ","trash_photo"},{"hide photo ","hide_photo"},{"uninstall ","uninstall"},{"call ","call"},{"dial ","call"},{"speaker ","speaker"},{"search for ","search"},{"search ","search"},{"open settings ","settings"},{"open ","open_app"},{"tap ","screen_tap"},{"click ","screen_tap"},{"run skill ","run_skill"},{"learn skill ","create_skill"},{"delete skill ","delete_skill"},{"cancel alarm ","cancel_alarm"}};
  if(l.equals("settings"))return new Command("settings","");
  for(String[] rule:rules)if(l.startsWith(rule[0])&&s.length()>rule[0].length())return new Command(rule[1],s.substring(rule[0].length()).trim());
  return new Command("chat",s);
 }
 public boolean needsConfirmation(){return CONFIRM.contains(type);}
 public boolean safeForSkill(){return SKILL_SAFE.contains(type);}
 public static boolean isYes(String s){return Set.of("yes","yes sir","confirm","proceed","हाँ","हां","haan","ha","करो").contains(s.toLowerCase(Locale.ROOT).trim());}
 public static boolean isNo(String s){return Set.of("no","cancel","stop","नहीं","nahi","nope").contains(s.toLowerCase(Locale.ROOT).trim());}
}
