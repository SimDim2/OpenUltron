package bg.simeon.jarvis;
import java.util.regex.*;
final class Wake {
 static final Pattern NAME=Pattern.compile("(?iu)^\\s*(?:джарвис|jarvis)(?:[\\s,.:!?-]+|$)");
 static boolean review(String s){
  return s.matches("(?isu)^(?:лаптоп|отвори|набери|вайбър|вайбер|viber|смс|sms|имейл|плати|преведи|изпрати|запиши|запомни|прочети|покажи|създай|подобри|моите проекти|статус|направи превод|/).*");
 }
 long until;
 String parse(String raw,long now){
  Matcher m=NAME.matcher(raw);
  boolean named=m.find();
  if(!named && now>=until)return null;
  String s=(named?raw.substring(m.end()):raw).trim();
  until=s.isEmpty()?now+8000:0;
  return s;
 }
 static boolean stop(String s){return s.matches("(?iu)(?:спри|спри слушането|стоп)[.!]?");}
}
