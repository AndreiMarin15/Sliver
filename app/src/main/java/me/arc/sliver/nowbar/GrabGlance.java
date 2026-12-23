package me.arc.sliver.nowbar;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Maps a small set of Grab order titles to safe, local display text. */
public final class GrabGlance {
 public static final String PACKAGE="com.grabtaxi.passenger";
 static final long WINDOW=90*60*1000L,PAIR_WINDOW=20*60*1000L;
 private static final String TIME="(0?[1-9]|1[0-2]):([0-5][0-9])\\s*([AP]M)";
 private static final Pattern ETA=Pattern.compile("^(?:ETA\\s*:?\\s*)?"+TIME+"\\s*[-–—]\\s*"+TIME+"$",Pattern.CASE_INSENSITIVE);
 private static final String ARRIVAL_PREFIX="(?:arriving by|arrives by|estimated arrival(?: time)?)";
 private static final Pattern ARRIVAL=Pattern.compile(
  "(?:^|[\\r\\n•·])\\s*(?:GrabFood\\s+)?"+ARRIVAL_PREFIX+"\\s*:?\\s*"+TIME+
  "(?=\\s*(?:$|[\\r\\n•·]|(?:on time|delayed|early)\\b))",Pattern.CASE_INSENSITIVE);
 private static final Pattern TIME_ONLY=Pattern.compile("^"+TIME+"$",Pattern.CASE_INSENSITIVE);
 private GrabGlance(){}
 static String normalized(CharSequence title){
  if(title==null||title.length()>100)return "";
  return title.toString().trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);
 }
 public static String status(CharSequence title){
  String s=normalized(title);
  if(s.equals("in the kitchen")||s.equals("preparing your order")||s.equals("your order is being prepared"))return "In the kitchen";
  if(s.equals("on the way")||s.equals("your order is on the way")||s.equals("your rider is on the way")||s.equals("out for delivery"))return "On the way";
  if(s.equals("rider arriving")||s.equals("your rider is arriving")||s.equals("your driver is arriving"))return "Rider arriving";
  return "";
 }
 public static boolean ended(CharSequence title){
  String s=normalized(title);
  return s.matches("^(?:your )?(?:order |delivery )?(?:has been |is )?(?:delivered|completed|cancelled|canceled)[.!]?$")
    ||s.matches("^(?:your )?order (?:has arrived|was cancelled|was canceled)[.!]?$");
 }
 public static boolean fresh(long posted,long now){return posted>0&&posted<=now&&now-posted<=WINDOW;}
 public static boolean paired(long a,long b){return a>0&&b>0&&Math.abs(a-b)<=PAIR_WINDOW;}
 public static String eta(CharSequence title){
  if(title==null||title.length()>45)return "";
  Matcher m=ETA.matcher(title.toString().trim());
  if(!m.matches())return "";
  String first=m.group(3).toUpperCase(Locale.ROOT),second=m.group(6).toUpperCase(Locale.ROOT);
  int a=minute(m.group(1),m.group(2),first),b=minute(m.group(4),m.group(5),second);
  int span=(b-a+1440)%1440;
  if(span<=0||span>120)return "";
  return Integer.parseInt(m.group(1))+":"+m.group(2)+" "+first+" – "+Integer.parseInt(m.group(4))+":"+m.group(5)+" "+second;
 }
 public static String arrival(CharSequence value){
  if(value==null||value.length()>420)return "";
  Matcher m=ARRIVAL.matcher(value);
  return m.find()?namedArrival(m):"";
 }
 public static String splitArrival(CharSequence headline,CharSequence value){
  if(!normalized(headline).matches(ARRIVAL_PREFIX+"\\s*:?"))return "";
  if(value==null||value.length()>24)return "";
  Matcher m=TIME_ONLY.matcher(value.toString().trim());
  return m.matches()?namedArrival(m):"";
 }
 private static String namedArrival(Matcher m){
  return "By "+Integer.parseInt(m.group(1))+":"+m.group(2)+" "+m.group(3).toUpperCase(Locale.ROOT);
 }
 public static String widgetDetail(String detail){
  String[] parts=detail.split(" – ",-1);
  if(parts.length!=2)return detail;
  String a=parts[0],b=parts[1];
  if(a.length()>=3&&b.length()>=3&&a.substring(a.length()-3).equals(b.substring(b.length()-3)))
   a=a.substring(0,a.length()-3);
  return a+"–"+b;
 }
 private static int minute(String h,String m,String half){return (Integer.parseInt(h)%12)*60+Integer.parseInt(m)+(half.equals("PM")?720:0);}
}
