package bg.simeon.jarvis;
public class ConnectionCheckTest {
 public static void main(String[] args) {
  assert ConnectionCheck.result(401).contains("изисква код");
  assert ConnectionCheck.result(200).contains("Не въвеждай");
  assert ConnectionCheck.result(302).contains("Не въвеждай");
  assert ConnectionCheck.result(502).contains("меню J");
  assert ConnectionCheck.result(503).contains("меню J");
  System.out.println("5 connection checks passed");
  if(args.length==1)System.out.println(ConnectionCheck.run(args[0]));
 }
}
