package com.darshan.assistant;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Commands {
    private static final String WAKE = "^(?:(?:hey|hi|hello|he|હે|હેય|હેલો|હાય|हे|हेय|हेलो|हाय)[\\s,.-]*)?(?:jarvis|jarwis|jarves|जार्विस|जारविस|जार्वीस|જાર્વિસ|જારવિસ|જાર્વીસ|જારવીસ)(?=$|[\\s,.:!?।-])[\\s,.:!?।-]*";
    private static final String OPEN = "(?:open|launch|start|khol(?:o|i)?|kholo|chalu|chaalu|ખોલ(?:ો|ી|ીને)?|ઓપન|ઓપેન|ચાલુ|શરૂ|खोल(?:ो|ना|िए|ें)?|ओपन|चालू|शुरू)";
    private static final String CALL = "(?:call|dial|કૉલ|કોલ|કોલિંગ|ફોન|कॉल|काल|फोन|फ़ोन)";
    private static final String MSG = "(?:message|msg|મેસેજ|મેસજ|મેસૅજ|मैसेज|मेसेज|संदेश)";
    private static final String SEARCH = "(?:search|શોધ(?:ો|ી)?|સર્ચ|सर्च|खोज(?:ो|ें)?|ढूंढो)";
    private static boolean word(String s,String p){return Pattern.compile("(?<![\\p{L}\\p{M}\\p{N}])"+p+"(?![\\p{L}\\p{M}\\p{N}])",Pattern.UNICODE_CASE).matcher(s).find();}
    public static String digits(String s){StringBuilder out=new StringBuilder();for(char c:s.toCharArray()){int n=Character.digit(c,10);out.append(n>=0?(char)('0'+n):c);}return out.toString();}
    public static String normalize(String s){return digits(Normalizer.normalize(s==null?"":s,Normalizer.Form.NFKC)).replaceAll("[\\u200c\\u200d]", "").trim().toLowerCase(Locale.ROOT).replaceAll("[\\s\\u00a0]+"," ");}
    public static String wake(String s){return normalize(s).replaceFirst(WAKE,"").trim();}
    public static boolean hasWake(String s){return !wake(s).equals(normalize(s));}
    private static String clean(String raw){return wake(raw).replaceAll("[,!?।.]+"," ").replaceAll("\\s+"," ").trim();}
    public static String appName(String raw){
        String s=clean(raw);
        s=s.replaceAll("(?<![\\p{L}\\p{M}\\p{N}])"+OPEN+"(?![\\p{L}\\p{M}\\p{N}])"," ");
        s=s.replaceAll("(?<![\\p{L}\\p{M}\\p{N}])(?:please|the|app|application|for me|મને|મારા માટે|એપ|ઍપ|એપ્લિકેશન|કરી|કરો|કર|આપ|આપો|દો|દે|માટે|मुझे|मेरे लिए|ऐप|एप|एप्लिकेशन|करो|कर|कीजिए|दो|दीजिए|दे|करना|kar|karo|kari|aapo|do)(?![\\p{L}\\p{M}\\p{N}])"," ").replaceAll("\\s+"," ").trim();
        return s;
    }
    public static String canonicalApp(String name){
        String s=normalize(name).replaceAll("[\\s_\\-]+","");
        if(s.matches("youtube|यूट्यूब|युट्यूब|यूटुब|युटुब|યુટ્યુબ|યૂટ્યૂબ|યુટ્યૂબ|યૂટ્યુબ|યુટુબ|યુટૂબ|યૂટૂબ"))return "youtube";
        if(s.matches("whatsapp|watsapp|whatsap|વોટ્સએપ|વ્હોટ્સએપ|વોટ્સઍપ|વોટસએપ|વૉટ્સએપ|વ્હાટ્સએપ|વ્હોટ્સઍપ|व्हाट्सएप|व्हाट्सऐप|वॉट्सऐप|वाट्सएप|वाट्सऐप|व्हाट्सअप|वॉट्सअप"))return "whatsapp";
        if(s.matches("instagram|ઇન્સ્ટાગ્રામ|ઈન્સ્ટાગ્રામ|ઇંસ્ટાગ્રામ|इंस्टाग्राम|इन्स्टाग्राम"))return "instagram";
        if(s.matches("chrome|ક્રોમ|क्रोम"))return "chrome";
        if(s.matches("google|ગૂગલ|ગુગલ|गूगल|गुगल"))return "google";
        if(s.matches("camera|કેમેરા|कैमरा|कैमेरा"))return "camera";
        if(s.matches("settings|સેટિંગ|સેટિંગ્સ|सेटिंग|सेटिंग्स"))return "settings";
        if(s.matches("calculator|કેલ્ક્યુલેટર|કેલક્યુલેટર|कैलकुलेटर"))return "calculator";
        return "";
    }
    public static String kind(String raw){
        String s=clean(raw);
        if(s.isEmpty())return "unknown";
        // Never treat negated speech as a command.
        if(word(s,"(?:don't|dont|do not|not|never|નહીં|નહિ|નથી|ન|मत|नहीं|नही)"))return "unknown";
        if(s.matches("^(?:stop(?: listening)?|બંધ કરો|સાંભળવાનું બંધ કરો|रुको|सुनना बंद(?: करो)?)[ ]*$"))return "stop";
        if(word(s,MSG)||((s.contains(":")||s.contains("："))&&word(s,"(?:whatsapp|વોટ્સએપ|વ્હોટ્સએપ|व्हाट्सएप|व्हाट्सऐप)")))return "message";
        // A call with recipient takes precedence, but "phone lock" must be a lock.
        if(word(s,"(?:lock|લોક|લૉક|लॉक|lock screen)"))return "lock";
        if(word(s,"(?:volume up|અવાજ વધાર(?:ો|ી)?|વોલ્યુમ વધાર(?:ો)?|आवाज बढ़ा(?:ओ|एं)?|आवाज़ बढ़ा(?:ओ|एं)?)"))return "upVolume";
        if(word(s,"(?:volume down|અવાજ ઘટાડ(?:ો|ી)?|વોલ્યુમ ઘટાડ(?:ો)?|आवाज कम|आवाज़ कम)"))return "downVolume";
        if(word(s,"(?:scroll down|નીચે|नीचे)"))return "scrollDown";
        if(word(s,"(?:scroll up|ઉપર|ऊपर)"))return "scrollUp";
        if(word(s,SEARCH))return "search";
        if(word(s,OPEN) && !appName(s).isEmpty())return "open";
        if(word(s,"(?:home|હોમ|होम)"))return "home";
        if(word(s,"(?:back|બેક|પાછળ|पीछे|बैक)"))return "back";
        if(s.matches("^(?:tap|click|દબાવ(?:ો)?|ક્લિક|दबाओ|क्लिक)\\s+.+"))return "tap";
        if(word(s,CALL))return "call";
        if(!canonicalApp(appName(s)).isEmpty())return "open";
        return "unknown";
    }
    public static boolean safeAlternative(String raw){return "open".equals(kind(raw))&&!canonicalApp(appName(raw)).isEmpty();}
    public static String searchQuery(String raw){return clean(raw).replaceAll("(?<![\\p{L}\\p{M}\\p{N}])"+SEARCH+"(?![\\p{L}\\p{M}\\p{N}])"," ").replaceAll("(?<![\\p{L}\\p{M}\\p{N}])(?:please|કરો|કર|करो|करें|कर)(?![\\p{L}\\p{M}\\p{N}])"," ").trim();}
    public static String phone(String s){Matcher m=Pattern.compile("(?<!\\d)\\+?\\d[\\d -]{8,17}\\d(?!\\d)").matcher(digits(s));if(m.find()){String n=m.group().replaceAll("[^+0-9]","");if(n.replace("+","").length()>=10&&n.replace("+","").length()<=15)return n;}return "";}
    private Commands(){}
}
