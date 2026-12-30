package com.darshan.assistant;

import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.*;import android.database.Cursor;import android.media.AudioManager;import android.net.Uri;import android.os.*;import android.provider.ContactsContract;import android.speech.*;import android.speech.tts.TextToSpeech;import android.accessibilityservice.AccessibilityService;import java.util.*;

public class VoiceService extends Service {
 public static final String STATUS="com.darshan.assistant.STATUS";
 public static final String START="start",STOP="stop",COMMAND="command";
 private Handler h; private SpeechRecognizer recognizer; private TextToSpeech tts; private boolean running=false,busy=false,ttsReady=false,awaitWake=false,offline=false; private String lang="gu-IN"; private String pendingCall=""; private long pendingUntil=0; private String pendingName="";
 private final Runnable retry=()->listen();
 @Override public void onCreate(){super.onCreate();h=new Handler(Looper.getMainLooper()); tts=new TextToSpeech(this,status->{ttsReady=status==TextToSpeech.SUCCESS;});}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int id){if(i==null)return START_NOT_STICKY;String a=i.getAction();
  if(STOP.equals(a)){stop();return START_NOT_STICKY;}
  if(COMMAND.equals(a)){execute(i.getStringExtra("text"),false);if(!running)stopSelf();return START_NOT_STICKY;}
  if(START.equals(a)){
   if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){report("Microphone permission આપો");stopSelf();return START_NOT_STICKY;}
   lang=i.getStringExtra("lang");if(lang==null)lang="gu-IN";offline=i.getBooleanExtra("offline",false);awaitWake=i.getBooleanExtra("wake",false);
   if(!running){try{foreground();running=true;}catch(Exception e){report("Microphone service શરૂ ન થઈ. એપ ફરી ખોલો.");stopSelf();return START_NOT_STICKY;}}
   releaseRecognizer();report(awaitWake?"Hey Jarvis બોલો":"સાંભળવા તૈયાર");schedule(300);
  }return START_NOT_STICKY;
 }
 private void foreground(){NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("jarvis_mic","DARSHAN AI listening",NotificationManager.IMPORTANCE_LOW));PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,VoiceService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);Notification n=new Notification.Builder(this,"jarvis_mic").setContentTitle("DARSHAN AI").setContentText("Voice listening active • tap Stop to end").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"STOP",stop).build()).build();if(Build.VERSION.SDK_INT>=29)startForeground(42,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);else startForeground(42,n);}
 private void report(String m){sendBroadcast(new Intent(STATUS).setPackage(getPackageName()).putExtra("status",m).putExtra("running",running));}
 private void say(String s){report(s);if(ttsReady&&tts!=null){tts.setLanguage(Locale.forLanguageTag(lang));tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"reply");}}
 private void schedule(long delay){h.removeCallbacks(retry);if(running)h.postDelayed(retry,delay);}
 private void releaseRecognizer(){if(recognizer!=null){recognizer.cancel();recognizer.destroy();recognizer=null;}busy=false;}
 private void listen(){if(!running||busy)return;if(tts!=null&&tts.isSpeaking()){schedule(600);return;}try{
  if(recognizer==null){if(!SpeechRecognizer.isRecognitionAvailable(this)&&!(Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this))){report("Speech service ઉપલબ્ધ નથી. ફોનની Speech Recognition સેટિંગ ચેક કરો.");stop();return;}
   recognizer=offline&&Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this)?SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);
   recognizer.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){report(awaitWake?"Hey Jarvis બોલો":"સાંભળી રહ્યો છું…");}
    public void onBeginningOfSpeech(){} public void onRmsChanged(float f){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){}
    public void onError(int e){busy=false;if(e==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS){report("માઇક પરવાનગી જરૂરી છે");stop();return;}if(e==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||e==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE){report("આ ભાષાની Speech Recognition ઉપલબ્ધ નથી. બીજી ભાષા પસંદ કરો.");stop();return;}report("Speech service: "+e+" • ફરી પ્રયત્ન");schedule(e==SpeechRecognizer.ERROR_RECOGNIZER_BUSY?1800:1000);}
    public void onResults(Bundle b){busy=false;ArrayList<String> rs=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(rs!=null&&!rs.isEmpty())execute(rs.get(0),true);schedule(800);}
    public void onPartialResults(Bundle b){} public void onEvent(int i,Bundle b){}
   });
  }
  Intent in=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,lang).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,offline).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);
  busy=true;recognizer.startListening(in);
 }catch(Exception e){busy=false;report("Voice service unavailable");schedule(1800);}}
 private void stop(){running=false;h.removeCallbacks(retry);releaseRecognizer();report("Listening બંધ છે");stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
 @Override public void onDestroy(){running=false;if(h!=null)h.removeCallbacks(retry);releaseRecognizer();if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
 private void execute(String raw,boolean voice){if(raw==null||raw.trim().isEmpty())return;
  String s=Commands.wake(raw);if(voice&&awaitWake&&!Commands.hasWake(raw)&&pendingCall.isEmpty())return;
  if(s.isEmpty()){say("હા, બોલો");awaitWake=false;return;}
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
   case "tap":if(a==null||!a.tapLabel(s.replaceFirst("^(tap|click|દબાવ|ક્લિક|दबाओ|क्लिक) ","")))say("આ બટન મળ્યું નથી અથવા સુરક્ષિત રીતે દબાવી શકાતું નથી");else report("Tapped");break;
   case "search":String query=s.replaceAll("(search|શોધ|सर्च|खोज|કર|कर)","").trim();launch(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(query))));break;
   case "open":openApp(s);break;
   case "call":String number=recipient(raw);if(number.isEmpty()){say("નંબર અથવા ચોક્કસ contact નામ બોલો");break;}if(!running){dial(number,false);break;}pendingCall=number;pendingName=number;pendingUntil=System.currentTimeMillis()+30000;say("Confirm call? હા અથવા ના બોલો");break;
   case "message":message(raw);break;
   default:say("કમાન્ડ સમજાઈ નથી. Open app, call, message, home, back, lock અથવા scroll બોલો.");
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
 private void openApp(String s){String name=s.replaceAll("(?i)(open|ખોલો|ખોલ|खोलो|खोल|app|એપ|ऐप)","").trim();Map<String,String> map=new HashMap<>();map.put("whatsapp","com.whatsapp");map.put("વોટ્સએપ","com.whatsapp");map.put("વ્હોટ્સએપ","com.whatsapp");map.put("व्हाट्सएप","com.whatsapp");map.put("youtube","com.google.android.youtube");map.put("યુટ્યુબ","com.google.android.youtube");map.put("यूट्यूब","com.google.android.youtube");map.put("instagram","com.instagram.android");map.put("ઇન્સ્ટાગ્રામ","com.instagram.android");map.put("chrome","com.android.chrome");map.put("ગૂગલ","com.google.android.googlequicksearchbox");map.put("google","com.google.android.googlequicksearchbox");map.put("camera","com.android.camera");
  String pkg=map.get(name);if(pkg!=null){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null){launch(i);return;}}
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> list=getPackageManager().queryIntentActivities(launcher,0);ResolveInfo chosen=null;for(ResolveInfo r:list){String label=r.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT);if(label.equals(name)){chosen=r;break;}if(label.startsWith(name)&&name.length()>2){if(chosen!=null){chosen=null;break;}chosen=r;}}if(chosen!=null){Intent i=getPackageManager().getLaunchIntentForPackage(chosen.activityInfo.packageName);if(i!=null){launch(i);return;}}say("આ app ઇન્સ્ટોલ છે કે નહીં અને નામ તપાસો");
 }
}
