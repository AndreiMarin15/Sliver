package me.arc.sliver.notifications;

import java.util.List;

/** Bounded, plain text assembled only from fields the app included in its alert. */
public final class NoticeExpansion {
 public static final int MAX=4096, MAX_LINES=8;
 private NoticeExpansion(){}
 public static String plain(CharSequence text,int max){
  if(text==null||max<=0)return "";
  int stop=Math.min(max,text.length());
  if(stop>0&&stop<text.length()&&Character.isHighSurrogate(text.charAt(stop-1)))stop--;
  return text.subSequence(0,stop).toString().trim();
 }
 // The explicit Android flag wins. Older senders may supply only a conversation title.
 public static boolean group(Boolean advertised,CharSequence title){
  return advertised!=null?advertised:!plain(title,100).isEmpty();
 }
 public static final class Conversation {
  private final boolean group;
  private String previous;
  public Conversation(boolean group){this.group=group;}
  public String line(String name,String text){
   if(text.isEmpty())return "";
   if(!group)return text;
   boolean changed=!name.equals(previous);
   previous=name;
   return changed&&!name.isEmpty()?name+": "+text:text;
  }
 }
 public static boolean exposesAdditionalText(String preview,String detail){
  if(preview.equals(detail))return false;
  String shortText=clean(preview),longText=clean(detail);
  return !longText.isEmpty()&&!shortText.equals(longText)&&!shortText.endsWith(": "+longText);
 }
 private static String clean(String text){
  return text.replaceAll("\\s+"," ").replaceFirst("(?:…|\\.{3})$","").trim();
 }
 public static String body(String preview,String big,List<String> messages,List<String> inbox){
  String lines=join(messages);
  if(!lines.isEmpty())return lines;
  lines=join(inbox);
  return !lines.isEmpty()?lines:!big.isEmpty()?big:preview;
 }
 private static String join(List<String> lines){
  StringBuilder out=new StringBuilder();
  for(int i=Math.max(0,lines.size()-MAX_LINES);i<lines.size()&&out.length()<MAX;i++){
   String next=plain(lines.get(i),MAX-out.length()-1);
   if(next.isEmpty())continue;
   if(out.length()>0)out.append('\n');
   out.append(next);
  }
  return out.toString();
 }
}
