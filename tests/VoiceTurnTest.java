package personal.jarvis;
public class VoiceTurnTest {
 public static void main(String[] args){
  assertTrue(VoiceTurn.plainChat("Tell me a joke"),"plain conversation");
  assertTrue(VoiceTurn.plainChat("Why is the sky blue?"),"plain question");
  assertTrue(!VoiceTurn.plainChat("What apps can you open?"),"actions stay plan-validated");
  assertTrue(!VoiceTurn.plainChat("Can you delete photos?"),"destructive request not streamed");
  assertTrue(VoiceTurn.shouldInterrupt("wait","Good morning sir",false),"keyword fallback");
  assertTrue(!VoiceTurn.shouldInterrupt("good morning","Good morning, sir",true),"echo suppressed");
  assertTrue(!VoiceTurn.shouldInterrupt("new question","Good morning",false),"keyword-only device");
  assertTrue(VoiceTurn.shouldInterrupt("another question","Good morning",true),"open vocabulary barge");
  assertTrue(VoiceTurn.boundary("This response starts with a short phrase. More words",true,false)>0,"first phrase");
  assertTrue(VoiceTurn.boundary("short unfinished",true,false)==0,"no mid-word speech");
  assertTrue(VoiceTurn.boundary("short",true,true)==5,"flush remaining");
  assertTrue(VoiceTurn.localReply("are you there")!=null,"local actual response");
  assertTrue(VoiceTurn.localReply("delete my photos")==null,"no destructive local reply");
  System.out.println("13 voice turn helper checks passed");
 }
 static void assertTrue(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
