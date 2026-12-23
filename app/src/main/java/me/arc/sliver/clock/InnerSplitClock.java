package me.arc.sliver.clock;

import me.arc.sliver.appearance.SliverFonts;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextClock;

/** The same split-day composition as Direct Cover, sized for the main screen. */
final class InnerSplitClock extends LinearLayout {
 private final TextClock top,bottom,time,date;
 private final android.widget.TextView battery;
 InnerSplitClock(Context context,int widthDp){
  super(context);setOrientation(VERTICAL);setGravity(Gravity.START);
  float letters=Math.max(52,Math.min(94,widthDp*.319f));
  int cap=dp(letters*.286f),whole=dp(letters*1.06f);
  top=day(letters);bottom=day(letters);
  addView(band(top,whole,0),new LayoutParams(-1,cap));
  addView(band(bottom,whole,cap-whole),new LayoutParams(-1,cap));
  LinearLayout center=new LinearLayout(context);center.setGravity(Gravity.CENTER_VERTICAL);
  time=small("h:mm","HH:mm",widthDp);date=small("MMM d","MMM d",widthDp);date.setAllCaps(true);
  time.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);date.setGravity(Gravity.CENTER);
  center.addView(time,new LayoutParams(0,-1,1));center.addView(date,new LayoutParams(0,-1,1.28f));
  battery=new android.widget.TextView(context);battery.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
  battery.setTextSize(Math.max(11,Math.min(16,widthDp*.054f)));battery.setLetterSpacing(.11f);battery.setMaxLines(1);
  SliverFonts.apply(battery,SliverFonts.MANROPE,620);center.addView(battery,new LayoutParams(0,-1,1));
  addView(center,1,new LayoutParams(-1,dp(Math.max(19,letters*.252f))));
 }
 private TextClock day(float size){
  TextClock d=new TextClock(getContext());d.setFormat12Hour("EEE");d.setFormat24Hour("EEE");d.setAllCaps(true);
  d.setGravity(Gravity.CENTER);d.setIncludeFontPadding(false);
  d.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,size);d.setLetterSpacing(.065f);
  SliverFonts.apply(d,SliverFonts.MANROPE,250);
  d.setMaxLines(1);d.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);return d;
 }
 private TextClock small(String format12,String format24,int widthDp){
  TextClock c=new TextClock(getContext());c.setFormat12Hour(format12);c.setFormat24Hour(format24);
  c.setTextSize(Math.max(11,Math.min(16,widthDp*.054f)));c.setGravity(Gravity.CENTER_VERTICAL);c.setLetterSpacing(.11f);c.setMaxLines(1);
  SliverFonts.apply(c,SliverFonts.MANROPE,620);return c;
 }
 private FrameLayout band(TextClock text,int height,int offset){
  FrameLayout frame=new FrameLayout(getContext());frame.setClipChildren(true);
  FrameLayout.LayoutParams slot=new FrameLayout.LayoutParams(-1,height);slot.topMargin=offset;frame.addView(text,slot);return frame;
 }
 void refreshBattery(){
  android.os.BatteryManager manager=getContext().getSystemService(android.os.BatteryManager.class);
  int percent=manager==null?-1:manager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
  battery.setText(percent>=0&&percent<=100?percent+"%":"");
  battery.setContentDescription(percent>=0&&percent<=100?"Battery "+percent+" percent":null);
 }
 void editionFace(int font){
  SliverFonts.apply(top,font,280);SliverFonts.apply(bottom,font,280);
  SliverFonts.apply(time,font,600);SliverFonts.apply(date,font,600);SliverFonts.apply(battery,font,600);
 }
 void ink(int main,int secondary){top.setTextColor(main);bottom.setTextColor(main);time.setTextColor(main);date.setTextColor(secondary);battery.setTextColor(secondary);}
 private int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
}
