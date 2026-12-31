package personal.jarvis;
public class CommandTest {
 static int n=0;
 static void check(boolean x){n++;if(!x)throw new AssertionError("case "+n);}
 public static void main(String[] args){
 check(Command.parse("Hey Jarvis, open WhatsApp").equals(new Command("open_app","WhatsApp")));
 check(Command.parse("set alarm for 10 pm").arg().equals("22:00"));
 check(Command.parse("alarm 12 am").arg().equals("00:00"));
 check(Command.parse("set daily briefing at 10:00").type().equals("briefing"));
 check(Command.parse("open camera").arg().equals("preview"));
 check(Command.parse("take photo").arg().equals("capture"));
 check(Command.parse("permanently delete photo IMG1").needsConfirmation());
 check(Command.parse("read notifications").type().equals("notifications"));
 check(Command.parse("alarm 25:66").type().equals("chat"));
 check(Command.parse("timer for 5 minutes").arg().equals("300"));
 check(Command.parse("timer for 100 hours").type().equals("chat"));
 check(Command.parse("remember this meeting at 9").arg().equals("meeting at 9"));
 check(Command.parse("delete photo IMG_123").needsConfirmation());
 check(Command.parse("hide photo latest").needsConfirmation());
 check(Command.parse("call Saqib").needsConfirmation());
 check(!Command.parse("call Saqib").safeForSkill());
 check(!Command.parse("remember x").safeForSkill());
 check(Command.parse("search weather").safeForSkill());
 check(Command.parse("open private browser").type().equals("private_browser"));
 check(Command.parse("explain this error").type().equals("screen_read"));
 check(Command.parse("learn skill morning").type().equals("create_skill"));
 check(Command.isYes("हाँ"));check(!Command.isYes("yes and delete everything"));check(Command.isNo("nahi"));
 check(Command.parse("what is 2+2").type().equals("chat"));
 try{new Command("shell","rm");throw new AssertionError();}catch(IllegalArgumentException expected){n++;}
 System.out.println(n+" command/policy checks passed");
 }
}
