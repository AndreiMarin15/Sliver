package me.arc.sliver;

import me.arc.sliver.cover.PreviewWakeChecks;
import me.arc.sliver.nowbar.WidgetMediaNotice;

import android.app.Notification;
import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Parcelable;
import android.os.PowerManager;
import android.os.UserManager;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** Counts stacked notifications; previews are only for a single notification. */
final class WidgetNoticeIndex {
 static final String ENABLED="widget_live_notifications",TEXT="widget_notice_text",PRIVATE_TEXT="widget_notice_private_text";
 private static final Pattern SENSITIVE=Pattern.compile("(?i)(one[ -]?time|otp|verification code|security code|banking|password|passcode|\\b\\d{4,8}\\b)");
 private static final Map<String,Map<String,Entry>> byApp=new HashMap<>();
 private static LabNotifications host;
 private static SharedPreferences settings;
 private static boolean allowText,allowPrivate,watchingScreen,screenOff;
 private static final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
 private static final PreviewWakeChecks wakeChecks=new PreviewWakeChecks(new PreviewWakeChecks.Scheduler(){
  public void post(Runnable check,long delay){main.postDelayed(check,delay);}
  public void remove(Runnable check){main.removeCallbacks(check);}
 },new PreviewWakeChecks.Refresh(){public void afterWake(boolean resync){recheckVisibility(resync);}});
 private static final BroadcastReceiver visibility=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent i){
   String action=i.getAction();
   if(SliverContext.isCarModeAction(action)){SmartGlance.request(c);return;}
   if(Intent.ACTION_SCREEN_OFF.equals(action)){
    screenOff=true;wakeChecks.cancel();rebuild(true);LabNotifications.previewVisibilityChanged();if(SmartGlance.enabled(c))SmartGlance.force(c);return;
   }
   boolean present=Intent.ACTION_USER_PRESENT.equals(action);
   if(!present&&!Intent.ACTION_SCREEN_ON.equals(action))return;
   screenOff=false;
   if(SmartGlance.enabled(c))SmartGlance.request(c);
   recheckVisibility(present);
   wakeChecks.start(present);
  }
 };
 private static void recheckVisibility(boolean resync){
  LabNotifications service=host;
  if(service==null||!watchingScreen)return;
  if(SmartGlance.enabled(service))SmartGlance.request(service);
  boolean reveal=privateAllowed(service);
  if(allowPrivate!=reveal||resync){
   rebuild(true);LabNotifications.previewVisibilityChanged();
  }
 }
 // Called only from the main thread by the cover host and the scrub activity.
 static void onCoverVisible(){recheckVisibility(false);}
 static void reconcile(){rebuild(true);}
 private static final class Entry {
  final String text,privateText;
  Entry(String text,String privateText){this.text=text;this.privateText=privateText;}
 }
 private static final SharedPreferences.OnSharedPreferenceChangeListener changes=new SharedPreferences.OnSharedPreferenceChangeListener(){
  public void onSharedPreferenceChanged(SharedPreferences p,String key){
   if(key==null||ENABLED.equals(key)||PRIVATE_TEXT.equals(key)||TEXT.equals(key)||SmartGlance.LIVE.equals(key)||SmartGlance.DND.equals(key)||GlanceStack.ENABLED.equals(key)||GlanceStack.CONTEXT.equals(key)){
    configureScreen();rebuild(key==null||!TEXT.equals(key));
   }
  }
 };
 private WidgetNoticeIndex(){}
 static void start(LabNotifications service){
  if(host==service)return;
  stop();host=service;settings=service.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  settings.registerOnSharedPreferenceChangeListener(changes);configureScreen();rebuild(false);
 }
 static void stop(){
  LabNotifications old=host;
  if(settings!=null)settings.unregisterOnSharedPreferenceChangeListener(changes);
  stopScreen();settings=null;host=null;allowText=false;allowPrivate=false;
  boolean changed=!byApp.isEmpty();byApp.clear();
  if(changed&&old!=null)WidgetLiveRefresh.requestImmediate(old);
 }
 private static boolean privateAllowed(Context c){
  if(screenOff||settings==null||!settings.getBoolean(ENABLED,false)||!settings.getBoolean(PRIVATE_TEXT,false))return false;
  try{
   PowerManager power=c.getSystemService(PowerManager.class);
   UserManager users=c.getSystemService(UserManager.class);
   return users!=null&&!users.isManagedProfile()&&power!=null&&power.isInteractive()&&LabNotifications.unlocked(c)&&LabNotifications.granted(c);
  }catch(RuntimeException denied){return false;}
 }
 private static void configureScreen(){
  if(host==null||settings==null)return;
  if((!settings.getBoolean(ENABLED,false))&&!SmartGlance.listen(settings)){stopScreen();return;}
  if(watchingScreen)return;
  try{
   IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_OFF);
   filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_USER_PRESENT);
   SliverContext.addCarModeActions(filter);
   if(Build.VERSION.SDK_INT>=33)// The filter contains only protected Android system broadcasts.
   host.registerReceiver(visibility,filter,Context.RECEIVER_EXPORTED);
   else host.registerReceiver(visibility,filter);
   watchingScreen=true;
  }catch(RuntimeException denied){}
 }
 private static void stopScreen(){
  wakeChecks.cancel();
  if(watchingScreen&&host!=null)try{host.unregisterReceiver(visibility);}catch(RuntimeException ignored){}
  watchingScreen=false;screenOff=false;
 }
 private static void rebuild(boolean immediate){
  LabNotifications service=host;if(service==null||settings==null)return;
  Map<String,String> before=renderState();byApp.clear();allowText=settings.getBoolean(TEXT,false);
  allowPrivate=watchingScreen&&privateAllowed(service);
  if(settings.getBoolean(ENABLED,false))try{
   StatusBarNotification[] all=service.getActiveNotifications();
   if(all!=null)for(StatusBarNotification n:all)apply(n,false);
  }catch(RuntimeException ignored){}
  if(immediate)WidgetLiveRefresh.requestImmediate(service);
  else if(!before.equals(renderState()))WidgetLiveRefresh.request(service);
 }
 static void updated(StatusBarNotification n,boolean removed){
  LabNotifications service=host;if(service==null||settings==null||!settings.getBoolean(ENABLED,false)||n==null)return;
  if(allowPrivate!=(watchingScreen&&privateAllowed(service))){rebuild(true);LabNotifications.previewVisibilityChanged();return;}
  String pkg=n.getPackageName(),before=display(pkg,allowPrivate);apply(n,removed);
  if(!Objects.equals(before,display(pkg,allowPrivate))){
   if(removed||before!=null&&display(pkg,allowPrivate)==null)WidgetLiveRefresh.requestImmediate(service);
   else WidgetLiveRefresh.request(service);
  }
 }
 private static void apply(StatusBarNotification n,boolean removed){
  if(n==null||!android.os.Process.myUserHandle().equals(n.getUser()))return;
  String pkg=n.getPackageName();if(pkg==null||host==null||pkg.equals(host.getPackageName()))return;
  Notification notice=n.getNotification();Map<String,Entry> rows=byApp.get(pkg);
  if(removed||notice==null||!LabNotifications.visible(n)||WidgetMediaNotice.isMedia(notice)||notice.visibility==Notification.VISIBILITY_SECRET||(notice.flags&Notification.FLAG_GROUP_SUMMARY)!=0){
   if(rows!=null){rows.remove(n.getKey());if(rows.isEmpty())byApp.remove(pkg);}return;
  }
  if(rows==null){rows=new HashMap<>();byApp.put(pkg,rows);}
  rows.put(n.getKey(),new Entry(allowText?publicText(notice):null,allowPrivate?privateText(notice):null));
 }
 private static String privateText(Notification notice){
  if(sensitiveCategory(notice)||notice.extras==null)return null;
  Bundle extras=notice.extras;
  try{
   Parcelable[] raw;
   if(Build.VERSION.SDK_INT>=33)raw=extras.getParcelableArray(Notification.EXTRA_MESSAGES,Parcelable.class);
   else raw=extras.getParcelableArray(Notification.EXTRA_MESSAGES);
   if(raw!=null){
    java.util.List<Notification.MessagingStyle.Message> messages=Notification.MessagingStyle.Message.getMessagesFromBundleArray(raw);
    Notification.MessagingStyle.Message incoming=null;
    for(Notification.MessagingStyle.Message item:messages){
     if(item.getSenderPerson()==null||android.text.TextUtils.isEmpty(item.getText()))continue;
     if(incoming==null||item.getTimestamp()>=incoming.getTimestamp())incoming=item;
    }
    if(incoming!=null)return snippet(incoming.getSenderPerson().getName(),incoming.getText());
   }
   if(!Notification.CATEGORY_MESSAGE.equals(notice.category))return null;
   return snippet(extras.getCharSequence(Notification.EXTRA_TITLE),extras.getCharSequence(Notification.EXTRA_TEXT));
  }catch(RuntimeException unsafe){return null;}
 }
 private static boolean sensitiveCategory(Notification n){
  return Notification.CATEGORY_CALL.equals(n.category)||Notification.CATEGORY_EMAIL.equals(n.category)||Notification.CATEGORY_ALARM.equals(n.category);
 }
 private static String snippet(CharSequence title,CharSequence text){
  if(reject(title)||reject(text))return null;
  String a=bounded(title,30),b=bounded(text,59);
  String joined=a.isEmpty()?b:b.isEmpty()||a.equals(b)?a:a+" · "+b;
  return joined.isEmpty()?null:joined;
 }
 private static String publicText(Notification notice){
  if(sensitiveCategory(notice))return null;
  Notification safe=notice.visibility==Notification.VISIBILITY_PUBLIC?notice:notice.publicVersion;
  if(safe==null||safe.visibility==Notification.VISIBILITY_SECRET)return null;
  try{
   CharSequence title=safe.extras==null?null:safe.extras.getCharSequence(Notification.EXTRA_TITLE);
   CharSequence text=safe.extras==null?null:safe.extras.getCharSequence(Notification.EXTRA_TEXT);
   return snippet(title,text);
  }catch(RuntimeException ignored){return null;}
 }
 private static boolean reject(CharSequence v){return v!=null&&(v.length()>240||SENSITIVE.matcher(v).find());}
 private static String bounded(CharSequence v,int max){
  return v==null?"":v.subSequence(0,Math.min(v.length(),max)).toString().replace('\n',' ').replace('\r',' ').trim();
 }
 static String preview(Context c,String pkg){
  if(c==null||host==null||settings==null||!settings.getBoolean(ENABLED,false))return null;
  return display(pkg,allowPrivate&&privateAllowed(c));
 }
 static boolean has(Context c,String pkg){return preview(c,pkg)!=null;}
 // Grid uses counts, never preview text; the cover must validate visibility first.
 static int count(String pkg){
  Map<String,Entry> rows=byApp.get(pkg);
  return rows==null?0:rows.size();
 }
 private static String display(String pkg,boolean revealPrivate){
  Map<String,Entry> rows=byApp.get(pkg);if(rows==null||rows.isEmpty())return null;
  int count=rows.size();
  if(count>1)return count+" notifications";
  Entry single=rows.values().iterator().next();
  if(revealPrivate&&single.privateText!=null)return single.privateText;
  if(allowText&&single.text!=null)return single.text;
  return "1 notification";
 }
 private static Map<String,String> renderState(){
  Map<String,String> state=new HashMap<>();for(String pkg:byApp.keySet())state.put(pkg,display(pkg,allowPrivate));return state;
 }
}
