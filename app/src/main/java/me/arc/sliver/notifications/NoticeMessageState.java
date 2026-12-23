package me.arc.sliver.notifications;

import android.app.Notification;
import android.app.Person;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.StatusBarNotification;
import java.util.List;

public final class NoticeMessageState {
 private NoticeMessageState(){}
 static final class Latest {
  final long time;
  final int tag;
  final boolean outgoing;
  Latest(long time,int tag,boolean outgoing){this.time=time;this.tag=tag;this.outgoing=outgoing;}
 }
 public static long eventTime(StatusBarNotification n){
  Notification notice=n.getNotification();
  Latest message=latest(notice);
  return NoticeRecency.eventTime(message==null?0:message.time,notice==null?0:notice.when,n.getPostTime());
 }
 public static HandledNotices.Revision revision(StatusBarNotification n){
  Latest latest=latest(n.getNotification());
  if(latest!=null&&latest.time>0)return new HandledNotices.Revision(n.getPostTime(),latest.time,latest.tag,1);
  // Some messaging apps publish plain previews, then repost the same event
  // under the same key. Match only a supplied event time AND nonempty text.
  Notification notice=n.getNotification();
  try{
   Bundle extras=notice==null?null:notice.extras;
   CharSequence text=extras==null?null:extras.getCharSequence(Notification.EXTRA_TEXT);
   if(notice!=null&&notice.when>0&&text!=null&&text.length()>0){
    CharSequence title=extras.getCharSequence(Notification.EXTRA_TITLE);
    return new HandledNotices.Revision(n.getPostTime(),notice.when,java.util.Objects.hash(title==null?"":title.toString(),text.toString()),2);
   }
  }catch(RuntimeException ignored){}
  return new HandledNotices.Revision(n.getPostTime(),0,0,0);
 }
 public static boolean alreadyReplied(Notification n){
  Latest m=latest(n);
  if(m==null||!m.outgoing)return false;
  // A style marked as group chat can contain other people's notifications.
  // Only infer a completed reply from a single direct conversation.
  try{
   Bundle e=n.extras;
   return e!=null&&!e.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION,
    e.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)!=null);
  }catch(RuntimeException unsafe){return false;}
 }
 private static String identity(Person p){
  if(p==null)return "";
  String key=p.getKey();
  if(key!=null&&!key.isEmpty())return "key:"+key;
  String uri=p.getUri();return uri==null||uri.isEmpty()?"":"uri:"+uri;
 }
 private static boolean self(Person sender,Person own){
  if(sender==null)return true;
  if(own==null)return false;
  String id=identity(own),other=identity(sender);
  if(!id.isEmpty()||!other.isEmpty())return !id.isEmpty()&&id.equals(other);
  return own.getName()!=null&&own.getName().length()>0&&sender.getName()!=null
   &&own.getName().toString().contentEquals(sender.getName());
 }
 private static Latest latest(Notification n){
  Bundle e=n==null?null:n.extras;
  if(e==null||Build.VERSION.SDK_INT<28)return null;
  try{
   Parcelable[] raw=Build.VERSION.SDK_INT>=33
    ?e.getParcelableArray(Notification.EXTRA_MESSAGES,Parcelable.class):e.getParcelableArray(Notification.EXTRA_MESSAGES);
   if(raw==null||raw.length==0)return null;
   List<Notification.MessagingStyle.Message> msgs=Notification.MessagingStyle.Message.getMessagesFromBundleArray(raw);
   if(msgs.isEmpty())return null;
   // MessagingStyle is assembled in order, but some apps supply out-of-order timestamps.
   Notification.MessagingStyle.Message m=msgs.get(0);
   for(Notification.MessagingStyle.Message other:msgs)if(other.getTimestamp()>=m.getTimestamp())m=other;
   Person user=Build.VERSION.SDK_INT>=33?e.getParcelable(Notification.EXTRA_MESSAGING_PERSON,Person.class)
    :(Person)e.getParcelable(Notification.EXTRA_MESSAGING_PERSON);
   Person sender=m.getSenderPerson();CharSequence text=m.getText();
   int tag=java.util.Objects.hash(identity(sender),sender==null||sender.getName()==null?null:sender.getName().toString(),text==null?null:text.toString(),m.getDataMimeType());
   return new Latest(m.getTimestamp(),tag,user!=null&&self(sender,user));
  }catch(RuntimeException ignored){return null;}
 }
}
