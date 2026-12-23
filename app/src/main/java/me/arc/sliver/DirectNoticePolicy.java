package me.arc.sliver;

import java.text.Normalizer;
import java.util.Locale;

/** User-triggered notification UI decisions, separate from PendingIntent validation. */
final class DirectNoticePolicy {
 static final String SLIVER="me.arc.sliver";
 private static final String OVERLAY_CHANNEL="com.android.server.wm.AlertWindowNotification - "+SLIVER;
 enum Action {
  READ("Mark as read",true),UNREAD("Mark unread",false),ARCHIVE("Archive",true),
  MUTE("Mute",false),UNMUTE("Unmute",false),SNOOZE("Snooze",false);
  final String label;final boolean clears;
  Action(String label,boolean clears){this.label=label;this.clears=clears;}
 }
 static boolean ownOverlayAlert(String source,String channel,String tag){
  return ("android".equals(source)||"com.android.systemui".equals(source))&&
   (OVERLAY_CHANNEL.equals(channel)||OVERLAY_CHANNEL.equals(tag));
 }
 static Action untypedAction(CharSequence label){
  if(label==null||label.length()>80)return null;
  String s=Normalizer.normalize(label.toString(),Normalizer.Form.NFKC).trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
  switch(s){
   case "mark as read":case "mark read":return Action.READ;
   case "mark as unread":case "mark unread":return Action.UNREAD;
   case "archive":return Action.ARCHIVE;
   case "mute":case "mute conversation":case "silence":return Action.MUTE;
   case "unmute":case "unmute conversation":return Action.UNMUTE;
   case "snooze":return Action.SNOOZE;
   default:return null;
  }
 }
 static boolean ownServiceAlert(String source,String channel,int id){
  return SLIVER.equals(source)&&"direct_cover".equals(channel)&&id==672;
 }
 static int exitDirection(boolean full,boolean header,boolean atEnd,float delta){
  if(full&&atEnd)return delta<0?-1:delta>0?1:0;
  if(!header)return 0;
  if(full&&delta<0)return -1;
  return !full&&delta>0?1:0;
 }
 static boolean shouldCloseEmpty(boolean confirmed,int matching,boolean full,boolean hadAlerts){
  return confirmed&&matching==0&&(!full||hadAlerts);
 }
 static boolean bulkEligible(boolean clearable,boolean summary,boolean protectedChild){
  return clearable&&(!summary||!protectedChild);
 }
 static boolean returnsHomeOnDown(boolean full,boolean composing,boolean canScrollBelow){
  return full&&!composing&&!canScrollBelow;
 }
 static boolean closeAfterRemoval(boolean localAction,int visibleCount,int renderedCount){
  return localAction&&visibleCount==0&&renderedCount==0;
 }
 private DirectNoticePolicy(){}
}
