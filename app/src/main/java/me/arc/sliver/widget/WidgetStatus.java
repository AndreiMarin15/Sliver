package me.arc.sliver.widget;

import me.arc.sliver.clock.BatteryDisplay;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.BatteryManager;
import android.provider.CalendarContract;
import android.text.format.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class WidgetStatus {
 public static final String AGENDA_TITLE="widget_agenda_title_enabled";
 public static boolean agendaTitles(Context ctx){
  return ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(AGENDA_TITLE,false);
 }
 public static final class NextEvent{
  public final String title, time;
  public final long eventId,begin;
  public final boolean allDay;
  NextEvent(String title,String time,long eventId,long begin){this(title,time,eventId,begin,false);}
  NextEvent(String title,String time,long eventId,long begin,boolean allDay){
   this.title=cleanTitle(title);this.time=time;this.eventId=eventId;this.begin=begin;this.allDay=allDay;
  }
  public String label(boolean showTitle){return time.isEmpty()?"No events":showTitle&&!title.isEmpty()?title:"Next";}
  public String content(boolean showTitle){return label(showTitle)+(time.isEmpty()?"":" · "+time);}
  private static String cleanTitle(String raw){
   if(raw==null)return "";
   String plain=raw.replaceAll("[\\p{Z}\\p{Cc}]+"," ").trim();
   int limit=80;
   return plain.codePointCount(0,plain.length())>limit?plain.substring(0,plain.offsetByCodePoints(0,limit-1))+"…":plain;
  }
 }

 public static BatteryDisplay battery(Context ctx){
  int level=-1;
  long remaining=-1;
  BatteryDisplay.State state=BatteryDisplay.State.ON_BATTERY;
  try{
   BatteryManager manager=ctx.getSystemService(BatteryManager.class);
   Intent data=ctx.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
   if(data!=null){
    int n=data.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=data.getIntExtra(BatteryManager.EXTRA_SCALE,0);
    if(scale>0&&n>=0&&n<=scale)level=Math.round(n*100f/scale);
    int plugged=data.getIntExtra(BatteryManager.EXTRA_PLUGGED,0);
    int status=data.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
    if(plugged>0&&status==BatteryManager.BATTERY_STATUS_FULL)state=BatteryDisplay.State.FULL;
    else if(status==BatteryManager.BATTERY_STATUS_CHARGING)
     state=(plugged&BatteryManager.BATTERY_PLUGGED_WIRELESS)!=0?BatteryDisplay.State.WIRELESS:BatteryDisplay.State.CHARGING;
    else if(plugged>0)state=BatteryDisplay.State.PLUGGED;
   }else if(manager!=null&&manager.isCharging())state=BatteryDisplay.State.CHARGING;
   if(level<0&&manager!=null)level=manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
   if(manager!=null&&(state==BatteryDisplay.State.CHARGING||state==BatteryDisplay.State.WIRELESS))
    remaining=manager.computeChargeTimeRemaining();
  }catch(RuntimeException ignore){}
  return new BatteryDisplay(level,state,remaining);
 }
 public static boolean batteryDetails(Context ctx){
  return ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("widget_battery_details",true);
 }
 public static boolean agendaEnabled(Context ctx){
  return ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("widget_agenda",false)
   &&ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;
 }
 public static NextEvent next(Context ctx,boolean readTitle){
  if(!agendaEnabled(ctx))return null;
  long now=System.currentTimeMillis();Uri.Builder u=CalendarContract.Instances.CONTENT_URI.buildUpon();
  ContentUris.appendId(u,now);ContentUris.appendId(u,now+7L*24L*60L*60L*1000L);
  String begin=CalendarContract.Instances.BEGIN,allDay=CalendarContract.Instances.ALL_DAY;
  String eventId=CalendarContract.Instances.EVENT_ID;
  String[] columns=readTitle?new String[]{begin,allDay,eventId,CalendarContract.Instances.TITLE}:new String[]{begin,allDay,eventId};
  try(Cursor list=ctx.getContentResolver().query(u.build(),columns,
    CalendarContract.Instances.VISIBLE+"=1 AND "+begin+">=?",new String[]{Long.toString(now)},begin+" ASC")){
   if(list==null)return null;
   if(!list.moveToFirst())return new NextEvent(null,"",-1,0);
   boolean all=list.getInt(1)==1;
   SimpleDateFormat format=new SimpleDateFormat(all?"EEE":(DateFormat.is24HourFormat(ctx)?"EEE HH:mm":"EEE h:mm a"),Locale.getDefault());
   if(all)format.setTimeZone(TimeZone.getTimeZone("UTC"));
   return new NextEvent(readTitle?list.getString(3):null,format.format(new Date(list.getLong(0)))+(all?" · All day":""),list.getLong(2),list.getLong(0),all);
  }catch(RuntimeException denied){return null;}
 }
 public static Intent calendarIntent(){
  Uri.Builder u=CalendarContract.CONTENT_URI.buildUpon().appendPath("time");ContentUris.appendId(u,System.currentTimeMillis());
  return new Intent(Intent.ACTION_VIEW,u.build()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
 }
}
