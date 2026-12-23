package me.arc.sliver.notifications;

import java.util.LinkedHashMap;

/** Process-local acknowledgment of a specific notification version, not an app or a contact. */
public final class HandledNotices {
 private static final int MAX=128;
 private final LinkedHashMap<String,Revision> handled=new LinkedHashMap<>();
 public static final class Revision {
  final long posted,messageTime;
  final int messageTag,kind;
  Revision(long posted,long messageTime,int messageTag){this(posted,messageTime,messageTag,1);}
  Revision(long posted,long messageTime,int messageTag,int kind){
   this.posted=posted;this.messageTime=messageTime;this.messageTag=messageTag;this.kind=kind;
  }
  public boolean stillSame(Revision newer){
   if(messageTime>0&&newer.messageTime>0)
    return kind==newer.kind&&messageTime==newer.messageTime&&messageTag==newer.messageTag;
   return posted==newer.posted;
  }
 }
 public void remember(String key,Revision r){
  handled.remove(key);handled.put(key,r);
  if(handled.size()>MAX)handled.remove(handled.keySet().iterator().next());
 }
 public boolean hidden(String key,Revision current){
  Revision previous=handled.get(key);
  if(previous==null)return false;
  return previous.stillSame(current);
 }
 void reset(){handled.clear();}
}
