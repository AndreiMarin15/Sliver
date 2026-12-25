package me.arc.sliver;

import me.arc.sliver.cover.CoverSuspendGap;
import me.arc.sliver.cover.DirectCoverCoverage;
import me.arc.sliver.cover.DirectCoverEnergy;
import me.arc.sliver.cover.DirectCoverHomePolicy;
import me.arc.sliver.cover.DirectCoverReturn;
import me.arc.sliver.cover.DirectCoverUnlock;
import me.arc.sliver.cover.DirectCoverWake;
import me.arc.sliver.nowbar.WidgetLiveMedia;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;

public final class DirectCoverService extends Service implements DisplayManager.DisplayListener {
 private static final String CHANNEL="direct_cover",STOP="stop_direct_cover";
 static final String RESTART="me.arc.sliver.RESTART_DIRECT_COVER";
 private static DirectCoverService instance;
 private static String status="Stopped",lastAttach="No cover window tried yet",lastReturn="No app return tried yet";
 private final Handler main=new Handler(Looper.getMainLooper());
 private WindowManager wm;
 private DirectCoverOverlay overlay,parked;
 private boolean parkedWallpaperDirty;
 private WindowManager parkedManager;
 private WindowManager.LayoutParams currentParams,parkedParams;
 private long launchWall,attachedAt,overlayAttachWall;
 private boolean coverMediaReady;
 private boolean watching,appOpsWatching,homeWatching,catalogWatching,opening,appHandoff,overviewHandoff;
 private final DirectCoverWake wake=new DirectCoverWake();
 private final DirectCoverUnlock coverUnlock=new DirectCoverUnlock();
 private int attachAttempts;
 private long ineligibleSince=-1,ineligibleElapsed=-1;
 private boolean wokeFromSleep;
 private long launchedAt;
 private DirectCoverReturn returnWatch,externalWatch;
 private boolean pausedForSamsung;
 private Runnable revealLaunch;
 private final Runnable checkExternal=new Runnable(){
  @Override public void run(){
   if(instance!=DirectCoverService.this||externalWatch==null||overlay==null||appHandoff)return;
   if(DirectCoverDisplay.current(DirectCoverService.this)==null||!DirectCoverReturn.granted(DirectCoverService.this)){
    stopExternalWatch();return;
   }
   long resumed=opening?-1:externalWatch.externalForeground(DirectCoverService.this);
   if(resumed>=0){
    stopExternalWatch();
    launchWall=resumed+1;launchedAt=SystemClock.uptimeMillis();
    appHandoff=true;
    status="Waiting for cover Home";lastReturn="Yielded to a system-launched app or panel";
    park();watchReturn();return;
   }
   main.postDelayed(this,DirectCoverHomePolicy.VISIBLE_FOREGROUND_CHECK_MS);
  }
 };
 private final Runnable retry=()->refresh(false);
 private final Runnable settleScreenOff=()->refresh(true);
 private final Runnable verifyAttach=()->{
  if(instance!=this||overlay==null)return;
  if(wake.pending()||windowReady())refresh(false);
  else{
   detach();status="Couldn’t attach cover window";lastAttach="Cover window did not attach before retries ended";
  }
 };
 private final Runnable restoreFromHomeSignal=()->{
  if(instance==this&&appHandoff&&DirectCoverDisplay.current(this)!=null)
   restoreHome("Returned via system Home signal");
 };
 private final Runnable checkReturn=new Runnable(){
  public void run(){
   if(instance!=DirectCoverService.this||!appHandoff||returnWatch==null)return;
   if(DirectCoverDisplay.current(DirectCoverService.this)==null||
      !DirectCoverReturn.granted(DirectCoverService.this)){returnWatch=null;return;}
   if(returnWatch.sawHome(DirectCoverService.this)){
    restoreHome("Returned via cover Home activity");
   }else main.postDelayed(this,DirectCoverEnergy.fallbackHomeDelay(SystemClock.uptimeMillis()-launchedAt));
  }
 };
 private final BroadcastReceiver screens=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent i){
   if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){
    // Hide private UI immediately, then let One UI settle before trying the cover again.
    cancelReveal();coverUnlock.clear();
    if(pausedForSamsung)clearHandoff();
    wokeFromSleep=false;wake.screenOff(SystemClock.elapsedRealtime());
    finishWake();detach();status="Waiting for unlocked cover";
    main.removeCallbacks(settleScreenOff);
    main.postDelayed(settleScreenOff,250);
   }else{
    main.removeCallbacks(settleScreenOff);
    wokeFromSleep|=wake.takeSleepGap(SystemClock.elapsedRealtime());
    main.removeCallbacks(retry);
    wake.restart();attachAttempts=0;
    if((wokeFromSleep||Intent.ACTION_USER_PRESENT.equals(i.getAction()))&&overlay==null)
     coverUnlock.present(SystemClock.uptimeMillis());
    refresh(false);
   }
  }
 };
 // Observe only permission-protected system Home/Overview; never send or simulate either.
 private final BroadcastReceiver homeSignals=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent i){
   if(!Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(i.getAction()))return;
   boolean eligible=DirectCoverDisplay.current(c)!=null;
   String reason=i.getStringExtra("reason");
   if(DirectCoverHomePolicy.acceptOverviewSignal(eligible,overlay!=null,appHandoff,reason)){
    // Recents must win over an already-queued Home restore, even immediately
    // after attach and even when the optional Usage Access is disabled.
    clearHandoff();
    appHandoff=overviewHandoff=true;launchWall=System.currentTimeMillis();launchedAt=SystemClock.uptimeMillis();
    status="Waiting for cover Home";
    lastReturn="Yielded to system Recents";park();watchReturn();return;
   }
   if(!DirectCoverHomePolicy.acceptHomeSignal(eligible,appHandoff,reason))return;
   // Duplicate Home broadcasts cannot keep pushing the first restore later.
   if(!main.hasCallbacks(restoreFromHomeSignal))
    main.postDelayed(restoreFromHomeSignal,DirectCoverHomePolicy.homeDelay(overviewHandoff));
  }
 };
 private final BroadcastReceiver catalogChanges=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent i){DirectCoverCatalog.invalidate(c);}
 };
 private final AppOpsManager.OnOpChangedListener permission=(op,pkg)->main.post(()->refresh(true));
 public static boolean active(){return instance!=null;}
 public static boolean mediaCoverVisible(){
  DirectCoverService s=instance;
  return s!=null&&s.windowReady()&&DirectCoverDisplay.current(s)!=null;
 }
 static void wallpaperChanged(){
  DirectCoverService s=instance;if(s==null)return;
  if(s.overlay!=null)s.overlay.reloadWallpaper();
  if(s.parked!=null)s.parkedWallpaperDirty=true;
 }
 public static void mediaChanged(){
  DirectCoverService s=instance;if(s!=null&&s.overlay!=null)s.main.post(()->{if(s.overlay!=null)s.overlay.updateMedia();});
 }
 static String summary(){return status;}
 static String status(){
  DirectCoverService s=instance;
  String capture=s!=null&&s.overlay!=null&&s.currentParams!=null
   ?((s.currentParams.flags&WindowManager.LayoutParams.FLAG_SECURE)!=0?" · Private panel capture blocked":" · Sliver screenshot protection off"):"";
  return status+" · Last window: "+lastAttach+" · Last handoff: "+lastReturn+(s!=null&&s.overlay!=null?s.overlay.coverageStatus():"")+capture;
 }
 static void startFailure(RuntimeException e){status="Couldn’t start Direct Cover";lastAttach=failure(e);}
 private static String failure(RuntimeException e){
  String place="";
  for(StackTraceElement t:e.getStackTrace())if(t.getClassName().startsWith("me.arc.sliver.")){
   String name=t.getClassName();place=" at "+name.substring(name.lastIndexOf('.')+1)+":"+t.getLineNumber();break;
  }
  return e.getClass().getSimpleName()+place;
 }
 // The 5.39 native activity is kept private for source compatibility; this version never launches it.
 static void home(DirectCoverHome screen,boolean visible){}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&STOP.equals(i.getAction()))DirectCoverStartup.clear(this);
  if(i!=null&&STOP.equals(i.getAction())||!DirectCoverStartup.enabled(this)||!DirectCoverDisplay.supported()||!Settings.canDrawOverlays(this)){
   stopSelf();return START_NOT_STICKY;
  }
  try{
   NotificationManager nm=getSystemService(NotificationManager.class);
   if(nm==null){stopSelf();return START_NOT_STICKY;}
   nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Direct Cover",NotificationManager.IMPORTANCE_LOW));
   Intent stop=new Intent(this,DirectCoverService.class).setAction(STOP);
   Notification notice=new Notification.Builder(this,CHANNEL).setContentTitle("Sliver Direct Cover is on")
    .setContentText("Stop to restore Samsung’s cover home.").setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true)
    .addAction(new Notification.Action.Builder(null,"Stop",PendingIntent.getService(this,0,stop,PendingIntent.FLAG_IMMUTABLE)).build()).build();
   startForeground(672,notice);instance=this;DirectCoverStartup.started(this);WidgetLiveMedia.coverHostChanged();DirectCoverCatalog.warm(this);
   if(!watching){
    IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
    if(Build.VERSION.SDK_INT>=33)registerReceiver(screens,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screens,f);
    watching=true;
    IntentFilter packages=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
    packages.addAction(Intent.ACTION_PACKAGE_REMOVED);packages.addAction(Intent.ACTION_PACKAGE_CHANGED);
    packages.addAction(Intent.ACTION_PACKAGE_REPLACED);packages.addDataScheme("package");
    try{
     if(Build.VERSION.SDK_INT>=33)registerReceiver(catalogChanges,packages,Context.RECEIVER_NOT_EXPORTED);
     else registerReceiver(catalogChanges,packages);
     catalogWatching=true;
    }catch(RuntimeException ignored){}

    IntentFilter homeFilter=new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
    try {
     if(Build.VERSION.SDK_INT>=33)registerReceiver(homeSignals,homeFilter,"android.permission.BROADCAST_CLOSE_SYSTEM_DIALOGS",main,Context.RECEIVER_EXPORTED);
     else registerReceiver(homeSignals,homeFilter,"android.permission.BROADCAST_CLOSE_SYSTEM_DIALOGS",main);
     homeWatching=true;
    }catch(RuntimeException ignored){}

    DisplayManager dm=getSystemService(DisplayManager.class);if(dm!=null)dm.registerDisplayListener(this,main);
    AppOpsManager ops=getSystemService(AppOpsManager.class);
    if(ops!=null){
     try{ops.startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,getPackageName(),permission);appOpsWatching=true;}catch(RuntimeException ignored){}
     try{ops.startWatchingMode(AppOpsManager.OPSTR_GET_USAGE_STATS,getPackageName(),permission);appOpsWatching=true;}catch(RuntimeException ignored){}
    }
   }
   if(i!=null&&RESTART.equals(i.getAction()))restartSession();
   refresh(true);
  }catch(RuntimeException e){startFailure(e);if(instance==this)instance=null;detach();stopSelf();}
  return instance==this?START_STICKY:START_NOT_STICKY;
 }
 // Recreate the launcher session in one service command. Keeping the foreground
 // registration avoids a Stop/Start race and keeps opt-in and Android grants untouched.
 private void restartSession(){
  main.removeCallbacksAndMessages(null);
  finishWake();clearHandoff();detach();discardParked();
  opening=false;launchedAt=launchWall=attachedAt=0;
  ineligibleSince=-1;attachAttempts=0;coverUnlock.clear();
  wokeFromSleep=false;wake.clearScreenOff();
  status="Restarting cover launcher";lastAttach="No cover window tried yet";lastReturn="Launcher restarted";
 }
 @Override public void onDisplayAdded(int id){if(DirectCoverEnergy.displaySignal(id))refresh(true);}
 @Override public void onDisplayChanged(int id){if(DirectCoverEnergy.displaySignal(id))refresh(true);}
 @Override public void onDisplayRemoved(int id){if(DirectCoverEnergy.displaySignal(id))refresh(true);}
 private boolean launchSettling(){return launchedAt>0&&SystemClock.uptimeMillis()-launchedAt<1600;}
 private boolean windowReady(){
  return overlay!=null&&DirectCoverWake.windowReady(overlay.isAttachedToWindow(),overlay.getWidth(),overlay.getHeight());
 }
 private void watchExternal(){
  if(externalWatch!=null||overlay==null||appHandoff||!DirectCoverReturn.granted(this))return;
  long now=System.currentTimeMillis();
  externalWatch=new DirectCoverReturn(this,Math.min(now,Math.max(now-1200,overlayAttachWall)),false);
  main.postDelayed(checkExternal,90);
 }
 private void stopExternalWatch(){externalWatch=null;main.removeCallbacks(checkExternal);}
 private void cancelReveal(){
  if(revealLaunch!=null){main.removeCallbacks(revealLaunch);revealLaunch=null;}
  opening=false;
 }
 private void revealAfterLaunch(String pkg){
  // Send the launch immediately. Keep our current frame briefly above the stock
  // home while Android starts the destination; never delay the actual launch.
  stopExternalWatch();
  opening=true;
  revealLaunch=()->{
   revealLaunch=null;opening=false;
   if(overlay!=null&&DirectCoverDisplay.current(this)!=null)beginHandoff(pkg);
   else refresh(true);
  };
  main.postDelayed(revealLaunch,DirectCoverHomePolicy.LAUNCH_REVEAL_MS);
 }
 private void showSamsungCover(){
  if(overlay==null||opening||DirectCoverDisplay.current(this)==null)return;
  clearHandoff();
  pausedForSamsung=appHandoff=true;
  launchedAt=SystemClock.uptimeMillis();
  status="Showing Samsung cover";lastReturn="Paused for Samsung cover until Home or next wake";
  park();
 }
 private void refresh(boolean signal){
  if(instance!=this)return;
  if(!DirectCoverStartup.enabled(this)||!Settings.canDrawOverlays(this)){
   DirectCoverStartup.clear(this);finishWake();detach();stopSelf();return;
  }
  if(signal&&!wake.pending()){wake.begin();attachAttempts=0;}
  long now=SystemClock.uptimeMillis(),elapsed=SystemClock.elapsedRealtime();
  Display outer=DirectCoverDisplay.current(this);
  if(outer==null){
   boolean locked=!LabNotifications.unlocked(this);
   boolean lockedCover=locked&&DirectCoverDisplay.coverAwake(this);
   if(locked)coverUnlock.locked();
   if(lockedCover)wake.observeLockedCover(now);
   detach();
   if(ineligibleSince<0){ineligibleSince=now;ineligibleElapsed=elapsed;}
   // A short display-state mismatch alone isn't a reason to cover an app in progress.
   if(wake.confirmedGap(elapsed-ineligibleElapsed)&&!launchSettling()){clearHandoff();discardParked();}
   status=lockedCover?"Cover awake; waiting for Samsung unlock":"Cover display not ready";
   retryWake(lockedCover,now);
   return;
  }
  // The late unlock tail can outlive the original display-settle budget.
  if(ineligibleSince>=0&&!wake.pending()){wake.begin();attachAttempts=0;}
  wake.clearedKeyguard();
  // Fold/cover display callbacks can precede ACTION_SCREEN_ON. Either path can
  // observe a real sleep, even when CPU uptime barely advanced while suspended.
  boolean slept=wokeFromSleep||CoverSuspendGap.confirmed(ineligibleSince,ineligibleElapsed,now,elapsed);
  if(wake.hasSleepGap(elapsed))slept=wake.takeSleepGap(elapsed)||slept;
  boolean displayGap=ineligibleSince>=0&&wake.confirmedGap(elapsed-ineligibleElapsed);
  wokeFromSleep=false;ineligibleSince=-1;
  if(wake.shouldRestoreAfterGap(slept,displayGap,appHandoff,launchSettling())){
   clearHandoff();discardParked();
   lastReturn="Recovered cover Home after sleep";
  }
  if(slept&&overlay==null)coverUnlock.present(now);
  if(overlay!=null){
   if(windowReady()){
    status="Cover launcher attached";
    if(attachAttempts>0)lastAttach=attachAttempts>2?"Window attached with startup safeguards":"Window attached";
    if(!coverMediaReady){coverMediaReady=true;WidgetLiveMedia.coverWindowShown();}
    watchExternal();finishWake();return;
   }
   if(now-attachedAt<480){retryWake();return;}
   lastAttach="Cover window did not attach or lay out";
   detach();
  }
  if(appHandoff&&!pausedForSamsung&&returnWatch==null&&DirectCoverReturn.granted(this))watchReturn();
  if(!DirectCoverHomePolicy.show(true,false,appHandoff,opening)){finishWake();return;}
  if(wake.coverReady())main.removeCallbacks(retry);
  long courtesy=coverUnlock.ready(now,System.currentTimeMillis());
  if(courtesy>0){
   status="Waiting for Samsung unlock handoff";
   main.removeCallbacks(retry);main.postDelayed(retry,courtesy);
   return;
  }
  long since=coverUnlock.takeProbe();
  if(since>=0&&DirectCoverReturn.granted(this)){
   long resumed=new DirectCoverReturn(this,since,false).externalForeground(this);
   if(resumed>=0){
    launchWall=resumed+1;launchedAt=now;appHandoff=true;
    status="Waiting for cover Home";lastReturn="Yielded to Samsung after unlock";
    watchReturn();finishWake();return;
   }
  }
  int attempt=attachAttempts++;
  overlayAttachWall=System.currentTimeMillis();
  if(restoreParked()||showOverlay(outer,attempt%2==0,attempt>=2)){
   attachedAt=SystemClock.uptimeMillis();status="Attaching cover launcher";
   main.removeCallbacks(verifyAttach);main.postDelayed(verifyAttach,500);
   retryWake();return;
  }
  status="Couldn’t attach cover window";
  retryWake();
 }
 private void retryWake(){retryWake(false,0);}
 private void retryWake(boolean lockedCover,long now){
  if(main.hasCallbacks(retry))return;
  long delay=wake.nextDelay();
  if(delay<0&&lockedCover)delay=wake.lateUnlockDelay(now);
  if(delay>=0)main.postDelayed(retry,delay);
  else if(lockedCover)status="Samsung unlock not detected; wake checks ended";
 }
 private void finishWake(){main.removeCallbacks(retry);wake.finish();}
 private boolean showOverlay(Display d,boolean edgeToEdge,boolean safeStart){
  DirectCoverOverlay view=null;
  String phase="Preparing display";
  try{
   Context cover=createDisplayContext(d);
   if(Build.VERSION.SDK_INT>=30)cover=cover.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null);
   wm=cover.getSystemService(WindowManager.class);
   if(wm==null){lastAttach="Cover WindowManager unavailable";return false;}
   int display=d.getDisplayId();
   phase="Creating scrub";
   view=new DirectCoverOverlay(cover,new DirectCoverOverlay.Actions(){
    @Override public void settings(){
     Intent i=new Intent(DirectCoverService.this,WidgetSettings.class)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
     openFromOverlay(i,display,null);
    }
    @Override public void samsungCover(){showSamsungCover();}
    @Override public void focusLost(){
     if(externalWatch!=null&&!opening){main.removeCallbacks(checkExternal);main.post(checkExternal);}
    }
    @Override public void openEvent(Intent i){openFromOverlay(i,display,null,"Can’t open this here. Unfold to try again.");}
    @Override public void open(Intent i,String pkg){openFromOverlay(i,display,pkg);}
    @Override public boolean privacy(boolean secure){return protectPopup(secure);}
    @Override public void openNotice(android.service.notification.StatusBarNotification n){openNoticeFromOverlay(n,display);}

   },safeStart);
   WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    edgeToEdge?WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN:0,PixelFormat.OPAQUE);
   lp.gravity=Gravity.TOP|Gravity.LEFT;
   lp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
   if(edgeToEdge)fitEntireCover(lp);
   lp.setTitle("Sliver Cover Home");
   phase="Adding cover window";
   wm.addView(view,lp);overlay=view;currentParams=lp;
   checkInitialCoverage(view,lp);return true;
  }catch(RuntimeException err){
   lastAttach=phase+": "+failure(err);
   if(view!=null)view.dispose();
   wm=null;return false;
  }
 }
 private static void fitEntireCover(WindowManager.LayoutParams p){
  p.flags|=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
  if(Build.VERSION.SDK_INT>=30){
   p.setFitInsetsTypes(0);p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
  }else p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
 }
 // The non-edge attach is a recovery path; One UI can accept it but clip the
 // bottom slice. Try full coverage once on that same window, not another layer.
 private void checkInitialCoverage(DirectCoverOverlay view,WindowManager.LayoutParams attached){
  if((attached.flags&WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)!=0)return;
  view.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
   @Override public void onLayoutChange(View changed,int l,int t,int r,int b,int ol,int ot,int or,int ob){
    if(r<=l||b<=t)return;
    view.removeOnLayoutChangeListener(this);
    view.post(()->repairCoverage(view,attached));
   }
  });
 }
 private void repairCoverage(DirectCoverOverlay view,WindowManager.LayoutParams attached){
  if(view!=overlay||attached!=currentParams||wm==null||opening||appHandoff||!view.isAttachedToWindow())return;
  Display display=DirectCoverDisplay.current(this);
  if(display==null||view.getDisplay()==null||display.getDisplayId()!=view.getDisplay().getDisplayId())return;
  WindowInsets insets=view.getRootWindowInsets();
  if(Build.VERSION.SDK_INT>=30&&insets!=null&&insets.isVisible(WindowInsets.Type.ime()))return;
  android.graphics.Point real=new android.graphics.Point();display.getRealSize(real);
  int tolerance=Math.round(view.getResources().getDisplayMetrics().density*22);
  if(!DirectCoverCoverage.clipped(real.x,real.y,view.getWidth(),view.getHeight(),tolerance))return;
  WindowManager.LayoutParams full=new WindowManager.LayoutParams();
  full.copyFrom(attached);fitEntireCover(full);
  try{wm.updateViewLayout(view,full);currentParams=full;lastAttach="Extended clipped cover window";}
  catch(RuntimeException restricted){lastAttach="Cover window limited by One UI";}
 }
 private boolean protectPopup(boolean secure){
  if(overlay==null||wm==null||currentParams==null)return !secure;
  int before=currentParams.flags;
  int desired=secure?before|WindowManager.LayoutParams.FLAG_SECURE:before&~WindowManager.LayoutParams.FLAG_SECURE;
  if(before==desired)return true;
  try{currentParams.flags=desired;wm.updateViewLayout(overlay,currentParams);return true;}
  catch(RuntimeException unavailable){currentParams.flags=before;return false;}
 }
 private void openNoticeFromOverlay(android.service.notification.StatusBarNotification shown,int display){
  if(overlay==null||opening||!LabNotifications.unlocked(this)||DirectCoverDisplay.current(this)==null)return;
  android.service.notification.StatusBarNotification latest=LabNotifications.fresh(this,shown);
  if(latest==null){overlay.blocked("Notification changed. Reopen it to continue.");return;}
  String pkg=latest.getPackageName();
  PendingIntent action=latest.getNotification().contentIntent;
  PendingIntent original=shown.getNotification().contentIntent;
  if(!java.util.Objects.equals(original,action))return;
  if(action!=null&&action.isActivity()&&pkg.equals(action.getCreatorPackage())){
   try{
    ActivityOptions options=ActivityOptions.makeBasic();options.setLaunchDisplayId(display);
    if(Build.VERSION.SDK_INT>=34)options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
    launchWall=System.currentTimeMillis();action.send(this,0,null,null,null,null,options.toBundle());
    revealAfterLaunch(pkg);
    return;
   }catch(PendingIntent.CanceledException|RuntimeException denied){/* Use the same app only, on the cover. */}
  }
  Intent fallback=getPackageManager().getLaunchIntentForPackage(pkg);
  if(fallback!=null&&fallback.getComponent()!=null&&pkg.equals(fallback.getComponent().getPackageName())){
   fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);openFromOverlay(fallback,display,pkg);
  }
 }
 private void beginHandoff(String pkg){
  if(pkg!=null)Recents.record(getSharedPreferences("sliver",MODE_PRIVATE),pkg);
  appHandoff=true;overviewHandoff=false;launchedAt=SystemClock.uptimeMillis();status="Waiting for cover Home";
  if(pkg==null){detach();discardParked();}else park();
  lastReturn=DirectCoverReturn.granted(this)?"Watching for a cover Home event":"Usage Access is off; waiting for system Home";
  watchReturn();
 }
 private void openFromOverlay(Intent i,int display,String pkg){openFromOverlay(i,display,pkg,null);}
 private void openFromOverlay(Intent i,int display,String pkg,String failureText){
  if(overlay==null||opening)return;
  opening=true;
  launchWall=System.currentTimeMillis();
  if(DirectCoverDisplay.launch(this,i,display)){
   revealAfterLaunch(pkg);
  }else if(overlay!=null){
   opening=false;
   boolean picker=i.getComponent()!=null&&CoverGridWidgetSettings.class.getName().equals(i.getComponent().getClassName());
   overlay.blocked(failureText!=null?failureText:picker?"Unfold, then go to Sliver → Direct Cover → Manage widgets.":
    pkg==null?"Settings can’t open here.":"This app can’t open on the cover.");
  }

 }
 private void watchReturn(){
  if(!DirectCoverReturn.granted(this)||returnWatch!=null)return;
  returnWatch=new DirectCoverReturn(this,launchWall,overviewHandoff);
  main.postDelayed(checkReturn,DirectCoverEnergy.FIRST_RETURN_CHECK_MS);
 }
 private void restoreHome(String via){
  lastReturn=via;opening=false;clearHandoff();refresh(true);
 }
 private void park(){
  stopExternalWatch();
  if(overlay==null)return;
  coverMediaReady=false;WidgetLiveMedia.coverWindowHidden();
  overlay.closePrivatePanels();
  discardParked();
  DirectCoverOverlay old=overlay;overlay=null;
  try{
   wm.removeViewImmediate(old);
   parked=old;parkedManager=wm;parkedParams=currentParams;
  }catch(RuntimeException e){old.dispose();}
  wm=null;currentParams=null;
 }
 private boolean restoreParked(){
  if(parked==null||parkedManager==null||parkedParams==null)return false;
  try{
   parked.resetForReturn();
   // This is Favorites after reset, not the secure panel that was on the old window.
   WindowManager.LayoutParams homeParams=new WindowManager.LayoutParams();
   homeParams.copyFrom(parkedParams);
   homeParams.flags&=~WindowManager.LayoutParams.FLAG_SECURE;
   parkedManager.addView(parked,homeParams);
   overlay=parked;wm=parkedManager;currentParams=homeParams;
   checkInitialCoverage(overlay,currentParams);
   if(parkedWallpaperDirty){parkedWallpaperDirty=false;overlay.reloadWallpaper();}
   parked=null;parkedManager=null;parkedParams=null;return true;
  }catch(RuntimeException err){discardParked();return false;}
 }
 private void discardParked(){
  if(parked!=null)parked.dispose();
  parkedWallpaperDirty=false;parked=null;parkedManager=null;parkedParams=null;
 }
 private void clearHandoff(){
  cancelReveal();pausedForSamsung=appHandoff=overviewHandoff=false;returnWatch=null;main.removeCallbacks(checkReturn);main.removeCallbacks(restoreFromHomeSignal);
 }
 private void detach(){
  stopExternalWatch();main.removeCallbacks(verifyAttach);
  if(coverMediaReady){coverMediaReady=false;WidgetLiveMedia.coverWindowHidden();}
  DirectCoverOverlay root=overlay;overlay=null;
  if(root!=null){root.dispose();if(wm!=null)try{wm.removeViewImmediate(root);}catch(RuntimeException ignored){}}
  wm=null;currentParams=null;
 }
 @Override public void onDestroy(){
  if(instance==this){instance=null;if(!status.startsWith("Couldn’t"))status="Stopped";WidgetLiveMedia.coverHostChanged();}
  clearHandoff();detach();discardParked();main.removeCallbacksAndMessages(null);
  if(homeWatching)unregisterReceiver(homeSignals);
  if(catalogWatching)unregisterReceiver(catalogChanges);
  if(watching){unregisterReceiver(screens);DisplayManager dm=getSystemService(DisplayManager.class);if(dm!=null)dm.unregisterDisplayListener(this);}
  AppOpsManager ops=getSystemService(AppOpsManager.class);if(appOpsWatching&&ops!=null)ops.stopWatchingMode(permission);
  stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
 }
}
