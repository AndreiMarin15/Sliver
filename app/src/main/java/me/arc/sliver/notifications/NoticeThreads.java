package me.arc.sliver.notifications;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** A merge of active notification snapshots, never a persistent chat history. */
final class NoticeThreads {
 static String fullText(CharSequence text){return text==null?"":text.toString().trim();}
 static String senderKey(String shortcut,String chat,boolean group,String identity,String name,String noticeKey){
  String sid=shortcut==null?"":shortcut;
  String person=identity.isEmpty()?"name:"+name.trim().toLowerCase(java.util.Locale.ROOT):"id:"+identity;
  if(name.isEmpty()&&identity.isEmpty())
   return "unknown:"+noticeKey;
  if(group)return "group:"+(sid.isEmpty()?chat.isEmpty()?noticeKey:chat:sid)+"\u001f"+person;
  // A direct conversation shortcut is an app-assigned identity; don't combine distinct
  // shortcuts just because their contacts display the same name.
  return !sid.isEmpty()?"direct:"+sid:"sender:"+person;
 }
 static final class Line<T> {
  final T source;
  final String sender, text;
  final long when;
  Line(T source,String sender,String text,long when){this.source=source;this.sender=sender;this.text=text;this.when=when;}
 }
 private static final class Identity {
  final String sender,text;
  final long when;
  final int occurrence;
  Identity(Line<?> line,int occurrence){this.sender=line.sender;this.text=line.text;this.when=line.when;this.occurrence=occurrence;}
  @Override public boolean equals(Object other){
   if(!(other instanceof Identity))return false;
   Identity i=(Identity)other;
   return when==i.when&&occurrence==i.occurrence&&sender.equals(i.sender)&&text.equals(i.text);
  }
  @Override public int hashCode(){return Objects.hash(sender,text,when,occurrence);}
 }
 /** Newest source first; dedupe overlapping snapshots without dropping same-text sends. */
 static <T> List<Line<T>> merge(List<List<Line<T>>> snapshots){
  Map<Identity,Line<T>> unique=new LinkedHashMap<>();
  for(List<Line<T>> snapshot:snapshots){
   Map<Identity,Integer> counts=new LinkedHashMap<>();
   for(Line<T> line:snapshot){
    Identity base=new Identity(line,0);
    Integer n=counts.get(base);
    int index=n==null?0:n;
    counts.put(base,index+1);
    Identity key=new Identity(line,index);
    if(!unique.containsKey(key))unique.put(key,line);
   }
  }
  ArrayList<Line<T>> out=new ArrayList<>(unique.values());
  Collections.sort(out,new Comparator<Line<T>>(){public int compare(Line<T> a,Line<T> b){return Long.compare(a.when,b.when);}});
  return out;
 }
}
