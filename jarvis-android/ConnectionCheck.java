package bg.simeon.jarvis;
import java.net.*;
import javax.net.ssl.*;
import java.io.IOException;

final class ConnectionCheck {
 static String run(String host) {
  HttpsURLConnection c=null;
  try {
   c=(HttpsURLConnection)new URL("https://"+host+"/pair").openConnection();
   c.setConnectTimeout(6000);
   c.setReadTimeout(6000);
   c.setInstanceFollowRedirects(false);
   c.setUseCaches(false);
   c.setRequestMethod("POST");
   c.setDoOutput(true);
   c.setFixedLengthStreamingMode(0);
   c.getOutputStream().close();
   return result(c.getResponseCode());
  } catch(UnknownHostException e){return "Адресът не се открива. Провери Tailscale и DNS.";}
    catch(SSLException e){return "Проблем с HTTPS. Не въвеждай код.";}
    catch(SocketTimeoutException e){return "Времето изтече. Провери Tailscale и лаптопа.";}
    catch(IOException e){return "Няма връзка. Провери Tailscale и Jarvis Mobile.";}
    finally{if(c!=null)c.disconnect();}
 }
 static String result(int status){
  if(status==401)return "Сървърът отговаря и изисква код. Тестът не променя сесията.";
  if(status==502||status==503)return "Няма достъп до Jarvis Mobile. Провери меню J.";
  return "Неочакван отговор HTTP "+status+". Не въвеждай код.";
 }
}
