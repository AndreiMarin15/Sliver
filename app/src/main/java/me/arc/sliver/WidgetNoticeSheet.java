package me.arc.sliver;

import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.notifications.NoticeSheet;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.WindowManager;

/** Translucent, private host for exactly one widget row's popup, not an inbox. */
public final class WidgetNoticeSheet extends Activity {
 private NoticeSheet sheet;
 private String pkg;
 private final Runnable observer=new Runnable(){public void run(){
  if(isFinishing()||sheet==null)return;
  if(!accessAllowed()){finish();return;}
  sheet.refresh();
 }};
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  if(android.os.Build.VERSION.SDK_INT>=34){
   overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,0,0);
   overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE,0,0);
  }
  pkg=getIntent().getStringExtra("notification_package");
 }
 private boolean accessAllowed(){
  return pkg!=null&&!pkg.isEmpty()&&LabNotifications.unlocked(this)&&LabNotifications.granted(this)
   &&getSharedPreferences("sliver",MODE_PRIVATE).getBoolean(SliverLab.WIDGET_NOTICES,false);
 }
 @Override protected void onResume(){
  super.onResume();
  if(!accessAllowed()){finish();return;}
  LabNotifications.reconcile();
  SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  int accent=SliverTheme.readable(prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER));
  String label=pkg;
  try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}
  catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
  sheet=new NoticeSheet(this,accent,new Runnable(){public void run(){if(!isFinishing())finish();}});
  sheet.show(pkg,label);
  LabNotifications.observe(observer);
 }
 @Override protected void onPause(){
  LabNotifications.forget(observer);
  if(sheet!=null){NoticeSheet previous=sheet;sheet=null;previous.close();}
  super.onPause();
 }
}
