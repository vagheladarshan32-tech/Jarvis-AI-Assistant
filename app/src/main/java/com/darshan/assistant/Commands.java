package com.darshan.assistant;
import java.util.Locale;
public final class Commands {
 public static String digits(String s){StringBuilder out=new StringBuilder();for(char c:s.toCharArray()){int n=Character.digit(c,10);out.append(n>=0?(char)('0'+n):c);}return out.toString();}
 public static String normalize(String s){return digits(s).trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
 public static String wake(String s){return normalize(s).replaceFirst("^(hey\\s*jarvis|હે\\s*જાર્વિસ|हे\\s*जार्विस|હે\\s*જારવિસ)[, ]*","").trim();}
 public static boolean hasWake(String s){return !wake(s).equals(normalize(s));}
 public static String kind(String raw){String s=wake(raw);if(s.matches("^(stop|બંધ કરો|रुको|सुनना बंद).*"))return "stop";
 if(s.matches(".*(મેસેજ|મેસજ|મેસેજ|message|msg|मैसेज|मेसेज|संदेश).*"))return "message";
 if(s.matches(".*(ફોન કર|કોલ કર|call|फोन|कॉल).*"))return "call";
 if(s.matches(".*(home|હોમ|होम).*"))return "home";
 if(s.matches(".*(back|બેક|પાછળ|पीछे|बैक).*"))return "back";
 if(s.matches(".*(lock|લોક|લૉક|लॉक).*"))return "lock";
 if(s.matches(".*(volume up|અવાજ વધાર|વોલ્યુમ વધાર|आवाज बढ़ा|आवाज़ बढ़ा).*"))return "upVolume";
 if(s.matches(".*(volume down|અવાજ ઘટાડ|વોલ્યુમ ઘટાડ|आवाज कम|आवाज़ कम).*"))return "downVolume";
 if(s.matches(".*(scroll down|નીચે|नीचे).*"))return "scrollDown";
 if(s.matches(".*(scroll up|ઉપર|ऊपर).*"))return "scrollUp";
 if(s.matches("^(tap|click|દબાવ|ક્લિક|दबाओ|क्लिक)\\s+.*"))return "tap";
 if(s.matches(".*(search|શોધ|सर्च|खोज).*"))return "search";
 if(s.matches(".*(open|ખોલ|કોલ|खोल).*"))return "open";
 return "unknown";}
 public static String phone(String s){java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<!\\d)\\+?\\d[\\d -]{8,17}\\d(?!\\d)").matcher(digits(s));if(m.find()){String n=m.group().replaceAll("[^+0-9]","");if(n.replace("+","").length()>=10&&n.replace("+","").length()<=15)return n;}return "";}
 private Commands(){}
}
