package me.arc.sliver.cover;

import java.util.Locale;

/** Window decisions are independent of app list state. Unknown return events never cover an app. */
public final class DirectCoverHomePolicy {
 public static boolean show(boolean eligible,boolean overlay,boolean appHandoff,boolean opening){
  return eligible&&!overlay&&!appHandoff&&!opening;
 }
 public static boolean acceptHomeSignal(boolean eligible,boolean handoff,String reason){
  return eligible&&handoff&&("homekey".equals(reason)||"home".equals(reason));
 }
 public static boolean acceptOverviewSignal(boolean eligible,boolean showing,boolean handoff,String reason){
  return eligible&&(showing||handoff)&&("recentapps".equals(reason)||"recent_apps".equals(reason));
 }
 // The first cover Home resume can belong to Samsung's transition into Overview.
 static long usageStart(long startWall,boolean overview){return startWall+(overview?350:0);}
 public static long homeDelay(boolean overview){return overview?300:120;}
 static boolean isOverviewActivity(String name){
  if(name==null)return false;
  String n=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
  return n.contains("recent")||n.contains("overview")||n.contains("quickstep");
 }
 static boolean isCoverHome(String pkg,String name){
  if(pkg==null||name==null||isOverviewActivity(name))return false;
  if(!pkg.equals("com.android.systemui")&&!pkg.equals("com.samsung.android.app.aodservice")&&
     !pkg.equals("com.sec.android.app.launcher")&&!pkg.equals("com.samsung.android.app.coverlauncher"))return false;
  String n=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
  if(n.contains("keyguard")||n.contains("bouncer")||n.contains("settings")||n.contains("notification")||
     n.contains("permission")||n.contains("camera")||n.contains("wallet")||n.contains("shade")||n.contains("aod"))return false;
  boolean cover=n.contains("subscreen")||n.contains("coverlauncher")||n.contains("flexwindow")||n.contains("coverscreen");
  return cover&&(n.contains("home")||n.contains("main")||n.equals("subscreenactivity")||n.equals("coverlauncheractivity"));
 }
 public static final long LAUNCH_REVEAL_MS=150;
 public static final long VISIBLE_FOREGROUND_CHECK_MS=500;
 static boolean yieldToExternal(boolean fresh,boolean home,String pkg,String cls){
  if(!fresh||home||pkg==null||cls==null)return false;
  if(isOverviewActivity(cls))return true;
  if(pkg.equals("android"))return false; // One UI controls system dialogs; skip generic resolver churn.
  if(pkg.equals("com.android.systemui")||pkg.equals("com.samsung.android.app.aodservice")||
    pkg.equals("com.sec.android.app.launcher")||pkg.equals("com.samsung.android.app.coverlauncher")){
   String n=cls.toLowerCase(Locale.ROOT);
   return (n.contains("subscreen")||n.contains("coverlauncher")||n.contains("flexwindow")||n.contains("coverscreen"))&&
    (n.contains("notification")||n.contains("camera")||n.contains("shade"));
  }
  return true; // Includes apps launched by a Samsung notification and the system camera shortcut.
 }
 private DirectCoverHomePolicy(){}
}
