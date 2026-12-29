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
 boolean repeat; ToneGenerator tone;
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
   repeat=i.getBooleanExtra("repeat",false);
   tone=new ToneGenerator(AudioManager.STREAM_MUSIC,65);
   if(!i.getBooleanExtra("direct",false)&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){
    mic=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
    mic.setRecognitionListener(this);
    listen();
   }else capture();
  }catch(RuntimeException ex){finish("Локалният гласов режим е недостъпен.");}
  return START_NOT_STICKY;
 }
 void update(String s){
  if(!running)return;
  state=s;getSystemService(NotificationManager.class).notify(ID,notice(s));
 }
 void listen(){
  if(!running||processing)return;
  if(mic==null){finish("Гласовият разговор приключи.");return;}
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
  if(tone!=null)tone.release();
  if(player!=null)player.release();
  key=null;super.onDestroy();
 }
 public void onResults(Bundle b){
  if(!running||processing)return;
  failures=0;
  ArrayList<String> words=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
  if(words==null||words.isEmpty()){next(500);return;}
  if(!Wake.NAME.matcher(words.get(0)).find()){next(450);return;}
  capture();
 }
 void capture(){
  if(!running)return;
  processing=true;
  update("След сигнала говори поне две секунди");
  handler.postDelayed(()->{
   if(!running)return;
   if(!tone.startTone(ToneGenerator.TONE_PROP_BEEP,140)){finish("Няма сигнал.");return;}
   handler.postDelayed(()->{if(running)new Thread(this::verify).start();},210);
  },400);
 }
 byte[] record()throws IOException {
  int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
  if(min<0)throw new IOException();
  AudioRecord r=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,
   AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,6400));
  try{
   r.startRecording();
   byte[] frame=new byte[640];
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   int voiced=0,quiet=0;
   for(int i=0;running&&i<750;i++){
    int n=r.read(frame,0,frame.length);
    if(n!=640)throw new IOException();
    data.write(frame,0,n);
    long energy=0;
    for(int j=0;j<n;j+=2){
     int v=(frame[j]&255)|(frame[j+1]<<8);
     energy+=(long)v*v;
    }
    if(energy>320L*270*270){voiced++;quiet=0;}else quiet++;
    if(voiced>=8&&quiet>=48)break;
    if(i>225&&voiced<8)return null;
   }
   return voiced>=8?data.toByteArray():null;
  }finally{r.release();}
 }
 void idle(String reason){
  if(!running)return;
  if(mic==null){finish(reason);return;}
  update(reason+" • Кажи „Джарвис“");next(650);
 }
 void verify(){
  String session=key;
  try{
   byte[] data=record();
   if(!running)return;
   if(data==null){handler.post(()->idle("Няма реч"));return;}
   handler.post(()->update("Сравнявам гласа на лаптопа…"));
   JSONObject r=new JSONObject(new String(Main.send("owner-voice",data,session),"UTF-8"));
   if(!running)return;
   if(!"verified".equals(r.optString("status"))){
    handler.post(()->idle("Гласът не е потвърден"));return;
   }
   String s=r.getString("text").trim();
   if(s.isEmpty()){handler.post(()->idle("Повтори въпроса"));return;}
   if(Wake.stop(s)){handler.post(()->finish("Слушането е спряно"));return;}
   if(Wake.review(s)){
    handler.post(()->{if(running){pending=s;
     if(Main.visible&&!getSystemService(KeyguardManager.class).isDeviceLocked()){
      startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP));
     }
     finish("Отвори Jarvis и прегледай командата.");}});return;
   }
   if(!running)return;
   handler.post(()->update("Гласът съвпада • обработвам въпроса"));
   String a=new JSONObject(new String(Main.post("ask",s,session),"UTF-8")).getString("answer");
   if(!running)return;
   byte[] audio=Main.post("speech",a,session);
   handler.post(()->play(audio));
  }catch(Exception e){handler.post(()->{if(running)finish("Провери микрофона, Tailscale и кода на Jarvis.");});}
 }
 void play(byte[] data){
  if(!running)return;
  File f=null;
  try{
   f=File.createTempFile("reply",".wav",getCacheDir());
   try(FileOutputStream o=new FileOutputStream(f)){o.write(data);}
   player=new MediaPlayer();player.setDataSource(f.getPath());player.prepare();
   player.setOnCompletionListener(p->{p.release();player=null;if(repeat)capture();else idle("Готово");});
   player.setOnErrorListener((p,a,b)->{finish("Грешка при възпроизвеждане");return true;});
   player.start();
  }catch(Exception e){finish("Грешка при гласовия отговор");}finally{if(f!=null)f.delete();}
 }
 public void onError(int n){
  if(!running||processing)return;
  if(n==6||n==7){next(650);return;}
  if(n==12||n==13){mic.destroy();mic=null;capture();return;}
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

