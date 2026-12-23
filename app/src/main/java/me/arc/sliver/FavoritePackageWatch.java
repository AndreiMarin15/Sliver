package me.arc.sliver;

import me.arc.sliver.favorites.FavoriteRecovery;
import me.arc.sliver.icons.IconPackRevision;
import me.arc.sliver.icons.InstalledIconPack;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.LauncherApps;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;

/** Package events only while a widget is configured. No polling or service. */
final class FavoritePackageWatch {
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static LauncherApps listener;
 private static Context app;
 private static final Runnable redraw=new Runnable(){public void run(){if(app!=null&&hasWidget(app))CoverWidget.refreshAll(app);}};
 private static boolean hasWidget(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  return m!=null&&(m.getAppWidgetIds(new ComponentName(c,FlexWidget.class)).length>0
   ||m.getAppWidgetIds(new ComponentName(c,CoverWidget.class)).length>0);
 }
 private static final LauncherApps.Callback changes=new LauncherApps.Callback(){
  private void changed(String p,UserHandle u){
   if(app==null||!Process.myUserHandle().equals(u))return;
   android.content.SharedPreferences prefs=app.getSharedPreferences("sliver",0);
   boolean selectedPack=IconPackRevision.watches(prefs.getString(InstalledIconPack.PREF,""),p);
   if(selectedPack)InstalledIconPack.invalidate();
   if((selectedPack||FavoriteRecovery.watches(prefs.getString("pins",""),p))
      &&!main.hasCallbacks(redraw))main.postDelayed(redraw,300);
  }
  public void onPackageAdded(String p,UserHandle u){changed(p,u);}
  public void onPackageRemoved(String p,UserHandle u){changed(p,u);}
  public void onPackageChanged(String p,UserHandle u){changed(p,u);}
  public void onPackagesAvailable(String[] list,UserHandle u,boolean replacing){for(String p:list)changed(p,u);}
  public void onPackagesUnavailable(String[] list,UserHandle u,boolean replacing){for(String p:list)changed(p,u);}
 };
 static void sync(Context c){
  if(Looper.myLooper()!=Looper.getMainLooper()){Context a=c.getApplicationContext();main.post(new Runnable(){public void run(){sync(a);}});return;}
  if(hasWidget(c)){
   if(listener!=null)return;
   LauncherApps manager=c.getSystemService(LauncherApps.class);
   if(manager!=null)try{
    manager.registerCallback(changes,main);listener=manager;app=c.getApplicationContext();
   }catch(RuntimeException unavailable){}
  }else{
   main.removeCallbacks(redraw);
   if(listener!=null)try{listener.unregisterCallback(changes);}catch(RuntimeException ignored){}
   listener=null;app=null;
  }
 }
}
