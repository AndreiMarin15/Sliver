package me.arc.sliver.notifications;
public final class DirectNoticePolicyTest {
 static void check(boolean b,String rule){if(!b)throw new AssertionError(rule);}
 public static void main(String[] args){
  String prefix="com.android.server.wm.AlertWindowNotification - ";
  String own=prefix+"me.arc.sliver";
  check(DirectNoticePolicy.ownOverlayAlert("android",own,null),"hide exact own channel");
  check(DirectNoticePolicy.ownOverlayAlert("android",null,own),"hide exact own tag");
  check(!DirectNoticePolicy.ownOverlayAlert("another.app",own,own),"do not match an app impersonating the system");
  check(!DirectNoticePolicy.ownOverlayAlert("android",prefix+"another.app",null),"keep other overlay warnings");
  check(!DirectNoticePolicy.ownOverlayAlert("android","battery",null),"keep other Android alerts");
  check(!DirectNoticePolicy.ownOverlayAlert("android",own+".different",null),"exact suffix required");
  check(DirectNoticePolicy.untypedAction("  MARK AS READ ")==DirectNoticePolicy.Action.READ,"common action missing semantic tag");
  check(DirectNoticePolicy.untypedAction("Mark unread")==DirectNoticePolicy.Action.UNREAD,"read and unread are distinct");
  check(DirectNoticePolicy.untypedAction("Snooze")==DirectNoticePolicy.Action.SNOOZE,"recognize actual app snooze");
  check(DirectNoticePolicy.untypedAction("Delete")==null&&DirectNoticePolicy.untypedAction("Open / Archive")==null,"don't guess arbitrary actions");
  check(DirectNoticePolicy.returnsHomeOnDown(true,false,false),"down at shade end");
  check(!DirectNoticePolicy.returnsHomeOnDown(true,false,true),"content below still browsable");
  check(!DirectNoticePolicy.returnsHomeOnDown(true,true,false),"draft stays open");
  check(!DirectNoticePolicy.returnsHomeOnDown(false,false,false),"app sheet preserves list position");
  check(DirectNoticePolicy.closeAfterRemoval(true,0,0),"close after final successful swipe");
  check(!DirectNoticePolicy.closeAfterRemoval(false,0,0),"fresh empty open is distinct");
  check(!DirectNoticePolicy.closeAfterRemoval(true,1,0),"don't mistake malformed rows for empty inbox");
  check(DirectNoticePolicy.exitDirection(true,false,true,-50)==-1,"upward exit from the shade body at its end");
  check(DirectNoticePolicy.exitDirection(true,false,true,50)==1,"keep downward end gesture");
  check(DirectNoticePolicy.exitDirection(true,false,false,-50)==0,"normal upward scroll when older cards remain");
  check(DirectNoticePolicy.exitDirection(true,true,false,-50)==-1,"header still dismisses a long shade");
  check(DirectNoticePolicy.exitDirection(false,true,false,-50)==0&&DirectNoticePolicy.exitDirection(false,true,false,50)==1,
   "app-specific sheet still closes downward");
  check(DirectNoticePolicy.shouldCloseEmpty(true,0,true,true)&&!DirectNoticePolicy.shouldCloseEmpty(false,0,true,true),
   "cleared inbox exits; lost listener does not");
  check(!DirectNoticePolicy.shouldCloseEmpty(true,1,true,true),"do not dismiss visible notice");
  check(!DirectNoticePolicy.shouldCloseEmpty(true,0,true,false),"explicitly opened empty full shade remains visible");
  check(DirectNoticePolicy.shouldCloseEmpty(true,0,false,false),"empty app sheet closes back to list");
  check(DirectNoticePolicy.bulkEligible(true,false,false)&&!DirectNoticePolicy.bulkEligible(false,false,false),"only clearable rows");
  check(!DirectNoticePolicy.bulkEligible(true,true,true)&&DirectNoticePolicy.bulkEligible(true,true,false),"keep summary with protected children");
  check(DirectNoticePolicy.ownServiceAlert("me.arc.sliver","direct_cover",672)&&!DirectNoticePolicy.ownServiceAlert("android","direct_cover",672),
   "omit only Sliver’s own service status");
  System.out.println("29 checks passed for notification controls, shade exit, and exact overlay-alert filtering.");
 }
}
