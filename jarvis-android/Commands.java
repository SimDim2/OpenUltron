package bg.simeon.jarvis;
import java.util.regex.Pattern;
final class Commands {
 static String desktop(String s){
  String t=s.toLowerCase(java.util.Locale.ROOT).replaceFirst("[.!?]+$","");
  if(t.matches("(лаптоп[:,]? отвори |отвори на лаптопа )калкулатор(а)?"))return "calc";
  if(t.matches("(лаптоп[:,]? отвори |отвори на лаптопа )бележник(а)?"))return "notes";
  return null;
 }
 static final Pattern pay=Pattern.compile("(?iu)^плати ([0-9]{1,7}(?:[.,][0-9]{1,2})?) (?:евро|eur) на ([\\p{L}][\\p{L} .'-]{0,59})$");
 static final Pattern sms=Pattern.compile("(?iu)^(?:смс|sms) до ([+]?[0-9]{3,15}): +(.+)$");
 static final Pattern mail=Pattern.compile("(?iu)^имейл до ([a-z0-9._+-]+@[a-z0-9.-]+[.][a-z]{2,}): +(.+)$");
 static final Pattern reserved=Pattern.compile("(?iu)^(плати|преведи|смс|sms|имейл до|направи превод|изпрати пари)\\b");
}
