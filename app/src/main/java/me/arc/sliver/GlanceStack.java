package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.nowbar.DndGlance;
import me.arc.sliver.nowbar.GlancePanelMotion;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.widget.WidgetStatus;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;

/** Cover-local contextual cards; all private source content stays behind unlock. */
public final class GlanceStack extends Activity {
 static final String ENABLED="cover_glance_stack";
 static final String CONTEXT="cover_glance_context";
 private final ArrayList<Card> cards=new ArrayList<>();
 private int index;
 private PopupStyle style;
 private LinearLayout content;
 private Dialog dialog;
 private static final class Card{
  final String type,title,detail,action; final Runnable open;final int priority;
  Card(int p,String type,String title,String detail,String action,Runnable open){
   this.priority=p;this.type=type;this.title=title;this.detail=detail;this.action=action;this.open=open;
  }
 }
 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);overridePendingTransition(0,0);
  if(!LabNotifications.unlocked(this)){finish();return;}
  style=new PopupStyle(this);dialog=new Dialog(this){
   @Override public boolean dispatchKeyEvent(android.view.KeyEvent event){
    int key=event.getKeyCode();
    if(cards.size()>1&&(key==android.view.KeyEvent.KEYCODE_DPAD_LEFT||key==android.view.KeyEvent.KEYCODE_DPAD_RIGHT)){
     if(event.getAction()==android.view.KeyEvent.ACTION_UP)move(key==android.view.KeyEvent.KEYCODE_DPAD_RIGHT?1:-1);
     return true;
    }
    return super.dispatchKeyEvent(event);
   }
  };
  style.prepare(dialog,true,true,true);
  LinearLayout panel=style.frame("Glance stack");
  style.grip(panel,new Runnable(){public void run(){finish();}});
  LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=style.title("Glance",23);heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  heading.addView(style.close(new Runnable(){public void run(){finish();}}),new LinearLayout.LayoutParams(style.dp(44),style.dp(44)));
  panel.addView(heading);
  content=new SwipeCards(this);content.setOrientation(LinearLayout.VERTICAL);panel.addView(content);
  dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){public void onDismiss(android.content.DialogInterface d){if(!isFinishing())finish();}});
  rebuild();style.present(dialog,panel,true);
 }
 @Override protected void onResume(){
  super.onResume();if(content!=null&&!LabNotifications.unlocked(this))finish();
 }
 @Override protected void onStop(){super.onStop();if(!isFinishing())finish();}
 @Override protected void onDestroy(){
  if(dialog!=null&&dialog.isShowing()){
   if(!LabNotifications.unlocked(this))PopupStyle.dismissImmediately(dialog);else dialog.dismiss();
  }
  super.onDestroy();
 }
 private void open(Intent intent){
  try{startActivity(intent);finish();}catch(RuntimeException e){SliverPanel.banner(this,"Can’t open this on the cover.");}
 }
 private void rebuild(){
  cards.clear();SharedPreferences p=SmartGlance.prefs(this);
  boolean dnd=p.getBoolean(SmartGlance.DND,false)&&DndGlance.read(this)!=null;
  if(p.getBoolean(GlanceStack.CONTEXT,false)&&SliverContext.carMode(this)){
   cards.add(new Card(84,"CONTEXT","Car mode","Android’s car interface is active.",null,null));
  }
  if(p.getBoolean(SmartGlance.LIVE,false))for(final SliverLiveActivity.Item item:SliverLiveActivity.ranked(this,LabNotifications.snapshot(this))){
   final String detail=!item.detail.isEmpty()?item.detail:item.percent<0?"Ongoing activity":item.percent+"% complete";
   cards.add(new Card(item.label.equals("Navigation in progress")?100:82+item.rank,"LIVE",item.label,detail,item.openIntent==null?null:"Open activity",item.openIntent==null?null:new Runnable(){public void run(){
    if(LabNotifications.openLiveActivity(GlanceStack.this,item.key))finish();
    else{rebuild();SliverPanel.banner(GlanceStack.this,"That activity is unavailable on the cover.");}
   }}));
  }
  final WidgetStatus.NextEvent next=WidgetStatus.next(this,WidgetStatus.agendaTitles(this));
  if(next!=null&&next.eventId>0&&next.begin>0){
   long ms=next.begin-System.currentTimeMillis();
   boolean soon=ms>=0&&ms<=30*60*1000L;
   cards.add(new Card(soon?90:55,soon?"STARTING SOON":"CALENDAR",next.label(WidgetStatus.agendaTitles(this)),
    soon?"In "+Math.max(1,(ms+59999)/60000)+" min · "+next.time:next.time,"Event details",new Runnable(){public void run(){
     open(new Intent(GlanceStack.this,CoverTools.class)
      .putExtra(CoverTools.EXTRA_EVENT_ID,next.eventId).putExtra(CoverTools.EXTRA_EVENT_START,next.begin));
    }}));
  }
  String note=GlanceSlot.pin(p);
  if(note!=null){
   int mode=GlanceSlot.mode(p)==GlanceSlot.CHECKLIST?GlanceSlot.CHECKLIST:GlanceSlot.NOTE;
   cards.add(new Card(48,"PINNED",GlanceSlot.LABELS[mode],GlanceSlot.secondary(mode,note),"Open note",new Runnable(){public void run(){
    open(new Intent(GlanceStack.this,QuickCapture.class).putExtra(QuickCapture.LIBRARY,true).putExtra(GlanceSlot.OPEN,true));
   }}));
  }
  BatteryDisplay battery=WidgetStatus.battery(this);
  if(CoverWidget.batteryMode(this)!=2){
   cards.add(new Card(battery.isLow()?88:battery.charging()?60:30,"DEVICE",battery.isLow()?"Battery low":"Battery",battery.text(true),null,null));
  }
  if(dnd)cards.add(new Card(35,"SYSTEM","Do Not Disturb","Notification interruptions are limited.",null,null));
  final boolean gaming=SliverContext.gaming(this);
  if(p.getBoolean(CONTEXT,false)){
   cards.add(new Card(gaming?65:10,"SESSION","Gaming",gaming?SliverContext.gamingMinutesRemaining(this)+" min left in your Sliver session.":"Start a one-hour label in Sliver. System settings won’t change.",
    gaming?"End session":"Start session",new Runnable(){public void run(){
      if(gaming)SliverContext.stopGaming(GlanceStack.this);else if(!SliverContext.startGaming(GlanceStack.this)){SliverPanel.banner(GlanceStack.this,"Couldn’t start the session.");return;}
      SmartGlance.force(GlanceStack.this);index=0;rebuild();
    }}));
  }
  cards.add(new Card(0,"PREFERENCES","Glance settings","Choose what gets the top spot on the widget.","Open settings",new Runnable(){public void run(){
    open(new Intent(GlanceStack.this,WidgetSettings.class).putExtra(WidgetSettings.FROM_COVER,true));
  }}));
  cards.sort(new java.util.Comparator<Card>(){public int compare(Card a,Card b){return Integer.compare(b.priority,a.priority);}});
  index=Math.min(index,cards.size()-1);
  showCard(0,content.getChildCount()>0);
 }
 private void move(int delta){
  if(cards.size()<=1)return;
  index=(index+delta+cards.size())%cards.size();showCard(delta,true);
 }
 private void showCard(int direction,boolean animated){
  content.removeAllViews();final Card card=cards.get(index);
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
  LinearLayout surface=new LinearLayout(this);surface.setOrientation(LinearLayout.VERTICAL);
  surface.setPadding(style.dp(14),style.dp(10),style.dp(14),style.dp(10));
  GradientDrawable tint=new GradientDrawable();tint.setCornerRadius(style.dp(16));tint.setColor(SliverTheme.mix(style.base,style.accent,7));surface.setBackground(tint);
  TextView kind=style.eyebrow(card.type);surface.addView(kind);
  TextView title=style.title(card.title,22);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);surface.addView(title);
  TextView detail=style.text(card.detail,14,style.muted);detail.setMaxLines(2);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
  detail.setPadding(0,style.dp(3),0,style.dp(4));surface.addView(detail);
  if(cards.size()>1){
   surface.setFocusable(true);surface.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
   surface.setContentDescription(card.title+". "+card.detail+" Card "+(index+1)+" of "+cards.size()+".");
   kind.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   detail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   surface.setAccessibilityDelegate(new View.AccessibilityDelegate(){
    @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){
     super.onInitializeAccessibilityNodeInfo(v,info);info.setScrollable(true);
     info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
     info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(View v,int action,Bundle args){
     if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){move(1);return true;}
     if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){move(-1);return true;}
     return super.performAccessibilityAction(v,action,args);
    }
   });
  }
  page.addView(surface,new LinearLayout.LayoutParams(-1,-2));
  if(card.open!=null){
   TextView cta=style.button(card.action,true,card.open);cta.setMinHeight(style.dp(48));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=style.dp(11);page.addView(cta,lp);
  }
  content.addView(page,new LinearLayout.LayoutParams(-1,-2));
  if(animated){
   if(direction==0)GlancePanelMotion.state(page);
   else GlancePanelMotion.carousel(page,direction);
  }
  if(cards.size()>1){
   LinearLayout rail=new LinearLayout(this);rail.setGravity(Gravity.CENTER);
   rail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   for(int i=0;i<cards.size();i++){
    View marker=new View(this);
    marker.setBackground(style.fill(i==index?style.accent:SliverTheme.mix(style.base,style.muted,40),3));
    LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(style.dp(i==index?11:4),style.dp(4));
    size.setMarginStart(style.dp(3));size.setMarginEnd(style.dp(3));rail.addView(marker,size);
   }
   content.addView(rail,new LinearLayout.LayoutParams(-1,style.dp(20)));
  }
 }
 private final class SwipeCards extends LinearLayout {
  private final int slop;
  private float x,y;private boolean tracking,horizontal;
  SwipeCards(android.content.Context context){
   super(context);slop=android.view.ViewConfiguration.get(context).getScaledTouchSlop();
  }
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     x=e.getRawX();y=e.getRawY();tracking=cards.size()>1;horizontal=false;return false;
    case MotionEvent.ACTION_MOVE:return track(e);
    case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_UP:case MotionEvent.ACTION_POINTER_DOWN:
     tracking=false;horizontal=false;return false;
    default:return false;
   }
  }
  private boolean track(MotionEvent e){
   if(!tracking)return false;
   float dx=Math.abs(e.getRawX()-x),dy=Math.abs(e.getRawY()-y);
   if(horizontal)return true;
   if(dy>slop&&dx<=dy*1.35f){tracking=false;return false;}
   if(dx>slop&&dx>dy*1.35f)horizontal=true;
   return horizontal;
  }
  @Override public boolean onTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:return tracking;
    case MotionEvent.ACTION_MOVE:track(e);return true;
    case MotionEvent.ACTION_UP:
     float dx=e.getRawX()-x,dy=e.getRawY()-y;
     boolean change=tracking&&horizontal&&Math.abs(dx)>=style.dp(36)&&Math.abs(dx)>Math.abs(dy)*1.35f;
     tracking=false;horizontal=false;
     if(change)move(dx<0?1:-1);
     return true;
    case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_POINTER_DOWN:
     tracking=false;horizontal=false;return true;
    default:return true;
   }
  }
 }
}
