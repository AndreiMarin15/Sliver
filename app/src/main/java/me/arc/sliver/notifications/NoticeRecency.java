package me.arc.sliver.notifications;

public final class NoticeRecency {
 private NoticeRecency(){}
 static long eventTime(long message,long event,long posted){
  long time=message>0?message:event;
  if(time<=0)return posted;
  return posted>0?Math.min(time,posted):time;
 }
 public static int newestFirst(long a,long aPosted,long b,long bPosted){
  int content=Long.compare(b,a);
  return content!=0?content:Long.compare(bPosted,aPosted);
 }
}
