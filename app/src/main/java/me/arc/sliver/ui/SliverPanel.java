package me.arc.sliver.ui;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.notifications.PopupSizing;

import android.app.Activity;
import android.app.Dialog;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Sliver-owned panels. Only the dimming, focus and Back handling come from the window. */
public final class SliverPanel {
 public static final class Action {
  final String label;
  final boolean primary,destructive;
  final Runnable run;
  public Action(String label,boolean primary,Runnable run){this(label,primary,false,run);}
  private Action(String label,boolean primary,boolean destructive,Runnable run){this.label=label;this.primary=primary;this.destructive=destructive;this.run=run;}
  public static Action destructive(String label,Runnable run){return new Action(label,false,true,run);}
 }
 private SliverPanel(){}
 public static void show(final Activity a,String title,String message,boolean stack,Action... actions){
  if(a.isFinishing()||a.isDestroyed())return;
  final Dialog popup=new Dialog(a);
  PopupStyle style=new PopupStyle(a);
  style.prepare(popup,false,true,true);
  LinearLayout panel=card(a,title,message,stack,new Runnable(){public void run(){popup.dismiss();}},actions);
  style.present(popup,panel,true);
  panel.requestFocus();
 }
 public static LinearLayout card(final Activity a,String title,String message,boolean stack,final Runnable dismiss,Action... actions){
  PopupStyle style=new PopupStyle(a);
  LinearLayout panel=style.frame(title);
  style.grip(panel,dismiss);
  LinearLayout top=new LinearLayout(a);top.setGravity(Gravity.CENTER_VERTICAL);
  TextView heading=style.title(title,22);
  top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  top.addView(style.close(dismiss),new LinearLayout.LayoutParams(style.dp(42),style.dp(42)));
  panel.addView(top,new LinearLayout.LayoutParams(-1,-2));
  boolean vertical=stack||PopupSizing.stack(actions.length,style.width(),a.getResources().getConfiguration().fontScale);
  ScrollView scroll=style.scroll(vertical?94:144);
  LinearLayout content=new LinearLayout(a);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);
  boolean body=message!=null&&!message.isEmpty();
  if(body){
   TextView note=style.text(message,14,style.muted);note.setLineSpacing(style.dp(3),1f);
   note.setPadding(0,style.dp(3),0,style.dp(10));
   content.addView(note,new LinearLayout.LayoutParams(-1,-2));
  }
  LinearLayout buttons=new LinearLayout(a);buttons.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
  for(final Action action:actions){
   TextView button=style.button(action.label,action.primary,new Runnable(){public void run(){dismiss.run();if(action.run!=null)action.run.run();}});
   if(action.destructive){button.setTextColor(style.pastel?0xff9c2038:0xffffacb5);}
   LinearLayout.LayoutParams size=vertical?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-1,1);
   if(buttons.getChildCount()>0){if(vertical)size.topMargin=style.dp(6);else size.setMarginStart(style.dp(7));}
   buttons.addView(button,size);
  }
  if(vertical)content.addView(buttons,new LinearLayout.LayoutParams(-1,-2));
  if(body||vertical)panel.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
  if(!vertical)panel.addView(buttons,new LinearLayout.LayoutParams(-1,-2));
  return panel;
 }
 public static void banner(final Activity a,String message){
  View view=a.findViewById(android.R.id.content);
  if(!(view instanceof FrameLayout)||a.isDestroyed()||a.isFinishing())return;
  final FrameLayout host=(FrameLayout)view;
  final String marker="me.arc.sliver.banner";
  View previous=host.findViewWithTag(marker);if(previous!=null)host.removeView(previous);
  PopupStyle style=new PopupStyle(a);
  final TextView notice=style.text(message,13,style.ink);notice.setTag(marker);
  notice.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  notice.setPadding(style.dp(14),style.dp(10),style.dp(14),style.dp(10));notice.setMinHeight(style.dp(42));
  notice.setBackground(style.fill(style.raised,14));notice.setElevation(style.dp(8));notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
  p.setMargins(style.dp(14),style.dp(8),style.dp(14),style.dp(14));host.addView(notice,p);
  if(android.animation.ValueAnimator.areAnimatorsEnabled()){
   notice.setAlpha(0);notice.setTranslationY(style.dp(6));notice.animate().alpha(1).translationY(0).setDuration(130).start();
  }
  int duration=4400;
  AccessibilityManager manager=a.getSystemService(AccessibilityManager.class);
  if(Build.VERSION.SDK_INT>=29&&manager!=null)duration=manager.getRecommendedTimeoutMillis(duration,AccessibilityManager.FLAG_CONTENT_TEXT);
  notice.postDelayed(new Runnable(){public void run(){
   if(notice.getParent()!=host)return;
   if(!android.animation.ValueAnimator.areAnimatorsEnabled()||!notice.isShown()){host.removeView(notice);return;}
   notice.animate().cancel();
   notice.animate().alpha(0).translationY(style.dp(4)).setDuration(104).withEndAction(new Runnable(){public void run(){
    if(notice.getParent()==host)host.removeView(notice);
   }}).start();
  }},duration);
 }
}
