package bg.simeon.jarvis;
public class CommandsTest {
 public static void main(String[] args) {
  assert Commands.pay.matcher("Плати 20 евро на Иван").matches();
  assert Commands.pay.matcher("Плати 20,15 EUR на Иван Петров").matches();
  assert !Commands.pay.matcher("Плати -1 евро на Иван").matches();
  assert !Commands.pay.matcher("Плати 20 евро на Иван\nдруга команда").matches();
  assert Commands.sms.matcher("SMS до +359888123456: Здравей").matches();
  assert Commands.mail.matcher("Имейл до test@example.org: Тест").matches();
  assert Commands.reserved.matcher("плати нещо").find();
  Wake w=new Wake();
  assert w.parse("здравей",1)==null;
  assert w.parse("джарвист",2)==null;
  assert w.parse("Джарвис!",3).isEmpty();
  assert "Как си".equals(w.parse("Как си",4));
  assert w.parse("не слушай",5)==null;
  assert w.parse("Jarvis",10).isEmpty();
  assert w.parse("късно",9000)==null;
  assert Wake.stop(w.parse("Джарвис, спри.",9001));
  assert "notes".equals(Commands.desktop("Лаптоп: отвори бележника"));
  assert "calc".equals(Commands.desktop("Отвори на лаптопа калкулатора."));
  assert Commands.desktop("Лаптоп: отвори cmd")==null;
  assert Wake.review("Плати 20 евро на Иван");
  assert Wake.review("Прочети писмата");
  assert Wake.review("Създай проект: a");
  assert !Wake.review("Колко е часът?");
  System.out.println("22 checks passed");
 }
}
