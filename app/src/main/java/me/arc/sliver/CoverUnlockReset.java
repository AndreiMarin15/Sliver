package me.arc.sliver;

import me.arc.sliver.cover.CoverUnlockPolicy;

import android.app.KeyguardManager;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Point;
import android.view.Display;
import android.os.PowerManager;
import android.os.SystemClock;

/** Bound only while a cover widget exists. No service startup, polling or Accessibility. */
final class CoverUnlockReset {
 private static final CoverUnlockPolicy policy=new CoverUnlockPolicy();
 private static boolean registered,hadHostCallback,coverOn;
 private static long lastVisible=Long.MIN_VALUE;
 private static Context coverApp;
 private static DisplayManager displays;
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static final Runnable visibleReset=new Runnable(){public void run(){
  Context app=coverApp;
  if(registered&&app!=null&&active(app))CoverWidget.resetCoverToFavorites(app);
 }};
 private static void coverVisible(long now){
  if(lastVisible!=Long.MIN_VALUE&&now-lastVisible<800L)return;
  lastVisible=now;
  main.removeCallbacks(visibleReset);main.postDelayed(visibleReset,160);
 }
 private static boolean isCoverOn(){
  Display display=displays==null?null:displays.getDisplay(1);
  if(display==null||!display.isValid()||display.getState()!=Display.STATE_ON)return false;
  Point size=new Point();display.getRealSize(size);
  return Math.min(size.x,size.y)>0&&Math.max(size.x,size.y)<=1.45f*Math.min(size.x,size.y);
 }
 private static final DisplayManager.DisplayListener displayEvents=new DisplayManager.DisplayListener(){
  private void check(int id){
   if(id!=1)return;
   boolean on=isCoverOn();
   if(on&&!coverOn)coverVisible(SystemClock.elapsedRealtime());
   coverOn=on;
  }
  public void onDisplayAdded(int id){check(id);}
  public void onDisplayChanged(int id){check(id);}
  public void onDisplayRemoved(int id){if(id==1)coverOn=false;}
 };
 private static final BroadcastReceiver events=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent i){
   if(!active(c))return;
   String action=i.getAction();
   long now=SystemClock.elapsedRealtime();
   if(Intent.ACTION_SCREEN_OFF.equals(action)){
    main.removeCallbacks(visibleReset);
    lastVisible=Long.MIN_VALUE;
    if(policy.screenOff(now))CoverWidget.resetCoverToFavorites(c);
   }else if(Intent.ACTION_USER_PRESENT.equals(action)){
    DynamicClockDetails.onWake(c);
    if(unlocked(c)){policy.userPresent(now);coverVisible(now);}
   }else if(Intent.ACTION_SCREEN_ON.equals(action)){
    DynamicClockDetails.onWake(c);
    // Some units have no secure keyguard and never emit USER_PRESENT.
    if(unlocked(c)){policy.wakeUnlocked(now);coverVisible(now);}
   }
  }
 };
 private CoverUnlockReset(){}
 static synchronized void watch(Context c){
  if(registered||!active(c))return;
  Context app=c.getApplicationContext();
  IntentFilter filter=new IntentFilter();
  filter.addAction(Intent.ACTION_SCREEN_OFF);
  filter.addAction(Intent.ACTION_SCREEN_ON);
  filter.addAction(Intent.ACTION_USER_PRESENT);
  try{
   // These are protected, system-only broadcasts. No new manifest receiver/permission.
   if(Build.VERSION.SDK_INT>=33)app.registerReceiver(events,filter,Context.RECEIVER_EXPORTED);
   else app.registerReceiver(events,filter);
   registered=true;coverApp=app;
   if("samsung".equalsIgnoreCase(Build.MANUFACTURER)){
    displays=app.getSystemService(DisplayManager.class);
    if(displays!=null){coverOn=isCoverOn();displays.registerDisplayListener(displayEvents,main);}
   }
  }catch(RuntimeException ignored){}
 }
 static synchronized void removeIfUnused(Context c){
  if(!registered||active(c))return;
  try{c.getApplicationContext().unregisterReceiver(events);}catch(RuntimeException ignored){}
  if(displays!=null)try{displays.unregisterDisplayListener(displayEvents);}catch(RuntimeException ignored){}
  main.removeCallbacks(visibleReset);displays=null;coverApp=null;coverOn=false;lastVisible=Long.MIN_VALUE;
  registered=false;hadHostCallback=false;policy.clear();
 }
 static boolean onHostUpdate(Context c){
  watch(c);
  if(hadHostCallback||!unlocked(c))return false;
  hadHostCallback=true;
  if(!policy.fallback(SystemClock.elapsedRealtime()))return false;
  return CoverWidget.resetCoverToFavorites(c);
 }
 private static boolean active(Context c){
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  return manager!=null&&manager.getAppWidgetIds(new ComponentName(c,FlexWidget.class)).length>0;
 }
 private static boolean unlocked(Context c){
  PowerManager power=c.getSystemService(PowerManager.class);
  KeyguardManager keyguard=c.getSystemService(KeyguardManager.class);
  return power!=null&&power.isInteractive()&&keyguard!=null&&!keyguard.isKeyguardLocked()&&!keyguard.isDeviceLocked();
 }
}
