package me.arc.sliver;

import me.arc.sliver.cover.CoverReturnTrace;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.favorites.CoverFavoriteActions;
import me.arc.sliver.favorites.FavoriteRecovery;
import me.arc.sliver.widget.WidgetStatus;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Display;

/** Private relay that never displays Sliver or accepts arbitrary Intents. */
public final class WidgetLaunch extends Activity {
 static final String EXTRA_RESET_WIDGET_ID="me.arc.sliver.RESET_WIDGET_ID";
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  try {
   if(getIntent().hasExtra(CoverExtras.ACTION)){openCoverTool();return;}
   String smart=getIntent().getStringExtra(SmartGlance.TAP);
   if(smart!=null){
    int id=getIntent().getIntExtra(EXTRA_RESET_WIDGET_ID,-1);
    AppWidgetManager mgr=AppWidgetManager.getInstance(this);
    AppWidgetProviderInfo info=mgr==null?null:mgr.getAppWidgetInfo(id);
    if(info!=null&&new ComponentName(this,FlexWidget.class).equals(info.provider)&&SmartGlance.prefs(this).getBoolean(SmartGlance.LIVE,false)){
     if(!LabNotifications.openLiveActivity(this,smart))notice("This live update is no longer available here.");
     SmartGlance.force(this);
    }
    return;
   }
   String notice=getIntent().getStringExtra("notification_package");
   if(notice!=null){
    int id=getIntent().getIntExtra(EXTRA_RESET_WIDGET_ID,-1);
    AppWidgetManager manager=AppWidgetManager.getInstance(this);
    AppWidgetProviderInfo info=manager==null?null:manager.getAppWidgetInfo(id);
    if(info!=null&&new ComponentName(this,FlexWidget.class).equals(info.provider)&&LabNotifications.unlocked(this))
     launch(new Intent(this,WidgetNoticeSheet.class).setData(android.net.Uri.parse("sliver://cover-tool/notice/"+notice))
      .putExtra("notification_package",notice).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_NO_ANIMATION));
    return;
   }
   if(getIntent().getBooleanExtra("calendar",false)){launchAndReset(WidgetStatus.calendarIntent(),null);return;}
   if(getIntent().getBooleanExtra("settings",false)){
    final int id=coverSourceId();
    final boolean continuous=id>0&&TapPages.mode(getSharedPreferences("sliver",MODE_PRIVATE))==0;
    boolean started=launch(new Intent(this,WidgetSettings.class).putExtra(WidgetSettings.FROM_COVER,id>0)
     .putExtra(WidgetSettings.RETURN_ARMED,continuous)
     .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_TASK_ON_HOME));
    if(started){
     CoverReturnTrace.note(this,id>0?"Settings open: cover widget found":"Settings open: no cover widget found");
     // Reset after Settings has started, so the old list never animates in front of it.
     if(continuous)try{CoverWidget.resetAfterAppLaunch(this,id);}catch(RuntimeException ignored){}
    }
    return;
   }
   String raw=getIntent().getStringExtra("component");
   if(raw==null)return;
   ComponentName app=ComponentName.unflattenFromString(raw);
   if(app==null||getPackageName().equals(app.getPackageName()))return;
   if(coverSourceId()>0){
    android.content.SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
    if(!CoverAllowlist.allows(prefs.getBoolean(CoverAllowlist.ENABLED,false),
      prefs.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet()),app.getPackageName())){
     notice("This app is not in Cover-only apps.");return;
    }
   }
   Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app);
   ActivityInfo info=getPackageManager().getActivityInfo(app,0);
   if(!info.exported||!info.enabled)return;
   boolean launchable=false;
   Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app.getPackageName());
   for(android.content.pm.ResolveInfo result:getPackageManager().queryIntentActivities(query,0)){
    if(result.activityInfo!=null&&app.getClassName().equals(result.activityInfo.name)){launchable=true;break;}
   }
   if(!launchable)return;
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
   launchAndReset(i,app.getPackageName());
  }catch(PackageManager.NameNotFoundException ignored){notice("This app isn’t installed anymore.");}
  catch(RuntimeException ex){notice("This app can’t open here.");}
  finally{finish();}
 }
 private void openCoverTool(){
  int id=coverSourceId(),tool=getIntent().getIntExtra(CoverExtras.ACTION,0);
  android.content.SharedPreferences p=getSharedPreferences("sliver",MODE_PRIVATE);
  if(id<=0||!LabNotifications.unlocked(this)||tool==CoverExtras.OFF||tool!=CoverExtras.tool(p.getInt(CoverExtras.TOOL,0)))return;
  java.util.List<String> recent=Recents.read(p);
  java.util.ArrayList<String> favorites=new java.util.ArrayList<>();
  for(String key:CoverFavoriteActions.read(p.getString("pins",""))){
   String pkg=FavoriteRecovery.packageName(key);if(!pkg.isEmpty())favorites.add(pkg);
  }
  java.util.Set<String> allow=p.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet());
  java.util.Set<String> hidden=p.getStringSet("hidden_cover_packages",java.util.Collections.<String>emptySet());
  boolean only=p.getBoolean(CoverAllowlist.ENABLED,false);
  java.util.Collection<String> candidates=tool==CoverExtras.SWITCH?recent:favorites;
  java.util.HashMap<String,Intent> available=new java.util.HashMap<>();
  for(String pkg:candidates){
   if(pkg.equals(getPackageName())||!CoverAllowlist.visible(only,allow,hidden,pkg,favorites.contains(pkg)))continue;
   Intent app=getPackageManager().getLaunchIntentForPackage(pkg);
   if(app!=null&&app.getComponent()!=null&&pkg.equals(app.getComponent().getPackageName()))available.put(pkg,app);
  }
  String target;
  if(tool==CoverExtras.SWITCH)target=CoverExtras.previous(recent,available.keySet());
  else{
   java.util.List<String> pool=CoverExtras.shufflePool(favorites,available.keySet(),recent.isEmpty()?null:recent.get(0));
   target=pool.isEmpty()?null:pool.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool.size()));
  }
  Intent app=available.get(target);
  if(app==null){notice("No available app for this shortcut.");return;}
  app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
  launchAndReset(app,target);
 }
 private void launchAndReset(Intent i,String launchedPackage){
  final int id=coverSourceId();
  if(launch(i,new Runnable(){public void run(){
   CoverReturnTrace.note(WidgetLaunch.this,id>0?"App open: cover widget found":"App open: no cover widget found");
   // The outgoing app uses a new root after launch, not an animated scroll.
  }}))onCoverLaunch(launchedPackage);
 }
 private int coverSourceId(){
  int id=getIntent().getIntExtra(EXTRA_RESET_WIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
  // Recover the source of previously bound widget clicks if their fill-in
  // action did not preserve an extra. Never accept an unverified widget ID.
  if(id<=0){
   android.net.Uri uri=getIntent().getData();
   if(uri!=null&&"sliver".equals(uri.getScheme())&&
      ("collection".equals(uri.getHost())||"widget".equals(uri.getHost())||"widget-settings".equals(uri.getHost()))&&
      !uri.getPathSegments().isEmpty()){
    try{id=Integer.parseInt(uri.getPathSegments().get(0));}catch(NumberFormatException ignored){}
   }
  }
  AppWidgetManager manager=AppWidgetManager.getInstance(this);
  AppWidgetProviderInfo info=manager==null||id<=0?null:manager.getAppWidgetInfo(id);
  return info!=null&&new ComponentName(this,FlexWidget.class).equals(info.provider)?id:AppWidgetManager.INVALID_APPWIDGET_ID;
 }
 private void onCoverLaunch(String launchedPackage){
  int id=coverSourceId();
  if(id<=0)return;
  try{
   AppWidgetManager mgr=AppWidgetManager.getInstance(this);
   AppWidgetProviderInfo info=mgr==null?null:mgr.getAppWidgetInfo(id);
   if(info==null||!new ComponentName(this,FlexWidget.class).equals(info.provider))return;
   if(launchedPackage!=null)Recents.record(getSharedPreferences("sliver",MODE_PRIVATE),launchedPackage);
   CoverWidget.resetAfterAppLaunch(this,id);
  }catch(RuntimeException ignored){
   // A widget refresh should never interfere with opening the target app.
  }
 }
 private void notice(String message){
  Intent i=new Intent(this,SliverNotice.class).putExtra(SliverNotice.MESSAGE,message).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  try{
   Display d=getWindowManager().getDefaultDisplay();
   if(d==null||d.getDisplayId()==Display.DEFAULT_DISPLAY){startActivity(i);return;}
   ActivityManager manager=getSystemService(ActivityManager.class);
   if(manager!=null&&manager.isActivityStartAllowedOnDisplay(this,d.getDisplayId(),i)){
    ActivityOptions options=ActivityOptions.makeBasic();options.setLaunchDisplayId(d.getDisplayId());startActivity(i,options.toBundle());
   }
  }catch(RuntimeException ignored){}
 }
 private boolean launch(Intent i){return launch(i,null);}
 private boolean launch(Intent i,Runnable beforeStart){
   Display d=getWindowManager().getDefaultDisplay();
   if(d==null||d.getDisplayId()==Display.DEFAULT_DISPLAY){
    if(beforeStart!=null)beforeStart.run();
    startActivity(i);return true;
   }
   ActivityManager manager=getSystemService(ActivityManager.class);
   if(manager==null||!manager.isActivityStartAllowedOnDisplay(this,d.getDisplayId(),i)){
    notice("This app can’t open on the cover screen.");return false;
   }
   ActivityOptions options=ActivityOptions.makeBasic();options.setLaunchDisplayId(d.getDisplayId());
   if(beforeStart!=null)beforeStart.run();
   startActivity(i,options.toBundle());return true;
 }
}
