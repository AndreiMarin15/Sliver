package me.arc.sliver;

import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.nowbar.WidgetLiveMedia;
import me.arc.sliver.ui.SliverGlyph;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.session.MediaController;
import android.os.Build;
import android.view.Display;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Private media panel opened only by an explicit tap. */
public final class WidgetMedia extends Activity {
 private LinearLayout body;
 private boolean attempted;
 @Override protected void onCreate(Bundle state){super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
 @Override protected void onResume(){
  super.onResume();
  SharedPreferences p=getSharedPreferences("sliver",MODE_PRIVATE);
  MediaController player=WidgetLiveMedia.current(this);
  int surface=SliverTheme.surface(p.getInt(SliverTheme.SURFACE_KEY,0));
  int accent=SliverTheme.readable(p.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER));
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
  body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(15),dp(9),dp(15),dp(18));body.setBackgroundColor(SliverTheme.background(surface));
  scroll.addView(body,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);
  SliverGlyph back=new SliverGlyph(this,SliverGlyph.BACK,accent);
  back.circle(SliverTheme.card(surface),0x24ffffff);
  back.action("Back",new Runnable(){public void run(){finish();}});
  body.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
  label("Now Playing",26,0xfff2f5fc).setAccessibilityHeading(true);
  if(!LabNotifications.unlocked(this))label("Unlock your phone to see what’s playing.",14,0xffaebbd1);
  else if(!LabNotifications.granted(this))label("Enable Notification Access in Widget live features first.",14,0xffaebbd1);
  else if(!p.getBoolean(SliverLab.WIDGET_MEDIA,false))label("Turn on Now Playing in Widget live features first.",14,0xffaebbd1);
  else if(!WidgetLiveMedia.active(player))label("Nothing is playing right now.",14,0xffaebbd1);
  else{
   body.addView(new LauncherLive(this,accent,true),new LinearLayout.LayoutParams(-1,-2));
   label("If the player can’t open here, use the controls above or open it after unfolding.",13,0xffaebbd1);
  }
 }
 @Override public void onWindowFocusChanged(boolean focus){
  super.onWindowFocusChanged(focus);
  if(!focus||attempted||isFinishing())return;
  attempted=true;
  MediaController player=WidgetLiveMedia.current(this);
  if(player!=null&&openCurrent(player))finish();
 }
 private boolean openCurrent(MediaController controller){
  try{
   if(!LabNotifications.unlocked(this)||!LabNotifications.granted(this)||!WidgetLiveMedia.active(controller))return false;
   Display display=Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
   if(display==null||!display.isValid())return false;
   int id=display.getDisplayId();
   boolean secondary=id!=Display.DEFAULT_DISPLAY;
   if(secondary&&!getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS))return false;
   ActivityOptions options=ActivityOptions.makeBasic();options.setLaunchDisplayId(id);
   String owner=controller.getPackageName();
   Intent app=getPackageManager().getLaunchIntentForPackage(owner);
   ActivityManager manager=getSystemService(ActivityManager.class);
   // Direct activity launches give us a real display check instead of a PendingIntent
   // that can report success even when One UI drops its background activity start.
   if(app!=null&&(!secondary||(manager!=null&&manager.isActivityStartAllowedOnDisplay(this,id,app)))){
    try{startActivity(app,options.toBundle());return true;}catch(RuntimeException blocked){}
   }
   if(secondary)return false; // Do not send an unverifiable player launch to the inner screen.
   PendingIntent session=controller.getSessionActivity();
   if(session==null||!session.isActivity()||!owner.equals(session.getCreatorPackage()))return false;
   if(Build.VERSION.SDK_INT>=34)options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
   try{session.send(this,0,null,null,null,null,options.toBundle());return true;}
   catch(PendingIntent.CanceledException|RuntimeException blocked){return false;}
  }catch(RuntimeException unavailable){return false;}
 }
 @Override protected void onPause(){if(body!=null)body.removeAllViews();super.onPause();}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView label(String text,int size,int color){
  TextView t=new TextView(this);t.setText(text);t.setTextColor(color);t.setTextSize(size);t.setPadding(0,dp(4),0,dp(8));body.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
 }
}
