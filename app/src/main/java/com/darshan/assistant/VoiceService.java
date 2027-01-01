package com.darshan.assistant;

import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.*;import android.database.Cursor;import android.media.AudioManager;import android.net.Uri;import android.os.*;import android.provider.ContactsContract;import android.speech.*;import android.speech.tts.TextToSpeech;import android.accessibilityservice.AccessibilityService;import java.util.*;

public class VoiceService extends Service {
 public static final String STATUS="com.darshan.assistant.STATUS";
 public static final String START="start",STOP="stop",COMMAND="command";
 static volatile boolean active=false; static volatile String lastStatus="કમાન્ડ માટે તૈયાર",lastTranscript="";
 private Handler h; private SpeechRecognizer recognizer; private TextToSpeech tts; private boolean running=false,busy=false,ttsReady=false,wakeRequired=false,offline=false,autoLanguage=false; private long wakeUntil=0; private String lastHeard=""; private int speechErrors=0; private boolean destroyed=false; private String lang="gu-IN"; private String pendingCall=""; private long pendingUntil=0; private String pendingName="";
 private final Runnable retry=()->listen();
 @Override public void onCreate(){super.onCreate();h=new Handler(Looper.getMainLooper()); tts=new TextToSpeech(this,status->{ttsReady=status==TextToSpeech.SUCCESS;});}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int id){if(i==null)return START_NOT_STICKY;String a=i.getAction();
  if(STOP.equals(a)){stop();return START_NOT_STICKY;}
  if(COMMAND.equals(a)){execute(i.getStringExtra("text"),false);if(!running)stopSelf();return START_NOT_STICKY;}
  if(START.equals(a)){
   if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){report("Microphone permission આપો");stopSelf();return START_NOT_STICKY;}
   lang=i.getStringExtra("lang");if(lang==null)lang="gu-IN";offline=i.getBooleanExtra("offline",false);wakeRequired=i.getBooleanExtra("wake",false);wakeUntil=0;autoLanguage=i.getBooleanExtra("autoLanguage",false);speechErrors=0;lastHeard="";
   if(!running){try{foreground();running=true;}catch(Exception e){report("Microphone service શરૂ ન થઈ. એપ ફરી ખોલો.");stopSelf();return START_NOT_STICKY;}}
   releaseRecognizer();report(waitingForWake()?"Hey Jarvis બોલો":"સાંભળવા તૈયાર");schedule(300);
  }return START_NOT_STICKY;
 }
 private void foreground(){NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("jarvis_mic","DARSHAN AI listening",NotificationManager.IMPORTANCE_LOW));PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,VoiceService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);Notification n=new Notification.Builder(this,"jarvis_mic").setContentTitle("DARSHAN AI").setContentText("Voice listening active • tap Stop to end").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"STOP",stop).build()).build();if(Build.VERSION.SDK_INT>=29)startForeground(42,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);else startForeground(42,n);}
 private void report(String m){active=running;lastStatus=m;lastTranscript=lastHeard;sendBroadcast(new Intent(STATUS).setPackage(getPackageName()).putExtra("status",m).putExtra("running",running).putExtra("heard",lastHeard));}
 private boolean waitingForWake(){return wakeRequired&&System.currentTimeMillis()>wakeUntil&&pendingCall.isEmpty();}
 private void say(String s){report(s);if(ttsReady&&tts!=null){tts.setLanguage(Locale.forLanguageTag(lang));tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"reply");}}
 private void schedule(long delay){h.removeCallbacks(retry);if(running)h.postDelayed(retry,delay);}
 private void releaseRecognizer(){SpeechRecognizer old=recognizer;recognizer=null;busy=false;if(old!=null){try{old.cancel();old.destroy();}catch(Exception ignored){}}}
 private void listen(){
  if(!running||busy||destroyed)return;
  if(tts!=null&&tts.isSpeaking()){schedule(400);return;}
  try{
   if(recognizer==null){
    boolean onDevice=Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
    if(offline&&!onDevice){stopWithMessage("Offline speech ઉપલબ્ધ નથી. Offline વિકલ્પ બંધ કરીને ફરી Start કરો.");return;}
    if(!offline&&!SpeechRecognizer.isRecognitionAvailable(this)){stopWithMessage("Speech Recognition સેવા ઉપલબ્ધ નથી. Google speech service અને microphone તપાસો.");return;}
    final SpeechRecognizer session=offline?SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);
    recognizer=session;
    session.setRecognitionListener(new RecognitionListener(){
     private boolean current(){return running&&!destroyed&&recognizer==session;}
     public void onReadyForSpeech(Bundle b){if(current())report(waitingForWake()?"Hey Jarvis બોલો":"સાંભળી રહ્યો છું…");}
     public void onBeginningOfSpeech(){} public void onRmsChanged(float f){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){if(current())report("કમાન્ડ સમજી રહ્યો છું…");}
     public void onError(int e){
      if(!current())return;
      busy=false;
      if(e==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS){stopWithMessage("Microphone permission જરૂરી છે.");return;}
      if(e==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||e==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE){
       if(autoLanguage&&!offline){autoLanguage=false;releaseRecognizer();report("Auto language ઉપલબ્ધ નથી; પસંદ કરેલી ભાષામાં ફરી પ્રયાસ.");schedule(500);return;}
       stopWithMessage("પસંદ કરેલી ભાષા ઉપલબ્ધ નથી. ભાષા બદલો અથવા Offline બંધ કરો અને ફરી Start કરો.");return;
      }
      if(e==SpeechRecognizer.ERROR_NO_MATCH||e==SpeechRecognizer.ERROR_SPEECH_TIMEOUT){speechErrors=0;schedule(350);return;}
      speechErrors++;
      releaseRecognizer();
      if(speechErrors>=5){stopWithMessage("Speech service error "+e+". ઇન્ટરનેટ, Google speech service અને microphone તપાસીને Start કરો.");return;}
      report("Speech service: "+e+" • ફરી પ્રયત્ન");
      schedule(e==SpeechRecognizer.ERROR_RECOGNIZER_BUSY?1800:900);
     }
     public void onResults(Bundle b){
      if(!current())return;
      busy=false;speechErrors=0;
      ArrayList<String> rs=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
      if(rs!=null&&!rs.isEmpty()){
       String chosen=rs.get(0);
       // Use the primary transcription. Never execute a different action from a lower-confidence hypothesis.
       lastHeard=chosen;execute(chosen,true);
      }
      schedule(650);
     }
     public void onPartialResults(Bundle b){} public void onEvent(int i,Bundle b){}
    });
   }
   Intent in=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,lang).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,offline).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);
   if(Build.VERSION.SDK_INT>=34&&autoLanguage&&!offline){
    in.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_BALANCED);
    in.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,new ArrayList<>(Arrays.asList("gu-IN","hi-IN","en-IN")));
   }
   busy=true;recognizer.startListening(in);
  }catch(Exception e){releaseRecognizer();if(++speechErrors>=5){stopWithMessage("Voice service unavailable. ફરી Start કરો.");return;}report("Voice service ફરી શરૂ થઈ રહી છે");schedule(1200);}
 }
 private void stopWithMessage(String m){running=false;h.removeCallbacks(retry);releaseRecognizer();pendingCall="";wakeUntil=0;report(m);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
 private void stop(){stopWithMessage("Listening બંધ છે");}
 @Override public void onDestroy(){destroyed=true;running=false;active=false;if(h!=null)h.removeCallbacks(retry);releaseRecognizer();if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
 private void execute(String raw,boolean voice){if(raw==null||raw.trim().isEmpty())return;
  String s=Commands.wake(raw);lastHeard=raw;if(!pendingCall.isEmpty()&&System.currentTimeMillis()>pendingUntil){pendingCall="";pendingName="";}
  if(voice&&waitingForWake()&&!Commands.hasWake(raw)&&!"stop".equals(Commands.kind(raw))){report("Hey Jarvis બોલો • wake phrase જરૂરી છે");return;}
  if(s.isEmpty()){if(Commands.hasWake(raw)){wakeUntil=System.currentTimeMillis()+15000;say("હા, બોલો");}return;}
  if(voice&&wakeRequired)wakeUntil=0;
  if(!pendingCall.isEmpty()){
   String n=pendingCall;String name=pendingName;boolean valid=System.currentTimeMillis()<pendingUntil;pendingCall="";pendingName="";
   if(valid&&s.matches("^(yes|confirm|હા|હાં|કરો|हाँ|हां|करो)$")){dial(n,true);return;}
   if(s.matches("^(no|cancel|ના|રદ|नहीं|रद्द)$")){say("Call cancelled");return;}
  }
  String k=Commands.kind(s);PhoneAccess a=PhoneAccess.instance;
  try{switch(k){
   case "stop":stop();break;
   case "home":global(a,AccessibilityService.GLOBAL_ACTION_HOME);break;
   case "back":global(a,AccessibilityService.GLOBAL_ACTION_BACK);break;
   case "lock":if(Build.VERSION.SDK_INT>=28)global(a,AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);else say("Lock needs Android 9 or later");break;
   case "scrollDown":case "scrollUp":if(a==null||!a.scroll(k.equals("scrollDown")))say("Phone Control permission અથવા scrollable screen જરૂરી");else report("Scroll કર્યું");break;
   case "upVolume":case "downVolume":getSystemService(AudioManager.class).adjustStreamVolume(AudioManager.STREAM_MUSIC,k.equals("upVolume")?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_LOWER,AudioManager.FLAG_SHOW_UI);report("Volume બદલ્યું");break;
   case "tap":if(a==null||!a.tapLabel(s.replaceFirst("^(tap|click|દબાવ(?:ો)?|ક્લિક|दबाओ|क्लिक) ","")))say("આ બટન મળ્યું નથી અથવા સુરક્ષિત રીતે દબાવી શકાતું નથી");else report("Tapped");break;
   case "search":String query=Commands.searchQuery(s);if(query.isEmpty()){say("શું શોધવું છે તે બોલો");break;}launch(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(query))));break;
   case "open":openApp(s);break;
   case "call":String number=recipient(raw);if(number.isEmpty()){say("નંબર અથવા ચોક્કસ contact નામ બોલો");break;}if(!running){dial(number,false);break;}pendingCall=number;pendingName=number;pendingUntil=System.currentTimeMillis()+30000;say("Confirm call? હા અથવા ના બોલો");break;
   case "message":message(raw);break;
   default:report("કમાન્ડ સમજાઈ નથી. ઉદાહરણ: YouTube ખોલો / WhatsApp open કરો.");
  }}catch(Exception e){say("કમાન્ડ થઈ શક્યો નહીં: "+e.getClass().getSimpleName());}
 }
 private void global(PhoneAccess a,int action){if(a==null){say("Accessibility માં DARSHAN AI Phone Control ચાલુ કરો");return;}if(a.global(action))report("Command complete");else say("આ સ્ક્રીન પર કમાન્ડ થઈ શક્યો નહીં");}
 private void launch(Intent i){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);Context c=PhoneAccess.instance!=null?PhoneAccess.instance:this;try{c.startActivity(i);report("App launch requested");}catch(Exception e){say("App ખોલી શકાઈ નહીં. એપ આગળ રાખો અને Phone Control ચાલુ કરો.");}}
 private void dial(String num,boolean direct){if(direct&&checkSelfPermission(Manifest.permission.CALL_PHONE)==PackageManager.PERMISSION_GRANTED)launch(new Intent(Intent.ACTION_CALL,Uri.parse("tel:"+Uri.encode(num))));else launch(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+Uri.encode(num))));}
 private String recipient(String raw){String n=Commands.phone(raw);if(!n.isEmpty())return n;if(checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED)return "";
  String name=Commands.wake(raw).replaceAll("(?i)(whatsapp|વોટ્સએપ|व्हाट्सएप|message|મેસેજ|मैसेज|call|ફોન કર|કોલ કર|फोन|कॉल|ને|को|કર|कर)"," ").split("[:：]")[0].trim();if(name.length()<2)return "";
  Set<String> numbers=new LinkedHashSet<>();try(Cursor c=getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,ContactsContract.CommonDataKinds.Phone.NUMBER},null,null,null)){if(c!=null)while(c.moveToNext()){String d=c.getString(0);if(d!=null&&d.equalsIgnoreCase(name)){String p=c.getString(1);if(p!=null)numbers.add(p.replaceAll("[^+0-9]",""));}}}return numbers.size()==1?numbers.iterator().next():"";}
 private void message(String raw){String[] parts=raw.split("[:：]",2);String n=recipient(parts[0]);if(n.isEmpty()){say("WhatsApp માટે phone number અથવા exact contact નામ બોલો, પછી colon અને message");return;}String msg=parts.length>1?parts[1].trim():"";if(msg.isEmpty()){int at=raw.indexOf(n);if(at>=0)msg=raw.substring(at+n.length()).replaceFirst("(?i)^\\s*(message|મેસેજ|मैसेज|કર|कर|ને|को|,|:| )+","").trim();}if(msg.isEmpty()){say("Message લખાણ સાથે ફરી કહો. WhatsApp  નંબર: message");return;}
  String digits=n.replaceAll("[^0-9]","");if(digits.length()==10)digits="91"+digits;Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+digits+"?text="+Uri.encode(msg)));
  if(getPackageManager().getLaunchIntentForPackage("com.whatsapp")!=null)i.setPackage("com.whatsapp");else if(getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b")!=null)i.setPackage("com.whatsapp.w4b");
  launch(i);say("WhatsApp draft તૈયાર. મોકલતાં પહેલા ચેક કરો.");
 }
 private void openApp(String s){
  String name=Commands.appName(s),alias=Commands.canonicalApp(name);
  if(name.isEmpty()){say("કઈ એપ ખોલવી છે તે બોલો");return;}
  if(alias.equals("settings")){launch(new Intent(android.provider.Settings.ACTION_SETTINGS));return;}
  if(alias.equals("camera")){
   Intent camera=new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
   if(camera.resolveActivity(getPackageManager())!=null){launch(camera);return;}
  }
  Map<String,String[]> map=new HashMap<>();
  map.put("whatsapp",new String[]{"com.whatsapp","com.whatsapp.w4b"});
  map.put("youtube",new String[]{"com.google.android.youtube"});
  map.put("instagram",new String[]{"com.instagram.android","com.instagram.lite"});
  map.put("chrome",new String[]{"com.android.chrome"});
  map.put("google",new String[]{"com.google.android.googlequicksearchbox"});
  map.put("camera",new String[]{"com.android.camera","com.oplus.camera","com.sec.android.app.camera"});
  map.put("calculator",new String[]{"com.google.android.calculator","com.android.calculator2","com.miui.calculator","com.coloros.calculator","com.oplus.calculator"});
  String[] pkgs=map.get(alias);
  if(pkgs!=null)for(String pkg:pkgs){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null){launch(i);return;}}
  String lookup=alias.isEmpty()?name:alias;
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  List<ResolveInfo> list=getPackageManager().queryIntentActivities(launcher,0);
  ResolveInfo exact=null, prefix=null;int prefixCount=0;
  for(ResolveInfo r:list){String label=Commands.normalize(r.loadLabel(getPackageManager()).toString());
   if(label.equals(lookup)||label.equals(name)){exact=r;break;}
   if(label.startsWith(lookup)&&lookup.length()>2){prefix=r;prefixCount++;}
  }
  ResolveInfo chosen=exact!=null?exact:(prefixCount==1?prefix:null);
  if(chosen!=null){Intent i=getPackageManager().getLaunchIntentForPackage(chosen.activityInfo.packageName);if(i!=null){launch(i);return;}}
  say("આ app મળી નથી: "+name+". સાચું નામ બોલો.");
 }
}
