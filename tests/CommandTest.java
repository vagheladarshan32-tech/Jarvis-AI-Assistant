package com.darshan.assistant;
public class CommandTest {
 private static int passed;
 private static void eq(String actual,String expected){if(!expected.equals(actual))throw new AssertionError(actual+" != "+expected);passed++;}
 private static void cmd(String raw,String action,String app){
  eq(Commands.kind(raw),action);
  if(app!=null)eq(Commands.canonicalApp(Commands.appName(raw)),app);
 }
 public static void main(String[] args){
  cmd("Hey Jarvis YouTube ખોલ","open","youtube");
  cmd("મને યુ ટ્યુબ ખોલી આપો","open","youtube");
  cmd("YouTube ચાલુ કરો","open","youtube");
  cmd("યૂટ્યૂબ ઓપન કર","open","youtube");
  cmd("You Tube open karo","open","youtube");
  cmd("हे जार्विस यूट्यूब खोलो","open","youtube");
  cmd("यूट्यूब चालू करो","open","youtube");
  cmd("Jarvis, open YouTube!","open","youtube");
  cmd("YouTube","open","youtube");
  cmd("WhatsApp open karo","open","whatsapp");
  cmd("વોટ્સએપ ઓપન કરો","open","whatsapp");
  cmd("વ્હોટ્સએપ ખોલો","open","whatsapp");
  cmd("व्हाट्सऐप खोलो","open","whatsapp");
  cmd("Open Instagram","open","instagram");
  cmd("કેમેરા ચાલુ કરો","open","camera");
  cmd("ક્રોમ ખોલ","open","chrome");
  cmd("મેસેજ અમિતને કર","message",null);
  cmd("WhatsApp 1234567890: hello","message",null);
  cmd("રમેશને ફોન કર","call",null);
  cmd("होम स्क्रीन पर जाओ","home",null);
  cmd("પાછળ જા","back",null);
  cmd("મોબાઇલ લોક કર","lock",null);
  cmd("ફોન લોક કરો","lock",null);
  cmd("phone lock","lock",null);
  cmd("scroll down","scrollDown",null);
  cmd("અવાજ વધાર","upVolume",null);
  cmd("Search Hero","search",null);
  cmd("do not open YouTube","unknown",null);
  cmd("YouTube નહીં ખોલ","unknown",null);
  cmd("don't call Amit","unknown",null);
  cmd("hello there","unknown",null);
  cmd("stop listening","stop",null);
  eq(Commands.phone("WhatsApp +91 00000 00000: test"),"+910000000000");
  eq(Commands.phone("ફોન ૧૨૩૪૫૬૭૮૯૦"),"1234567890");
  eq(Commands.wake("Hey Jarvis open YouTube"),"open youtube");
  eq(Commands.wake("હેય જાર્વિસ, યુટ્યુબ ખોલો"),"યુટ્યુબ ખોલો");
  eq(Commands.wake("हे जार्विस"),"");
  eq(String.valueOf(Commands.hasWake("Jarvis, open YouTube")), "true");
  eq(Commands.searchQuery("search Hero"),"hero");
  System.out.println(passed+" assertions passed");
 }
}
