package personal.jarvis;
import java.util.Locale;
import java.util.regex.Pattern;
/** Pure, conservative voice turn helpers; never interpret streaming text as an action. */
final class VoiceTurn {
 private static final Pattern CHAT=Pattern.compile("(?iu)^(hello|hi|hey|good morning|good evening|how are you|thank you|thanks|what is|what\u2019s|what's|what are|who is|who are|why |explain |tell me |how does|how do |क्यों |क्या है|बताओ |samjhao |kya hai).*");
 private static final Pattern ACTION=Pattern.compile("(?iu)\\b(open|delete|remove|uninstall|call|dial|send|tap|click|search|alarm|timer|remember|forget|save|hide|photo|gallery|screen|notification|app|skill|browser|settings|turn on|turn off)\\b|खोल|हटा|कॉल|डिलीट|याद रख|अलार्म|फोन|फोटो|मैसेज");
 static String localReply(String raw){
  String t=normalized(raw);
  if(t.matches("hello|hi|hey|hello jarvis|good morning|good evening|good afternoon"))return "Hello, sir. How may I assist?";
  if(t.matches("are you there|can you hear me|are you listening|you there"))return "Yes, sir. I am listening.";
  if(t.matches("how are you|how are you doing"))return "All available systems are ready, sir.";
  if(t.matches("thank you|thanks|thank you jarvis"))return "You're welcome, sir.";
  if(t.matches("what time is it|what is the time|tell me the time|current time"))return "It is "+java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("h:mm a",Locale.UK))+", sir.";
  if(t.matches("what is the date|what date is it|what day is it|what day is today|today s date"))return "Today is "+java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.UK))+", sir.";
  if(t.matches("नमस्ते|हेलो|namaste|namaskar"))return "नमस्ते, सर। बताइए।";
  if(t.matches("क्या तुम सुन रहे हो|सुन रहे हो|sun rahe ho|sun rha ho"))return "जी सर, मैं सुन रहा हूँ।";
  return null;
 }
 static boolean plainChat(String text){String t=text.trim();return CHAT.matcher(t).matches()&&!ACTION.matcher(t).find();}
 static String normalized(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N} ]"," ").replaceAll("\\s+"," ").trim();}
 static boolean keyword(String heard){String s=normalized(heard);return s.equals("jarvis")||s.equals("hey jarvis")||s.equals("stop")||s.equals("wait")||s.equals("hold on");}
 static boolean shouldInterrupt(String heard,String spoken,boolean openVocabulary){
  String h=normalized(heard),s=normalized(spoken);if(h.isEmpty()||h.equals("unk"))return false;
  if((" "+s+" ").contains(" "+h+" "))return false; // do not respond to own audible words
  if(keyword(h))return true;
  String[] words=h.split(" ");if(!openVocabulary||words.length<2||h.length()<7)return false;
  java.util.Set<String> echoWords=new java.util.HashSet<>(java.util.Arrays.asList(s.split(" ")));
  int overlap=0;for(String word:words)if(echoWords.contains(word))overlap++;
  return overlap*4<words.length*3; // reject near-echo transcripts, not just exact substrings
 }
 /** First natural phrase as soon as punctuation or a safe word boundary is available. */
 static int boundary(String s,boolean first,boolean complete){
  if(complete)return s.length();
  int min=first?18:35,max=first?58:110;
  for(int i=min-1;i<Math.min(s.length(),max+1);i++){char c=s.charAt(i);if(c=='.'||c=='!'||c=='?'||c=='।'||c=='\n'||c==';'||c==',')return i+1;}
  if(s.length()>=max){int x=s.lastIndexOf(' ',Math.min(max,s.length()-1));if(x>=min)return x+1;}
  return 0;
 }
}
