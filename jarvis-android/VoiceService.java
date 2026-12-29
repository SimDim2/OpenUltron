package bg.simeon.jarvis;
import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import android.media.*;
import java.util.*;
import java.io.*;
import org.json.JSONObject;

public final class VoiceService extends Service implements RecognitionListener {
 static final String CHANNEL="jarvis_voice", STOP="stop";
 static final int ID=31;
 final Handler handler=new Handler(Looper.getMainLooper());
 final Wake wake=new Wake();
 SpeechRecognizer mic;
 MediaPlayer player;
 volatile boolean running; boolean processing;
 int failures;
 String key;
 static volatile String state="Режимът е изключен";
 static volatile String pending;
 public IBinder onBind(Intent i){return null;}
 Notification notice(String text){
  int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),flags);
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,VoiceService.class).setAction(STOP),flags);
  return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
   .setContentTitle("Jarvis • микрофон").setContentText(text).setOnlyAlertOnce(true)
   .setContentIntent(open).setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE)
   .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Спри",stop).build()).build();
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i==null||STOP.equals(i.getAction())){finish("Слушането е спряно");return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  key=i.getStringExtra("session");
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Гласов режим",NotificationManager.IMPORTANCE_LOW));
  if(key==null||key.isEmpty()||!nm.areNotificationsEnabled()||nm.getNotificationChannel(CHANNEL).getImportance()==0){
   finish("Разреши известията и се свържи отново.");return START_NOT_STICKY;
  }
  try{
   state="Кажи „Джарвис“";
   startForeground(ID,notice(state),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
   running=true;
   mic=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
   mic.setRecognitionListener(this);
   listen();
  }catch(RuntimeException ex){finish("Локалният гласов режим е недостъпен.");}
  return START_NOT_STICKY;
 }
 void update(String s){
  if(!running)return;
  state=s;getSystemService(NotificationManager.class).notify(ID,notice(s));
 }
 void listen(){
  if(!running||processing)return;
  try{
   mic.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bg-BG")
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false));
  }catch(RuntimeException e){finish("Няма локално разпознаване.");}
 }
 void next(long ms){
  if(!running)return;
  processing=false;
  handler.removeCallbacksAndMessages(null);
  handler.postDelayed(this::listen,ms);
 }
 void finish(String msg){
  state=msg;running=false;stopForeground(STOP_FOREGROUND_REMOVE);
  android.widget.Toast.makeText(this,msg,android.widget.Toast.LENGTH_LONG).show();stopSelf();
 }
 public void onDestroy(){
  running=false;handler.removeCallbacksAndMessages(null);
  if(mic!=null)mic.destroy();
  if(player!=null)player.release();
  key=null;super.onDestroy();
 }
 public void onResults(Bundle b){
  if(!running||processing)return;
  failures=0;
  ArrayList<String> words=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
  if(words==null||words.isEmpty()){next(500);return;}
  String s=wake.parse(words.get(0),SystemClock.elapsedRealtime());
  if(s==null){update("Кажи „Джарвис“");next(300);return;}
  if(s.isEmpty()){update("Слушам за въпрос…");next(250);return;}
  if(Wake.stop(s)){finish("Слушането е спряно");return;}
  if(s.matches("(?iu)^(лаптоп|отвори|набери|вайбър|вайбер|viber|смс|sms|имейл|плати|преведи|изпрати|направи превод|запиши|запомни|прочети|покажи).*")){
   pending=s;finish("Отвори Jarvis и прегледай командата.");return;
  }
  processing=true;update("Обработвам въпроса…");
  final String session=key;
  new Thread(()->{
   try{
    String a=new JSONObject(new String(Main.post("ask",s,session),"UTF-8")).getString("answer");
    if(!running)return;
    byte[] audio=Main.post("speech",a,session);
    handler.post(()->play(audio));
   }catch(Exception e){handler.post(()->{if(running)finish("Провери кода, Tailscale и връзката с Jarvis.");});}
  }).start();
 }
 void play(byte[] data){
  if(!running)return;
  File f=null;
  try{
   f=File.createTempFile("reply",".wav",getCacheDir());
   try(FileOutputStream o=new FileOutputStream(f)){o.write(data);}
   player=new MediaPlayer();player.setDataSource(f.getPath());player.prepare();
   player.setOnCompletionListener(p->{p.release();player=null;update("Кажи „Джарвис“");next(650);});
   player.setOnErrorListener((p,a,b)->{finish("Грешка при възпроизвеждане");return true;});
   player.start();
  }catch(Exception e){finish("Грешка при гласовия отговор");}finally{if(f!=null)f.delete();}
 }
 public void onError(int n){
  if(!running||processing)return;
  if(n==6||n==7){next(650);return;}
  if(n==12||n==13){finish("Няма наличен локален модел за български.");return;}
  if(n==9||++failures>=3){finish("Гласов режим спрян. Грешка "+n);return;}
  next(1500L*failures);
 }
 public void onReadyForSpeech(Bundle b){}
 public void onBeginningOfSpeech(){}
 public void onRmsChanged(float f){}
 public void onBufferReceived(byte[] a){}
 public void onEndOfSpeech(){}
 public void onPartialResults(Bundle b){}
 public void onEvent(int n,Bundle b){}
}

