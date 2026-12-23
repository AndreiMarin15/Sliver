package me.arc.sliver;

import me.arc.sliver.notifications.DirectNoticePolicy;
import me.arc.sliver.notifications.HandledNotices;
import me.arc.sliver.notifications.NoticeMessageState;
import me.arc.sliver.notifications.NowNoticeTarget;
import me.arc.sliver.nowbar.WidgetLiveMedia;
import me.arc.sliver.nowbar.WidgetMediaNotice;

import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Shares a brief in-memory snapshot between active, unlocked notification surfaces. */
public final class LabNotifications extends NotificationListenerService {
 private static final StatusBarNotification[] EMPTY=new StatusBarNotification[0];
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final java.util.Set<Runnable> observers=new java.util.HashSet<>();
 private static LabNotifications live;
 private static final HandledNotices handled=new HandledNotices();
 static boolean visible(StatusBarNotification n){
  if(n==null||n.getNotification()==null)return false;
  String channel=n.getNotification().getChannelId();
  if(DirectNoticePolicy.ownOverlayAlert(n.getPackageName(),channel,n.getTag())||
   DirectNoticePolicy.ownServiceAlert(n.getPackageName(),channel,n.getId()))return false;
  if(NoticeMessageState.alreadyReplied(n.getNotification()))return false;
  return !handled.hidden(n.getKey(),NoticeMessageState.revision(n));
 }
 public static void reconcile(){
  if(live==null)return;
  clearBatch();WidgetNoticeIndex.reconcile();changed();
 }
 public static void acknowledge(StatusBarNotification n){
  if(n==null)return;
  handled.remember(n.getKey(),NoticeMessageState.revision(n));
  changed();WidgetNoticeIndex.updated(n,true);
 }

 private static StatusBarNotification[] batch;
 private static final Runnable expire=new Runnable(){public void run(){batch=null;}};
 private static final Runnable refresh=new Runnable(){public void run(){
  for(Runnable task:new java.util.ArrayList<>(observers))task.run();
 }};
 static void observe(Runnable observer){observers.add(observer);}
 static void forget(Runnable observer){
  observers.remove(observer);
  if(observers.isEmpty()){clearBatch();MAIN.removeCallbacks(refresh);}
 }
 private static void clearBatch(){if(batch!=null){batch=null;MAIN.removeCallbacks(expire);}}
 static void previewVisibilityChanged(){changed();}
 private static void changed(){
  clearBatch();
  // A cluster of notification changes produces one refresh. New events don't
  // move the existing deadline, so continuous updates cannot starve the UI.
  if(!observers.isEmpty()&&!MAIN.hasCallbacks(refresh))MAIN.postDelayed(refresh,75);
 }
 @Override public void onNotificationPosted(StatusBarNotification n){changed();SmartGlance.onNotificationChange(this);WidgetNoticeIndex.updated(n,false);WidgetLiveMedia.notificationChanged(n);}
 @Override public void onNotificationRemoved(StatusBarNotification n){changed();SmartGlance.onNotificationChange(this);WidgetNoticeIndex.updated(n,true);WidgetLiveMedia.notificationChanged(n);}
 @Override public void onInterruptionFilterChanged(int filter){SmartGlance.request(this);}
 @Override public void onListenerConnected(){CoverUnlockReset.watch(this);live=this;WidgetNoticeIndex.start(this);WidgetLiveMedia.start(this);changed();SmartGlance.request(this);}
 @Override public void onListenerDisconnected(){if(live==this){live=null;WidgetNoticeIndex.stop();WidgetLiveMedia.stop();changed();SmartGlance.request(this);}}
 @Override public boolean onUnbind(Intent intent){if(live==this){live=null;WidgetNoticeIndex.stop();WidgetLiveMedia.stop();changed();SmartGlance.request(this);}return super.onUnbind(intent);}
 @Override public void onDestroy(){if(live==this){live=null;WidgetNoticeIndex.stop();WidgetLiveMedia.stop();changed();SmartGlance.request(this);}super.onDestroy();}
 public static boolean granted(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  return n!=null&&n.isNotificationListenerAccessGranted(new ComponentName(c,LabNotifications.class));
 }
 public static boolean unlocked(Context c){
  KeyguardManager k=c.getSystemService(KeyguardManager.class);
  return k!=null&&!k.isDeviceLocked()&&!k.isKeyguardLocked();
 }
 public static StatusBarNotification fresh(Context c,StatusBarNotification displayed){
  LabNotifications current=live;
  if(displayed==null||!unlocked(c)||!granted(c)||current==null)return null;
  try{
   StatusBarNotification[] match=current.getActiveNotifications(new String[]{displayed.getKey()});
   if(match!=null)for(StatusBarNotification n:match){
    if(visible(n)&&displayed.getKey().equals(n.getKey())&&displayed.getPostTime()==n.getPostTime())return n;
   }
  }catch(RuntimeException ignored){}
  return null;
 }
 public static boolean dismiss(Context c,StatusBarNotification n){
  LabNotifications listener=live;
  if(listener==null||n==null||!unlocked(c)||!granted(c))return false;
  try{
   StatusBarNotification[] matches=listener.getActiveNotifications(new String[]{n.getKey()});
   if(matches==null)return false;
   for(StatusBarNotification latest:matches){
    if(latest==null||!n.getKey().equals(latest.getKey()))continue;
    if(!latest.isClearable()||!NoticeMessageState.revision(n).stillSame(NoticeMessageState.revision(latest))){
     reconcile();return false;
    }
    if(visible(latest))listener.cancelNotification(latest.getKey());
    acknowledge(latest);
    WidgetLiveRefresh.afterDismiss(c);
    return true;
   }
   // Android already removed it. Clear its stale Sliver representation too.
   acknowledge(n);
   WidgetLiveRefresh.afterDismiss(c);
   return true;
  }catch(RuntimeException ignored){reconcile();return false;}
 }
 /** Clear only the displayed card's exact, current notification. No app action is sent. */
 public static boolean dismissNowNotice(Context c,NowNoticeTarget shown,android.media.session.MediaSession.Token token){
  LabNotifications listener=live;
  if(listener==null||shown==null||!unlocked(c)||!granted(c))return false;
  try{
   StatusBarNotification[] matches=listener.getActiveNotifications(new String[]{shown.key});
   if(matches==null||listener!=live||!unlocked(c)||!granted(c))return false;
   for(StatusBarNotification candidate:matches){
    NowNoticeTarget current=NowNoticeTarget.from(candidate);
    if(!shown.same(current)||!candidate.isClearable()||!visible(candidate))continue;
    if(token!=null&&(!WidgetMediaNotice.isMedia(candidate.getNotification())||
       !token.equals(WidgetMediaNotice.token(candidate.getNotification()))))continue;
    listener.cancelNotification(candidate.getKey());
    acknowledge(candidate);WidgetLiveRefresh.afterDismiss(c);
    return true;
   }
  }catch(RuntimeException unavailable){reconcile();}
  return false;
 }
 /** Clear only a still-current notification set selected by the user in Sliver. */
 static int dismissBatch(Context c,java.util.List<StatusBarNotification> seen){
  LabNotifications listener=live;
  if(listener==null||seen.isEmpty()||!unlocked(c)||!granted(c))return 0;
  try{
   StatusBarNotification[] active=listener.getActiveNotifications();
   if(active==null||live!=listener||!unlocked(c)||!granted(c))return 0;
   java.util.HashMap<String,StatusBarNotification> selected=new java.util.HashMap<>();
   for(StatusBarNotification n:seen)selected.put(n.getKey(),n);
   java.util.HashSet<String> protectedGroups=new java.util.HashSet<>();
   for(StatusBarNotification n:active){
    if(n==null||n.getNotification()==null||n.getGroupKey()==null||
      (n.getNotification().flags&android.app.Notification.FLAG_GROUP_SUMMARY)!=0)continue;
    StatusBarNotification before=selected.get(n.getKey());
    if(!n.isClearable()||before==null||!visible(n)||
      !NoticeMessageState.revision(before).stillSame(NoticeMessageState.revision(n)))protectedGroups.add(n.getGroupKey());
   }
   java.util.ArrayList<StatusBarNotification> dismissed=new java.util.ArrayList<>();
   java.util.ArrayList<String> keys=new java.util.ArrayList<>();
   for(StatusBarNotification n:active){
    if(!visible(n))continue;
    StatusBarNotification before=selected.get(n.getKey());
    boolean summary=(n.getNotification().flags&android.app.Notification.FLAG_GROUP_SUMMARY)!=0;
    if(before==null||!DirectNoticePolicy.bulkEligible(n.isClearable(),summary,protectedGroups.contains(n.getGroupKey()))||
      !NoticeMessageState.revision(before).stillSame(NoticeMessageState.revision(n)))continue;
    keys.add(n.getKey());dismissed.add(n);
   }
   if(keys.isEmpty())return 0;
   listener.cancelNotifications(keys.toArray(new String[0]));
   for(StatusBarNotification n:dismissed){
    handled.remember(n.getKey(),NoticeMessageState.revision(n));
    WidgetNoticeIndex.updated(n,true);
   }
   changed();WidgetLiveRefresh.afterDismiss(c);return dismissed.size();
  }catch(RuntimeException denied){reconcile();return 0;}
 }
 static SliverLiveActivity.Item liveActivity(Context c){return SliverLiveActivity.pick(c,snapshot(c));}
 static boolean openLiveActivity(Context c,String key){
  LabNotifications current=live;
  if(key==null||!key.matches("[0-9a-f]{64}")||!unlocked(c)||!granted(c)||current==null)return false;
  try{
   StatusBarNotification[] active=current.getActiveNotifications();
   if(active==null)return false;
   for(SliverLiveActivity.Item item:SliverLiveActivity.ranked(c,active)){
    if(!key.equals(item.key))continue;
    if(item.openIntent==null||!unlocked(c)||!SliverLiveActivity.allowed(c,item.packageName))return false;
    android.app.ActivityOptions options=android.app.ActivityOptions.makeBasic();
    android.view.Display display=c.getDisplay();
    if(display!=null&&display.isValid())options.setLaunchDisplayId(display.getDisplayId());
    if(android.os.Build.VERSION.SDK_INT>=34)
     options.setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
    item.openIntent.send(c,0,null,null,null,null,options.toBundle());
    return true;
   }
  }catch(android.app.PendingIntent.CanceledException|RuntimeException ignored){}
  return false;
 }
 static boolean diagnosticsConnected(){return live!=null;}
 /** Null is an unreadable state, not an empty Android inbox. */
 static StatusBarNotification[] readVisible(Context c){
  LabNotifications listener=live;
  if(!unlocked(c)||!granted(c)||listener==null)return null;
  try{
   StatusBarNotification[] all=listener.getActiveNotifications();
   if(all==null)return null;
   java.util.ArrayList<StatusBarNotification> entries=new java.util.ArrayList<>();
   for(StatusBarNotification n:all)if(visible(n))entries.add(n);
   return entries.toArray(EMPTY);
  }catch(RuntimeException ignored){return null;}
 }
 public static StatusBarNotification[] snapshot(Context c){
  if(!unlocked(c)||!granted(c)||live==null){clearBatch();return EMPTY;}
  if(batch!=null)return batch.clone();
  StatusBarNotification[] result=readVisible(c);
  if(result==null)return EMPTY;
  if(observers.isEmpty())return result;
  batch=result;MAIN.postDelayed(expire,180);return result.clone();
 }
}
