package me.arc.sliver.calendar;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** In-memory shortcuts for a single confirmed calendar occurrence. */
public final class CoverEventActions {
 public static final String PREF="next_event_actions";
 private static final Pattern URL=Pattern.compile("https://[^\\s<>\"']+",Pattern.CASE_INSENSITIVE);
 public final String location,meeting;
 public CoverEventActions(String location,String description){
  meeting=firstMeeting(location,description);
  String clean=location==null?"":location.trim();
  if(clean.length()>500||clean.contains("://")||clean.indexOf('@')>=0)clean="";
  this.location=clean;
 }
 private static String firstMeeting(String... candidates){
  for(String value:candidates){
   if(value==null)continue;
   Matcher links=URL.matcher(value.substring(0,Math.min(24576,value.length())));
   while(links.find()){
    String link=links.group().replace("&amp;","&").replaceFirst("[),.\\]}]+$","");
    if(link.length()<=4096&&isMeeting(link))return link;
   }
  }
  return null;
 }
 static boolean isMeeting(String link){
  try{
   URI uri=new URI(link);
   if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null
     ||uri.getRawUserInfo()!=null||(uri.getPort()!=-1&&uri.getPort()!=443))return false;
   String host=uri.getHost().toLowerCase(Locale.ROOT),path=uri.getPath().toLowerCase(Locale.ROOT);
   if(host.equals("meet.google.com"))return path.matches("/[a-z]{3}-[a-z]{4}-[a-z]{3}/?")||path.startsWith("/lookup/");
   if(host.equals("teams.microsoft.com")||host.equals("teams.live.com"))
    return path.startsWith("/l/meetup-join/")||path.startsWith("/meet/");
   if(host.equals("zoom.us")||host.endsWith(".zoom.us"))
    return path.startsWith("/j/")||path.startsWith("/my/")||path.startsWith("/wc/join/")||path.startsWith("/w/");
   if(host.equals("webex.com")||host.endsWith(".webex.com"))
    return path.startsWith("/meet/")||path.startsWith("/join/")||path.endsWith("/j.php");
  }catch(java.net.URISyntaxException|RuntimeException invalid){}
  return false;
 }
}
