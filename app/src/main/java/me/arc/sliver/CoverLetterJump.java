package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;

import android.app.Activity;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class CoverLetterJump extends Activity {
 private int widget;
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("sliver",MODE_PRIVATE);}
 private static boolean allowed(Context c,int id){
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  AppWidgetProviderInfo info=manager==null?null:manager.getAppWidgetInfo(id);
  SharedPreferences p=prefs(c);
  return id>0&&info!=null&&new ComponentName(c,FlexWidget.class).equals(info.provider)&&TapPages.mode(p)==0
   &&p.getBoolean(CoverExtras.JUMP,false)&&LabNotifications.unlocked(c);
 }
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  widget=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
  String keys=getIntent().getStringExtra("letters");
  if(keys==null||!keys.matches("[A-Z#]{1,27}")||!allowed(this,widget)){finish();return;}
  final PopupStyle style=new PopupStyle(this);
  final Dialog dialog=new Dialog(this);style.prepare(dialog,true,true,false);
  LinearLayout panel=style.frame("Jump to letter");style.grip(panel,new Runnable(){public void run(){finish();}});
  LinearLayout title=new LinearLayout(this);title.setGravity(android.view.Gravity.CENTER_VERTICAL);
  title.addView(style.title("Jump to letter",22),new LinearLayout.LayoutParams(0,-2,1));
  title.addView(style.close(new Runnable(){public void run(){finish();}}),new LinearLayout.LayoutParams(style.dp(44),style.dp(44)));
  panel.addView(title);
  ScrollView scroll=style.scroll(192);
  LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(grid);panel.addView(scroll);
  LinearLayout row=null;
  for(int i=0;i<keys.length();i++){
   if(i%6==0){row=new LinearLayout(this);grid.addView(row,new LinearLayout.LayoutParams(-1,-2));}
   final String key=keys.substring(i,i+1);
   TextView letter=style.button(key,false,new Runnable(){public void run(){jump(key);}});
   letter.setContentDescription(key.equals("#")?"Jump to other app names":"Jump to "+key);
   LinearLayout.LayoutParams box=new LinearLayout.LayoutParams(0,style.dp(46),1);
   box.setMarginEnd(style.dp(3));box.bottomMargin=style.dp(3);
   row.addView(letter,box);
  }
  panel.addView(style.button("Back to Favorites",false,new Runnable(){public void run(){jump("☆");}}));
  dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){public void onDismiss(android.content.DialogInterface v){if(!isFinishing())finish();}});
  style.present(dialog,panel,true);
 }
 private void jump(final String key){
  if(!allowed(this,widget)){finish();return;}
  final Context app=getApplicationContext();final int id=widget;
  finish();
  new Handler(Looper.getMainLooper()).postDelayed(new Runnable(){public void run(){
   if(!allowed(app,id))return;
   if("☆".equals(key)){CoverWidget.resetAfterAppLaunch(app,id);return;}
   CoverWidget.jumpContinuousLetter(app,id,key);
  }},220);
 }
}
