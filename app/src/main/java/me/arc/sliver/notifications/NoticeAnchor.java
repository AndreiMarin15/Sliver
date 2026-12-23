package me.arc.sliver.notifications;

/** Keep app notifications by the row that opened them, inside the usable cover. */
public final class NoticeAnchor {
 public static int top(int rowTop,int cardHeight,int screenHeight,int safeTop,int safeBottom,int overlap){
  int minimum=Math.max(0,safeTop), maximum=Math.max(minimum,screenHeight-Math.max(0,safeBottom)-cardHeight);
  return Math.max(minimum,Math.min(maximum,rowTop-Math.max(0,overlap)));
 }
 public static boolean opensDirectly(boolean samePreview,int eligibleNotifications){
  return samePreview&&eligibleNotifications==1;
 }
 private NoticeAnchor(){}
}
