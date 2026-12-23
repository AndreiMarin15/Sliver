package me.arc.sliver;

import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.nowbar.DndGlance;
import me.arc.sliver.nowbar.GrabGlance;
import me.arc.sliver.widget.WidgetStatus;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;

/** Public widget presentation. Only a generic activity type and numeric progress cross into RemoteViews. */
final class SmartGlance {
 static final String LIVE="cover_glance_live_updates", DND="cover_glance_dnd", TAP="smart_glance_key";
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static volatile String displayed;
 private static Context app;
 private static long calendarChecked=-60001L,batteryChecked=-15001L;
 private static WidgetStatus.NextEvent upcoming;
 private static BatteryDisplay lastBattery;
 private static synchronized WidgetStatus.NextEvent upcoming(Context c){
  if(!WidgetStatus.agendaEnabled(c))return null;
  long now=android.os.SystemClock.elapsedRealtime();
  if(now-calendarChecked>60000){calendarChecked=now;upcoming=WidgetStatus.next(c,false);}
  return upcoming;
 }
 private static synchronized BatteryDisplay battery(Context c){
  long now=android.os.SystemClock.elapsedRealtime();
  if(lastBattery==null||now-batteryChecked>15000){batteryChecked=now;lastBattery=WidgetStatus.battery(c);}
  return lastBattery;
 }
 private static final Runnable refresh=new Runnable(){public void run(){
  if(app==null)return;
  android.appwidget.AppWidgetManager widgets=android.appwidget.AppWidgetManager.getInstance(app);
  if(widgets==null||widgets.getAppWidgetIds(new android.content.ComponentName(app,FlexWidget.class)).length==0){
   displayed=null;return;
  }
  State now=read(app);
  String signature=now==null?"":now.signature();
  if(signature.equals(displayed))return;
  displayed=signature;CoverWidget.refreshSmartGlance(app,now);
 }};
 private SmartGlance(){}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("sliver",Context.MODE_PRIVATE);}
 static boolean enabled(Context c){return listen(prefs(c));}
 static boolean listen(SharedPreferences p){return p.getBoolean(LIVE,false)||p.getBoolean(DND,false)||p.getBoolean(GlanceStack.CONTEXT,false)||p.getBoolean(GlanceStack.ENABLED,false);}
 static void rendered(State state){displayed=state==null?"":state.signature();}
 static void force(Context c){
  app=c.getApplicationContext();displayed=null;MAIN.removeCallbacks(refresh);MAIN.post(refresh);
 }
 // Posts/removals only affect the live card. DND, mode, wake and privacy
 // changes keep their own refresh paths, including clearing details on lock.
 static void onNotificationChange(Context c){
  if(!prefs(c).getBoolean(LIVE,false)||MAIN.hasCallbacks(refresh))return;
  PowerManager power=c.getSystemService(PowerManager.class);
  if(power!=null&&power.isInteractive())request(c);
 }
 static void request(final Context c){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   MAIN.post(new Runnable(){public void run(){request(c);}});return;
  }
  if(!enabled(c))return;
  app=c.getApplicationContext();
  if(!MAIN.hasCallbacks(refresh))MAIN.postDelayed(refresh,450);
 }
 static final class State {
  final String label,detail,description,key;
  State(String label,String detail,String description,String key){this.label=label;this.detail=detail;this.description=description;this.key=key;}
  String signature(){return label+"\n"+detail+"\n"+key;}
 }
 static State read(Context c){return read(c,true);}
 static State read(Context c,boolean includeLive){
  SharedPreferences p=prefs(c);
  boolean dnd=p.getBoolean(DND,false)&&DndGlance.read(c)!=null;
  SliverLiveActivity.Item live=null;
  if(includeLive&&p.getBoolean(LIVE,false))try{
   PowerManager power=c.getSystemService(PowerManager.class);
   if(power!=null&&power.isInteractive()&&LabNotifications.unlocked(c))live=LabNotifications.liveActivity(c);
  }catch(RuntimeException blocked){}
  if(live!=null){
   String detail=!live.detail.isEmpty()?live.detail:live.percent<0?"":live.percent+"%";
   boolean grab=GrabGlance.PACKAGE.equals(live.packageName)&&"Delivery in progress".equals(live.label);
   String label=grab?"Grab":live.label;
   String display=grab?GrabGlance.widgetDetail(detail):detail;
   if(dnd&&!grab)display+=(display.isEmpty()?"":" · ")+"DND";
   String spoken=(grab?"Grab, ":"")+live.label+(detail.isEmpty()?"":", "+detail)+(dnd?", Do Not Disturb":"");
   return new State(label,display,spoken+(live.openIntent==null?"":". Open activity."),live.openIntent==null?null:live.key);
  }
  boolean context=p.getBoolean(GlanceStack.CONTEXT,false);
  if(context&&SliverContext.carMode(c))return new State("Car mode",dnd?"DND":"","Android car mode is active.",null);
  if(p.getBoolean(GlanceStack.ENABLED,false)){
   // Let the user's upcoming calendar event beat generic DND or a manual session label.
   if(dnd||context&&SliverContext.gaming(c)){
    WidgetStatus.NextEvent next=upcoming(c);
    long remaining=next==null?-1:next.begin-System.currentTimeMillis();
    if(remaining>=0&&remaining<=30*60*1000L)
     return new State("Event soon","In "+Math.max(1,(remaining+59999)/60000)+" min","Upcoming calendar event.",null);
   }
   BatteryDisplay battery=CoverWidget.batteryMode(c)==2?null:battery(c);
   if(battery!=null&&battery.isLow())return new State("Battery low",battery.inlineText(),battery.description(false),null);
  }
  if(context&&SliverContext.gaming(c))return new State("Gaming session",dnd?"DND":"","Your Sliver gaming session is active.",null);
  if(dnd)return new State("Do Not Disturb","","Do Not Disturb is on",null);
  if(p.getBoolean(GlanceStack.ENABLED,false)&&GlanceSlot.mode(p)==GlanceSlot.EVENT&&!WidgetStatus.agendaEnabled(c))
   return new State("Glance","","Browse your glance cards.",null);
  return null;
 }
}
