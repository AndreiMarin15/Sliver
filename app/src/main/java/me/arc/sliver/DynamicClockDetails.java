package me.arc.sliver;

import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.clock.ClockDayPhase;
import me.arc.sliver.clock.CoverClockStyle;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.view.View;
import android.widget.*;
import java.time.ZonedDateTime;
import java.util.Set;

/** At most one pending, non-wakeup alarm; hosted clock text continues independently. */
public final class DynamicClockDetails extends BroadcastReceiver {
 static final String PREF="cover_clock_dynamic_faces",SOLAR_DOTS="solar_arc_phase_dots";
 private static final String CHANGE="me.arc.sliver.PHASE_BOUNDARY";
 private static long scheduled=-1L;
 private static int lastWake=-1;
 private static final int[] SOLAR={R.drawable.phase_solar_0,R.drawable.phase_solar_1,R.drawable.phase_solar_2,R.drawable.phase_solar_3};
 private static final int[] SOLAR_WITH_DOT={R.drawable.phase_solar_dot_0,R.drawable.phase_solar_dot_1,R.drawable.phase_solar_dot_2,R.drawable.phase_solar_dot_3};
 private static final int[] LINE_LIGHT={R.drawable.phase_line_light_0,R.drawable.phase_line_light_1,R.drawable.phase_line_light_2,R.drawable.phase_line_light_3};
 private static final int[] LINE_DARK={R.drawable.phase_line_dark_0,R.drawable.phase_line_dark_1,R.drawable.phase_line_dark_2,R.drawable.phase_line_dark_3};
 private static final int[] PIXEL_LIGHT={R.drawable.phase_pixel_light_0,R.drawable.phase_pixel_light_1,R.drawable.phase_pixel_light_2,R.drawable.phase_pixel_light_3};
 private static final int[] PIXEL_DARK={R.drawable.phase_pixel_dark_0,R.drawable.phase_pixel_dark_1,R.drawable.phase_pixel_dark_2,R.drawable.phase_pixel_dark_3};
 static final String[] LABEL={"Dawn","Day","Dusk","Night"};
 static final String SOLAR_SPLIT_SIZE="solar_split_arc_size";
 static final String[] SIZE_LABELS={"Small","Medium","Large"};
 private static final int[][] DOCK={{R.drawable.solar_dock_0_0,R.drawable.solar_dock_0_1,R.drawable.solar_dock_0_2,R.drawable.solar_dock_0_3,R.drawable.solar_dock_0_4,R.drawable.solar_dock_0_5,R.drawable.solar_dock_0_6,R.drawable.solar_dock_0_7,R.drawable.solar_dock_0_8},{R.drawable.solar_dock_1_0,R.drawable.solar_dock_1_1,R.drawable.solar_dock_1_2,R.drawable.solar_dock_1_3,R.drawable.solar_dock_1_4,R.drawable.solar_dock_1_5,R.drawable.solar_dock_1_6,R.drawable.solar_dock_1_7,R.drawable.solar_dock_1_8},{R.drawable.solar_dock_2_0,R.drawable.solar_dock_2_1,R.drawable.solar_dock_2_2,R.drawable.solar_dock_2_3,R.drawable.solar_dock_2_4,R.drawable.solar_dock_2_5,R.drawable.solar_dock_2_6,R.drawable.solar_dock_2_7,R.drawable.solar_dock_2_8}};
 static int dockSize(int value){return value>=0&&value<DOCK.length?value:1;}
 private static int solarArt(Context c,int style,boolean enabled,boolean dots,int phase,int sizeOverride){
  if(style==CoverClockStyle.SOLAR_SPLIT){
   int size=dockSize(sizeOverride<0?prefs(c).getInt(SOLAR_SPLIT_SIZE,1):sizeOverride);
   return DOCK[size][enabled?(dots?5:1)+phase:0];
  }
  return enabled?(dots?SOLAR_WITH_DOT:SOLAR)[phase]:R.drawable.widget_clock_solar_mark;
 }
 static final Set<String> EMPTY=java.util.Collections.emptySet();
 static boolean enabled(Set<String> chosen,int style){return chosen.contains(Integer.toString(style));}
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("sliver",Context.MODE_PRIVATE);}
 static boolean enabled(Context c,int style){return enabled(prefs(c).getStringSet(PREF,EMPTY),style);}
 private static boolean active(Context c){
  SharedPreferences p=prefs(c);
  if(!p.getBoolean("widget_clock_enabled",true)||!enabled(c,CoverClockStyle.valid(p.getInt(CoverWidget.CLOCK_SKIN,0))))return false;
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  return manager!=null&&manager.getAppWidgetIds(new ComponentName(c,FlexWidget.class)).length!=0;
 }
 private static boolean pixel(int style){return style>=CoverClockStyle.PIXEL_PRINCESS&&style<=CoverClockStyle.PIXEL_POSTCARD;}
 private static int glyph(int style,int part,boolean darkInk){
  if(CoverClockStyle.solar(style))return SOLAR[part];
  return (pixel(style)?(darkInk?PIXEL_DARK:PIXEL_LIGHT):(darkInk?LINE_DARK:LINE_LIGHT))[part];
 }
 static boolean lightCover(Context c){
  SharedPreferences p=prefs(c);
  return SliverTheme.lightCover(p.getInt(SliverTheme.SURFACE_KEY,0),p.getInt(SliverTheme.COVER_KEY,0),p.getInt(SliverTheme.OPACITY_KEY,100));
 }
 static int accent(Context c){
  SharedPreferences p=prefs(c);
  return SliverTheme.coverAccent(p.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),p.getInt(SliverTheme.SURFACE_KEY,0),
    p.getInt(SliverTheme.COVER_KEY,0),p.getInt(SliverTheme.OPACITY_KEY,100));
 }
 static void widget(Context c,RemoteViews v,int style,boolean clock,int accent,boolean light){
  boolean on=clock&&enabled(c,style);int phase=on?ClockDayPhase.current():ClockDayPhase.NIGHT;
  if(CoverClockStyle.solar(style)){
   if(style==CoverClockStyle.SOLAR_SPLIT)v.setViewVisibility(R.id.widget_clock_solar_mark,clock?View.VISIBLE:View.GONE);
   v.setImageViewIcon(R.id.widget_clock_solar_mark,Icon.createWithResource(c,solarArt(c,style,on,on&&prefs(c).getBoolean(SOLAR_DOTS,false),phase,-1)).setTint(accent));
  }else{
   v.setTextViewCompoundDrawablesRelative(R.id.widget_date,on?glyph(style,phase,light):0,0,0,0);
  }
 }
 static void preview(Context c,View header,int style,boolean clock,int accent,boolean light,Boolean override,int phase){
  preview(c,header,style,clock,accent,light,override,phase,null);
 }
 static void preview(Context c,View header,int style,boolean clock,int accent,boolean light,Boolean override,int phase,Boolean previewDots){
  preview(c,header,style,clock,accent,light,override,phase,previewDots,-1);
 }
 static void preview(Context c,View header,int style,boolean clock,int accent,boolean light,Boolean override,int phase,Boolean previewDots,int sizeOverride){
  boolean on=clock&&(override==null?enabled(c,style):override);
  int part=!on?ClockDayPhase.NIGHT:phase<0||phase>3?ClockDayPhase.current():phase;
  if(CoverClockStyle.solar(style)){
   ImageView mark=header.findViewById(R.id.widget_clock_solar_mark);
   if(mark!=null){
    if(style==CoverClockStyle.SOLAR_SPLIT)mark.setVisibility(clock?View.VISIBLE:View.GONE);
    boolean dots=previewDots==null?prefs(c).getBoolean(SOLAR_DOTS,false):previewDots;
    mark.setImageResource(solarArt(c,style,on,dots,part,sizeOverride));mark.setColorFilter(accent);
   }
  }else{
   TextView date=header.findViewById(R.id.widget_date);
   if(date!=null){
    Drawable art=on?c.getDrawable(glyph(style,part,light)):null;
    date.setCompoundDrawablesRelativeWithIntrinsicBounds(art,null,null,null);
   }
  }
 }
 static synchronized void sync(Context c){
  AlarmManager m=c.getSystemService(AlarmManager.class);if(m==null)return;
  Intent i=new Intent(c,DynamicClockDetails.class).setAction(CHANGE);
  if(!active(c)){
   if(scheduled==0L)return;
   PendingIntent old=PendingIntent.getBroadcast(c,3,i,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
   if(old!=null){m.cancel(old);old.cancel();}
   scheduled=0L;lastWake=-1;return;
  }
  long next=ClockDayPhase.next(ZonedDateTime.now());
  if(next==scheduled)return;
  try{
   PendingIntent pending=PendingIntent.getBroadcast(c,3,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   m.setWindow(AlarmManager.RTC,next,12*60*1000L,pending);scheduled=next;
  }catch(RuntimeException ignored){scheduled=-1L;}
 }
 static void onWake(Context c){
  if(!active(c))return;
  int now=ClockDayPhase.current();
  if(lastWake==now)return;
  lastWake=now;CoverWidget.refreshDynamicClockDetails(c);sync(c);
 }
 @Override public void onReceive(Context c,Intent i){
  String action=i.getAction();
  if(!CHANGE.equals(action)&&!Intent.ACTION_TIME_CHANGED.equals(action)&&!Intent.ACTION_TIMEZONE_CHANGED.equals(action))return;
  scheduled=-1L;lastWake=-1;
  if(active(c))CoverWidget.refreshDynamicClockDetails(c);
  sync(c);
 }
}
