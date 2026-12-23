package me.arc.sliver.notifications;

import android.app.Notification;
import android.service.notification.StatusBarNotification;

/** An in-memory pointer to the exact notification revision represented by a Now Bar card. */
public final class NowNoticeTarget {
 public final String key,pkg;
 final long posted;
 final HandledNotices.Revision revision;
 private NowNoticeTarget(String key,String pkg,long posted,HandledNotices.Revision revision){
  this.key=key;this.pkg=pkg;this.posted=posted;this.revision=revision;
 }
 static boolean eligible(boolean sameUser,boolean groupSummary,boolean secret){
  return sameUser&&!groupSummary&&!secret;
 }
 static boolean matches(String key,String pkg,long posted,String currentKey,String currentPkg,long currentPost){
  return key!=null&&pkg!=null&&key.equals(currentKey)&&pkg.equals(currentPkg)&&posted==currentPost;
 }
 public static NowNoticeTarget from(StatusBarNotification n){
  Notification notice=n==null?null:n.getNotification();
  if(notice==null||!eligible(android.os.Process.myUserHandle().equals(n.getUser()),
   (notice.flags&Notification.FLAG_GROUP_SUMMARY)!=0,notice.visibility==Notification.VISIBILITY_SECRET))return null;
  return new NowNoticeTarget(n.getKey(),n.getPackageName(),n.getPostTime(),NoticeMessageState.revision(n));
 }
 public boolean same(NowNoticeTarget other){
  return other!=null&&matches(key,pkg,posted,other.key,other.pkg,other.posted)&&revision.stillSame(other.revision);
 }
}
