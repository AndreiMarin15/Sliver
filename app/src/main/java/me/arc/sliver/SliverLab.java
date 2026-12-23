package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.SliverPress;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class SliverLab extends Activity {
 private LinearLayout body,root;
 private ScrollView page;
 private PopupStyle ui;
 private SettingsSurface surface;
 private SharedPreferences prefs;
 public static final String WIDGET_NOTICES="widget_live_notifications", WIDGET_MEDIA="widget_live_media";
 static final String COVER_ARTWORK="direct_cover_media_artwork";
 private Boolean lastGrant;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  prefs=getSharedPreferences("sliver",MODE_PRIVATE);

 }
 @Override public void onResume(){
  super.onResume();boolean grant=LabNotifications.granted(this);
  if(lastGrant==null||grant!=lastGrant.booleanValue())CoverWidget.refreshAll(this);
  lastGrant=grant;render();
 }
 @Override public void onBackPressed(){finish();}
 private int dp(int p){return Math.round(p*getResources().getDisplayMetrics().density);}
 private void render(){
  ui=new PopupStyle(this);
  surface=new SettingsSurface(this,ui,"Notifications & Now Playing",
   "Choose what can appear on the cover and what stays private.");
  root=surface.content;page=surface.scroll;body=root;
  section("ACCESS");
  final boolean access=LabNotifications.granted(this);
  detail(!access?"Allow Notification Access in Android, then choose what to show here.":
   LabNotifications.diagnosticsConnected()?"Notification Access is on.":"Access is allowed. Waiting for Android to connect.");
  action(access?"Manage access in Android  ›":"Allow access in Android  ›",new Runnable(){public void run(){system(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);}});
  section("NOTIFICATIONS");
  boolean n=prefs.getBoolean(WIDGET_NOTICES,false),m=prefs.getBoolean(WIDGET_MEDIA,false);
  toggle("Show notifications",WIDGET_NOTICES,false);
  if(n){
   detail("On Direct Cover, swipe down from Favorites. Swipe a card sideways to dismiss it, or tap empty space to go back.");
   toggle("Show public preview text",WidgetNoticeIndex.TEXT,false);
   detail("On the optional widget, only text an app marks as public can show while locked.");
   toggle("Show sender and message after unlock","widget_notice_private_text",false);
   detail("Turn off both preview options to show counts only.");
  }
  section("MEDIA");
  toggle("Show Now Playing",WIDGET_MEDIA,false);
  if(m){
   detail("Tap to open the player. Use × to dismiss a paused track.");
   toggle("Show track title","widget_media_title",false);
   toggle("Show artwork on cover",COVER_ARTWORK,true);
   detail("Others may see the title on your cover screen.");
  }
  section("SAMPLE PREVIEW");
  if(n){
   boolean unlockedPreview=prefs.getBoolean("widget_notice_private_text",false);
   label(unlockedPreview?"Messages  ·  Alex: See you soon  ›":prefs.getBoolean(WidgetNoticeIndex.TEXT,false)?"Messages  ·  New message  ›":"Messages  ·  1 notification  ›",14,ui.ink);
   label("Mail  ·  3 notifications  ›",14,ui.ink);
  }
  if(m)label(prefs.getBoolean("widget_media_title",false)?"Example track  ·  ◂ ▶ ▸":"Now Playing  ·  ◂ ▶ ▸",14,ui.ink);
  if(!n&&!m)detail("Both features are off.");
  else if(!access)detail("Sample only. Nothing appears until access is granted.");
  else detail("Sample content. No real messages or tracks are shown here.");
  body=root;
 }

 private void section(String name){body=surface.group(root,name);}
 private void detail(String value){TextView v=label(value,12,ui.muted);v.setPadding(dp(3),0,dp(3),dp(6));}
 private void refreshHere(){
  final int y=page.getScrollY();render();final ScrollView current=page;
  current.post(new Runnable(){public void run(){current.scrollTo(0,y);}});
 }
 private void toggle(String title,final String key,boolean defaultValue){
  android.widget.Switch control=new android.widget.Switch(this);
  control.setText(title);control.setTextColor(ui.ink);control.setTextSize(15);
  control.setPadding(dp(3),dp(6),dp(4),dp(6));control.setMinHeight(dp(48));control.setSwitchPadding(dp(12));
  control.setThumbTintList(new android.content.res.ColorStateList(
   new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{ui.accent,ui.muted}));
  control.setTrackTintList(new android.content.res.ColorStateList(
   new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{SliverTheme.mix(ui.raised,ui.accent,38),SliverTheme.mix(ui.raised,ui.muted,32)}));
  control.setChecked(prefs.getBoolean(key,defaultValue));body.addView(control,new LinearLayout.LayoutParams(-1,-2));
  control.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.CompoundButton button,boolean checked){
    prefs.edit().putBoolean(key,checked).apply();CoverWidget.refreshAll(SliverLab.this);
    refreshHere();
   }
  });
 }
 private void system(String setting){
  try{startActivity(new Intent(setting));}catch(RuntimeException unavailable){label("Open this permission in Android Settings.",14,ui.accent);}
 }
 private TextView label(String text,int size,int color){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);
  v.setPadding(dp(3),dp(6),dp(3),dp(6));body.addView(v);return v;
 }
 private void action(String name,final Runnable run){
  TextView v=label(name,15,ui.accent);v.setGravity(Gravity.CENTER_VERTICAL);v.setMinHeight(dp(48));v.setFocusable(true);
  android.util.TypedValue attr=new android.util.TypedValue();
  if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true))v.setForeground(getDrawable(attr.resourceId));
  SliverPress.control(v,false,new android.view.View.OnClickListener(){public void onClick(android.view.View view){run.run();}});
 }
}
