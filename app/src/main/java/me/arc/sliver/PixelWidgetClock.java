package me.arc.sliver;

import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.navigation.CoverReturnLayouts;

import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.res.Resources;
import android.graphics.*;
import android.os.PowerManager;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.RemoteViews;
import java.util.Date;
import java.util.Locale;

/** Use app-drawn glyphs only while the screen is on. Keep TextClock as the cold fallback. */
final class PixelWidgetClock {
 private static boolean watching;
 private static final BroadcastReceiver receiver=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   String action=intent.getAction();
   // The screen-off event switches to the host's TextClock once. Ignore
   // minute ticks while it is already in use; wake/time-change still refresh.
   if(Intent.ACTION_TIME_TICK.equals(action)){
    PowerManager power=context.getSystemService(PowerManager.class);
    if(power==null||!power.isInteractive())return;
   }
   CoverWidget.refreshPixelTime(context,Intent.ACTION_SCREEN_OFF.equals(action));
  }
 };
 static int style(int layout){
  for(int i=CoverClockStyle.PIXEL_PRINCESS;i<=CoverClockStyle.PIXEL_POSTCARD;i++)
   if(CoverClockStyle.layout(i)==layout)return i;
  return -1;
 }
 static void sync(Context context){
  Context app=context.getApplicationContext();
  SharedPreferences prefs=app.getSharedPreferences("sliver",0);
  boolean needed=prefs.getBoolean("widget_clock_enabled",true)
   &&style(CoverClockStyle.layout(prefs.getInt(CoverWidget.CLOCK_SKIN,0)))>=0
   &&AppWidgetManager.getInstance(app).getAppWidgetIds(new ComponentName(app,FlexWidget.class)).length>0;
  if(needed&&!watching){
   IntentFilter f=new IntentFilter();
   f.addAction(Intent.ACTION_TIME_TICK);f.addAction(Intent.ACTION_TIME_CHANGED);f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
   f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);
   app.registerReceiver(receiver,f);watching=true;
  }else if(!needed&&watching){app.unregisterReceiver(receiver);watching=false;}
 }
 static void apply(Context c,RemoteViews v,boolean clock,boolean off){
  int style=style(CoverReturnLayouts.logical(v.getLayoutId()));if(style<0||!clock)return;
  boolean show=false;
  PowerManager p=(PowerManager)c.getSystemService(Context.POWER_SERVICE);
  if(watching&&!off&&p!=null&&p.isInteractive()){
   try{
    String t=new java.text.SimpleDateFormat(DateFormat.is24HourFormat(c)?"HH:mm":"h:mm",Locale.getDefault()).format(new Date());
    SharedPreferences theme=c.getSharedPreferences("sliver",0);
    int raw=theme.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),surface=theme.getInt(SliverTheme.SURFACE_KEY,0),
     finish=theme.getInt(SliverTheme.COVER_KEY,0), opacity=theme.getInt(SliverTheme.OPACITY_KEY,100);
    int accent=SliverTheme.coverAccent(raw,surface,finish,opacity);
    int fg=SliverTheme.whiteClock(surface)||SliverTheme.lightCover(surface,finish,opacity)||theme.getBoolean(SliverTheme.TINT_KEY,false)
     ?SliverTheme.clockAccent(accent,surface,finish,opacity):0xfffff9ff;
    Bitmap b=glyphs(c.getResources(),t,style,fg);
    v.setImageViewBitmap(R.id.widget_pixel_time,b);
    v.setContentDescription(R.id.widget_pixel_time,t);
    show=true;
   }catch(RuntimeException ignored){}
  }
  if(!show)v.setImageViewResource(R.id.widget_pixel_time,0);
  v.setViewVisibility(R.id.widget_pixel_time,show?View.VISIBLE:View.GONE);
  // INVISIBLE preserves the host's original layout dimensions.
  v.setViewVisibility(R.id.widget_clock,show?View.INVISIBLE:View.VISIBLE);
 }
 private static Bitmap glyphs(Resources res,String time,int style,int color){
  boolean dots=style==CoverClockStyle.POCKET_LCD;
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
  Typeface face=res.getFont(dots?R.font.sliver_doto:R.font.sliver_silkscreen);
  if(dots)face=Typeface.create(face,800,false);
  paint.setTypeface(face);paint.setTextSize(90);paint.setColor(color);
  Paint.FontMetrics metrics=paint.getFontMetrics();
  int width=(int)Math.ceil(paint.measureText(time))+4,height=(int)Math.ceil(metrics.descent-metrics.ascent)+2;
  Bitmap result=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  new Canvas(result).drawText(time,2,1-metrics.ascent,paint);
  return result;
 }
}
