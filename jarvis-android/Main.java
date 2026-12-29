package bg.simeon.jarvis;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.os.*;
import android.view.*;
import android.speech.*;
import android.media.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import org.json.JSONObject;

public class Main extends Activity implements RecognitionListener {
 LinearLayout layout; EditText code,question; TextView status,answer; CheckBox loop;
 SpeechRecognizer recognizer; MediaPlayer player; volatile boolean active; boolean busy,listening; String key="";
 
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 <T extends TextView>T add(T v,String s){
  v.setText(s);v.setTextSize(17);v.setTextColor(0xffe6faf6);v.setPadding(dp(12),dp(12),dp(12),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);layout.addView(v,p);return v;
 }
 void button(String s,Runnable action){Button b=add(new Button(this),s);b.setAllCaps(false);b.setBackgroundColor(0xff145e57);b.setOnClickListener(v->action.run());}
 public void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  ScrollView scroll=new ScrollView(this);layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(dp(18),dp(40),dp(18),dp(48));layout.setBackgroundColor(0xff091720);scroll.addView(layout);setContentView(scroll);
  add(new TextView(this),"J A R V I S    /    01").setTextSize(26);
  status=add(new TextView(this),"Включи Tailscale и въведи кода от J.");
  code=add(new EditText(this),"");code.setHint("Код за Samsung");code.setInputType(129);code.setSaveEnabled(false);
  button("Свържи лаптопа",()->{if(!busy){key=code.getText().toString().trim().toLowerCase(Locale.ROOT);code.setText("");request("pair","");}});
  question=add(new EditText(this),"");question.setHint("Напиши команда");question.setSaveEnabled(false);
  button("Говори / Спри",()->{if(listening||player!=null||busy){loop.setChecked(false);stopAudio();return;}listen();});
  loop=add(new CheckBox(this),"Слушай отново след гласов отговор");
  button("Избери контакт за набиране",()->launch(new Intent(Intent.ACTION_PICK,android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI),71));
  button("Изпълни",()->command(question.getText().toString().trim()));
  answer=add(new TextView(this),"");
  add(new TextView(this),"Отвори Viber • Отвори Gmail • Отвори Instagram • Отвори калкулатора • Набери 088… • Вайбър: Здравей");
  add(new TextView(this),"SMS до 0881234567: Здравей • Имейл до test@example.org: Здравей • Плати 20 евро на Иван (само преглед)");
  add(new TextView(this),"Микрофонът използва разпознаването на Android, което може да праща звук към доставчика. Разговорът спира при излизане.");
 }
 void launch(Intent i){try{if(i==null)throw new Exception();startActivity(i);}catch(Exception e){status.setText("Приложението не е достъпно.");}}

 void launch(Intent i,int request){
  try{startActivityForResult(i,request);}catch(Exception ex){status.setText("Няма достъпно приложение за контакти.");}
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=71||result!=RESULT_OK||data==null||data.getData()==null)return;
  String field=android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER;
  try(android.database.Cursor row=getContentResolver().query(data.getData(),new String[]{field},null,null,null)){
   if(row!=null&&row.moveToFirst())question.setText("Набери "+android.telephony.PhoneNumberUtils.normalizeNumber(row.getString(0)));
  }catch(Exception ex){status.setText("Не успях да прочета избрания номер.");}
 }
 boolean local(String s){
  String input=s.replaceFirst("(?iu)^(джарвис|jarvis)[, ]+","").trim();
  java.util.regex.Matcher m=Commands.pay.matcher(input);
  if(m.matches()&&new java.math.BigDecimal(m.group(1).replace(',','.')).signum()>0){
   loop.setChecked(false);
   new AlertDialog.Builder(this).setTitle("Преглед на плащане")
    .setMessage(m.group(1)+" EUR → "+m.group(2)+"\nПолучателят не е проверен. Въведи и потвърди превода в Revolut. Jarvis не изпраща данни или пари.")
    .setNegativeButton("Отказ",null).setPositiveButton("Отвори Revolut",(dialog,which)->launch(getPackageManager().getLaunchIntentForPackage("com.revolut.revolut"))).show();
   return true;
  }
  m=Commands.sms.matcher(input);
  if(m.matches()){
   launch(new Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",m.group(1),null)).putExtra("sms_body",m.group(2)));return true;
  }
  m=Commands.mail.matcher(input);
  if(m.matches()){
   launch(new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:"+Uri.encode(m.group(1),"@")+"?body="+Uri.encode(m.group(2)))));return true;
  }
  if(Commands.reserved.matcher(input).find()){
   status.setText("Провери формата на командата. Нищо не е изпратено.");return true;
  }
  return false;
 }
 void command(String s){
  if(busy||s.isEmpty())return;
  stopAudio();question.setText(s);if(local(s))return;String t=s.toLowerCase(Locale.ROOT).replaceFirst("^(джарвис|jarvis)[, ]+","").replaceFirst("[.!?]+$","");
  String[] names={"(вайбър|вайбер|viber)","(gmail|джимейл|джи мейл)","(instagram|инстаграм)","калкулатор(а)?"};
  String[] pkgs={"com.viber.voip","com.google.android.gm","com.instagram.android","com.sec.android.app.popupcalculator"};
  for(int j=0;j<names.length;j++)if(t.matches("отвори "+names[j])){launch(getPackageManager().getLaunchIntentForPackage(pkgs[j]));return;}
  if(t.matches("набери [+0-9 -]+")){String num=t.substring(7).replaceAll("[ -]","");if(num.matches("[+]?[0-9]{3,15}"))launch(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+num)));return;}
  String msg=s.replaceFirst("(?iu)^(вайбър|вайбер|viber)[:, ]+","");if(!msg.equals(s)&&!msg.isEmpty()){launch(new Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkgs[0]).putExtra(Intent.EXTRA_TEXT,msg));return;}
  speak=true;request("ask",s);
 }
 byte[] post(String path,String s)throws Exception{
  HttpsURLConnection c=(HttpsURLConnection)new URL("https://"+Endpoint.host+"/"+path).openConnection();
  try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(60000);c.setDoOutput(true);c.setRequestMethod("POST");c.setRequestProperty("Authorization","Bearer "+key);c.setRequestProperty("Content-Type","text/plain; charset=utf-8");
   try(OutputStream out=c.getOutputStream()){out.write(s.getBytes("UTF-8"));}
   if(c.getResponseCode()==401)throw new SecurityException();
   try(InputStream in=c.getInputStream()){ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] a=new byte[8192];int n;while((n=in.read(a))>0){if(buf.size()>12000000)throw new IOException();buf.write(a,0,n);}return buf.toByteArray();}
  }finally{c.disconnect();}
 }
 void request(String path,String s){
  if(key.isEmpty()){status.setText("Въведи кода от J.");return;}
  busy=true;status.setText("Свързвам се…");
  new Thread(()->{
   try{JSONObject r=new JSONObject(new String(post(path,s),"UTF-8"));String value=path.equals("pair")?"Свързан с лаптопа.":r.getString("answer");
    runOnUiThread(()->{answer.setText(value);status.setText("Готово");});
    if(path.equals("ask")&&active&&!value.contains("```")){
     byte[] wav=post("speech",value);File f=File.createTempFile("voice",".wav",getCacheDir());
     try(FileOutputStream out=new FileOutputStream(f)){out.write(wav);}
     runOnUiThread(()->{try{if(active&&speak){player=new MediaPlayer();player.setDataSource(f.getPath());player.prepare();player.setOnCompletionListener(p->{stopAudio();if(loop.isChecked())listen();});player.start();}}catch(Exception e){stopAudio();}finally{f.delete();}});
    }
   }catch(Exception e){runOnUiThread(()->{if(e instanceof SecurityException){key="";status.setText("Провери кода от J.");}else status.setText("Грешка при връзката или гласа. Провери Tailscale и Jarvis Mobile.");});}
   finally{runOnUiThread(()->busy=false);}
  }).start();
 }
 boolean speak;
 void stopAudio(){speak=false;if(player!=null){player.release();player=null;}if(listening){listening=false;recognizer.cancel();}status.setText("Готово");}
 protected void onResume(){super.onResume();active=true;}
 protected void onPause(){active=false;loop.setChecked(false);stopAudio();super.onPause();}
 protected void onDestroy(){if(recognizer!=null)recognizer.destroy();super.onDestroy();}
 void listen(){
  if(!active||busy||listening)return;
  if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0){requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},1);return;}
  if(!SpeechRecognizer.isRecognitionAvailable(this)){status.setText("Няма разпознаване на реч.");return;}
  if(recognizer==null){recognizer=SpeechRecognizer.createSpeechRecognizer(this);recognizer.setRecognitionListener(this);}
  listening=true;status.setText("Слушам…");
  recognizer.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bg-BG").putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,"free_form").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true));
 }
 public void onResults(Bundle b){if(!active||!listening)return;listening=false;ArrayList<String> words=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(words!=null&&!words.isEmpty())command(words.get(0));}
 public void onError(int n){if(listening){listening=false;status.setText("Грешка при слушане "+n+". Натисни „Говори“ отново.");}}
 public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float f){} public void onBufferReceived(byte[] a){} public void onEndOfSpeech(){} public void onPartialResults(Bundle b){} public void onEvent(int n,Bundle b){}
}
