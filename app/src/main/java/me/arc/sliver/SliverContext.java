package me.arc.sliver;

import android.app.Notification;
import android.app.UiModeManager;
import android.content.Context;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;

/** Permission-free context labels. No sensor, location or foreground-app inference. */
final class SliverContext {
 private SliverContext(){}
 private static final String GAMING_STARTED="glance_gaming_started",GAMING_BOOT="glance_gaming_boot";
 private static final long GAMING_DURATION=60L*60L*1000L;

 static boolean startGaming(Context context){
  int boot=bootCount(context);
  if(boot<0)return false;
  preferences(context).edit().putLong(GAMING_STARTED,SystemClock.elapsedRealtime()).putInt(GAMING_BOOT,boot).apply();
  return true;
 }
 static void stopGaming(Context context){preferences(context).edit().remove(GAMING_STARTED).remove(GAMING_BOOT).apply();}
 static boolean gaming(Context context){return gamingMinutesRemaining(context)>0;}
 static int gamingMinutesRemaining(Context context){
  SharedPreferences p=preferences(context);
  return remaining(p.getLong(GAMING_STARTED,-1),p.getInt(GAMING_BOOT,-1),SystemClock.elapsedRealtime(),bootCount(context));
 }
 static int remaining(long started,int storedBoot,long now,int boot){
  if(boot<0||boot!=storedBoot||started<0||started>now)return 0;
  long left=GAMING_DURATION-(now-started);
  return left>0?(int)((left+59999L)/60000L):0;
 }
 private static SharedPreferences preferences(Context context){return context.getSharedPreferences("sliver",Context.MODE_PRIVATE);}
 private static int bootCount(Context context){
  try{return Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
  catch(RuntimeException unavailable){return -1;}
 }

 /** Root supplies only a current, consented navigation signal. */
 static String label(Context context,boolean navigation){
  if(navigation)return "Navigation";
  return carMode(context)?"Car mode":null;
 }

 static boolean carMode(Context context){
  if(context==null)return false;
  try{
   UiModeManager service=context.getSystemService(UiModeManager.class);
   return service!=null&&service.getCurrentModeType()==Configuration.UI_MODE_TYPE_CAR;
  }catch(RuntimeException unavailable){return false;}
 }

 /** For a listener already running: re-read UI mode on receipt, don't trust sender data. */
 static void addCarModeActions(IntentFilter filter){
  filter.addAction(UiModeManager.ACTION_ENTER_CAR_MODE);
  filter.addAction(UiModeManager.ACTION_EXIT_CAR_MODE);
 }

 static boolean isCarModeAction(String action){
  return UiModeManager.ACTION_ENTER_CAR_MODE.equals(action)||UiModeManager.ACTION_EXIT_CAR_MODE.equals(action);
 }

 /** Apply only to notifications already visible to Sliver via the user's Notification Access grant. */
 static boolean ongoingNavigation(Notification n){
  return n!=null&&n.visibility!=Notification.VISIBILITY_SECRET&&Notification.CATEGORY_NAVIGATION.equals(n.category)
   &&(n.flags&Notification.FLAG_ONGOING_EVENT)!=0&&(n.flags&Notification.FLAG_GROUP_SUMMARY)==0;
 }

 /** Classifies a known, user-selected app; does not indicate whether the app is running. */
 static boolean declaredGame(Context context,String pkg){
  if(context==null||pkg==null||pkg.isEmpty())return false;
  try{return context.getPackageManager().getApplicationInfo(pkg,0).category==ApplicationInfo.CATEGORY_GAME;}
  catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException unavailable){return false;}
 }
}
