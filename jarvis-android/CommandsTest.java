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
  System.out.println("7 checks passed");
 }
}
