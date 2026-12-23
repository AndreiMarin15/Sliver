package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.calendar.CoverEvent;
import me.arc.sliver.calendar.CoverEventActions;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;
import me.arc.sliver.widget.WidgetStatus;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.Dialog;
import android.app.KeyguardManager;
import android.content.ContentUris;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Events;
import android.provider.CalendarContract.Instances;
import android.text.format.DateFormat;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Private, offline utilities rendered by Sliver rather than a system app. */
public final class CoverTools extends Activity {
 static final String EXTRA_CALENDAR="calendar";
 static final String EXTRA_EVENT_ID="cover_event_id",EXTRA_EVENT_START="cover_event_begin";
 private static final int AGENDA=0, MONTH=1, STOPWATCH=2;
 private static final int INK=0xffeef3fa, DIM=0xffaebbd1, BUTTON_INK=0xff152132;
 private static final Locale FORMAT=Locale.ROOT;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private ExecutorService calendarWorker;
 private int request, detailRequest, accent, surface;
 private int mode, entryMode;
 private boolean running, visible;
 private long started, accumulated;
 private LocalDate selected;
 private TextView battery, elapsed, start;
 private LinearLayout summary;
 private Dialog activeEvent;
 private ScrollView scroll;
 private LinearLayout content;
 private final Runnable tick=new Runnable(){public void run(){
  updateStopwatch();
  if(mode==STOPWATCH&&visible&&running)handler.postDelayed(this,50);
 }};

 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  entryMode=getIntent().getBooleanExtra(EXTRA_CALENDAR,false)?MONTH:AGENDA;
  mode=entryMode;
  SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  surface=SliverTheme.surface(prefs.getInt(SliverTheme.SURFACE_KEY,0));
  accent=SliverTheme.readable(prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER));
  if(saved!=null){
   accumulated=saved.getLong("sliver_elapsed");
   started=saved.getLong("sliver_started");
   running=saved.getBoolean("sliver_running");
   mode=saved.getInt("sliver_cmode",entryMode);
  }
  selected=saved!=null&&saved.containsKey("sliver_day")?LocalDate.ofEpochDay(saved.getLong("sliver_day")):LocalDate.now();
  getWindow().setStatusBarColor(SliverTheme.background(surface));
  getWindow().setNavigationBarColor(SliverTheme.background(surface));
  scroll=new ScrollView(this);
  scroll.setFillViewport(true);
  scroll.setBackgroundColor(SliverTheme.background(surface));
  scroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){
   @Override public WindowInsets onApplyWindowInsets(View v,WindowInsets wi){
    if(Build.VERSION.SDK_INT>=30){
     Insets i=wi.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
     v.setPadding(i.left,i.top,i.right,i.bottom);
    }else v.setPadding(wi.getSystemWindowInsetLeft(),wi.getSystemWindowInsetTop(),
     wi.getSystemWindowInsetRight(),wi.getSystemWindowInsetBottom());
    return wi;
   }
  });
  content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(dp(14),dp(7),dp(14),dp(10));
  scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
  setContentView(scroll);
  if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
   android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,new android.window.OnBackInvokedCallback(){
    public void onBackInvoked(){goBack();}
   });
  renderMode();SliverMotion.page(content,true);resetWidget();
 }

 @Override protected void onNewIntent(Intent intent){
  super.onNewIntent(intent);setIntent(intent);
  if(activeEvent!=null){activeEvent.dismiss();activeEvent=null;}
  detailRequest++;
  entryMode=intent.getBooleanExtra(EXTRA_CALENDAR,false)?MONTH:AGENDA;
  if(entryMode==MONTH)selected=LocalDate.now();
  openMode(entryMode);resetWidget();if(visible)openBadgeEvent();
 }
 @Override public void onBackPressed(){goBack();}
 private void goBack(){if(mode==entryMode){finish();return;}openMode(entryMode);}
 private void openMode(int next){
  int previous=mode;
  mode=next;renderMode();scroll.scrollTo(0,0);
  if(visible&&next!=previous)SliverMotion.page(content,next!=entryMode);
 }
 private void renderMode(){
  request++;handler.removeCallbacks(tick);
  battery=null;elapsed=null;start=null;summary=null;content.removeAllViews();
  if(mode==MONTH)showCalendar();
  else if(mode==STOPWATCH){showClock();if(visible){refreshBattery();tick.run();}}
  else showAgenda();
 }
 private void resetWidget(){
  int id=getIntent().getIntExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,-1);
  if(id>0)CoverWidget.scrollToFavorites(this,id);
 }

 @Override protected void onResume(){
  super.onResume();visible=true;
  if(mode!=STOPWATCH){if(summary!=null)loadEvents(mode==AGENDA);openBadgeEvent();return;}
  refreshBattery();handler.removeCallbacks(tick);tick.run();
 }
 @Override protected void onPause(){
  visible=false;request++;detailRequest++;handler.removeCallbacks(tick);
  if(activeEvent!=null){PopupStyle.dismissImmediately(activeEvent);activeEvent=null;}
  if(summary!=null)summary.removeAllViews();
  super.onPause();
 }
 @Override protected void onDestroy(){request++;if(calendarWorker!=null)calendarWorker.shutdownNow();super.onDestroy();}
 @Override protected void onSaveInstanceState(Bundle out){
  super.onSaveInstanceState(out);out.putLong("sliver_elapsed",accumulated);
  out.putLong("sliver_started",started);out.putBoolean("sliver_running",running);
  out.putLong("sliver_day",selected.toEpochDay());out.putInt("sliver_cmode",mode);
 }

 private int dp(float v){return Math.round(getResources().getDisplayMetrics().density*v);}
 private GradientDrawable fill(int color,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
 }
 private TextView label(String value,int size,int color){
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
  t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);return t;
 }
 private TextView button(String value,String description,Runnable action){
  final TextView t=label(value,14,accent);
  t.setContentDescription(description);t.setGravity(Gravity.CENTER);t.setPadding(dp(7),0,dp(7),0);
  t.setBackground(fill(SliverTheme.card(surface),12));t.setFocusable(true);
  SliverPress.control(t,false,new View.OnClickListener(){public void onClick(View v){action.run();}});
  return t;
 }
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private void weighted(LinearLayout row,View view,int height,int gap){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(height),1);p.setMarginEnd(dp(gap));row.addView(view,p);
 }
 private void spacer(int n){content.addView(new View(this),new LinearLayout.LayoutParams(-1,dp(n)));}
 private void header(String title){
  LinearLayout top=row();
  SliverGlyph nav=new SliverGlyph(this,mode==entryMode?SliverGlyph.CLOSE:SliverGlyph.BACK,accent);
  nav.circle(SliverTheme.card(surface),0x24ffffff);
  nav.action(mode==entryMode?"Close "+title:"Back to agenda",new Runnable(){public void run(){goBack();}});
  top.addView(nav,new LinearLayout.LayoutParams(dp(48),dp(48)));
  TextView h=label(title,17,INK);h.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));h.setAccessibilityHeading(true);
  h.setPadding(dp(10),0,0,0);top.addView(h,new LinearLayout.LayoutParams(0,dp(44),1));
  if(mode==MONTH)top.addView(button("Today","Go to today",new Runnable(){public void run(){setDay(LocalDate.now());}}),
   new LinearLayout.LayoutParams(dp(64),dp(44)));
  content.addView(top,new LinearLayout.LayoutParams(-1,dp(48)));
 }
 private TextClock clock(String twelve,String twentyFour,int size,int color){
  TextClock t=new TextClock(this);t.setFormat12Hour(twelve);t.setFormat24Hour(twentyFour);t.setTextSize(size);
  t.setTextColor(color);t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
  t.setMaxLines(1);return t;
 }
 private void showClock(){
  header("Stopwatch");spacer(10);
  TextClock now=clock("h:mm:ss a","HH:mm:ss",47,INK);
  now.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
  now.setAutoSizeTextTypeUniformWithConfiguration(30,47,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  content.addView(now,new LinearLayout.LayoutParams(-1,dp(61)));
  TextClock date=clock("EEEE, MMMM d","EEEE, MMMM d",14,accent);
  content.addView(date,new LinearLayout.LayoutParams(-1,dp(26)));
  if(CoverWidget.batteryMode(this)!=2){
   battery=button("","Battery",new Runnable(){public void run(){refreshBattery();}});
   content.addView(battery,new LinearLayout.LayoutParams(-2,dp(40)));
  }
  spacer(16);
  TextView cap=label("STOPWATCH",12,accent);cap.setLetterSpacing(.12f);
  content.addView(cap,new LinearLayout.LayoutParams(-1,dp(22)));
  elapsed=label("",34,INK);elapsed.setSingleLine(true);
  elapsed.setAutoSizeTextTypeUniformWithConfiguration(24,34,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  elapsed.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
  content.addView(elapsed,new LinearLayout.LayoutParams(-1,dp(48)));
  LinearLayout controls=row();
  start=button("Start","Start stopwatch",new Runnable(){public void run(){
   long now=SystemClock.elapsedRealtime();
   if(running){accumulated+=Math.max(0,now-started);running=false;}
   else{started=now;running=true;}
   updateStart();handler.removeCallbacks(tick);tick.run();
  }});
  start.setTextColor(BUTTON_INK);start.setBackground(fill(accent,12));
  weighted(controls,start,44,8);
  weighted(controls,button("Reset","Reset stopwatch",new Runnable(){public void run(){
   accumulated=0;started=SystemClock.elapsedRealtime();running=false;updateStart();
   handler.removeCallbacks(tick);updateStopwatch();
  }}),44,0);
  content.addView(controls,new LinearLayout.LayoutParams(-1,dp(44)));
  updateStart();updateStopwatch();
 }
 private void refreshBattery(){
  if(battery==null)return;
  BatteryDisplay b=WidgetStatus.battery(this);battery.setText(b.text(true));battery.setContentDescription(b.description(true));
 }
 private void updateStart(){
  if(start==null)return;
  String s=running?"Pause":accumulated==0?"Start":"Resume";
  start.setText(s);start.setContentDescription(s+" stopwatch");
 }
 private void updateStopwatch(){
  if(elapsed==null)return;
  long t=accumulated+(running?Math.max(0,SystemClock.elapsedRealtime()-started):0),sec=t/1000;
  elapsed.setText(sec<3600?String.format(FORMAT,"%02d:%02d.%02d",sec/60,sec%60,t/10%100):
   String.format(FORMAT,"%d:%02d:%02d.%02d",sec/3600,sec/60%60,sec%60,t/10%100));
 }

 private void showAgenda(){
  header("Agenda");spacer(8);
  TextClock now=clock("h:mm a","HH:mm",42,INK);
  now.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
  now.setAutoSizeTextTypeUniformWithConfiguration(24,42,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  content.addView(now,new LinearLayout.LayoutParams(-1,dp(51)));
  TextClock date=clock("EEEE, MMMM d","EEEE, MMMM d",14,accent);
  content.addView(date,new LinearLayout.LayoutParams(-1,dp(24)));
  spacer(5);
  LinearLayout shortcuts=row();
  weighted(shortcuts,button("Month","Open month calendar",new Runnable(){public void run(){selected=LocalDate.now();openMode(MONTH);}}),44,8);
  weighted(shortcuts,button("Stopwatch","Open stopwatch",new Runnable(){public void run(){openMode(STOPWATCH);}}),44,0);
  content.addView(shortcuts,new LinearLayout.LayoutParams(-1,dp(44)));
  spacer(9);
  addSummary();
  if(visible)loadEvents(true);
 }
 private void setDay(LocalDate date){selected=date;showCalendar();scroll.scrollTo(0,0);}
 private void showCalendar(){
  content.removeAllViews();header("Calendar");spacer(4);
  final Locale locale=Locale.getDefault();
  LocalDate today=LocalDate.now();
  YearMonth month=YearMonth.from(selected);
  LinearLayout header=row();
  header.addView(button("‹","Previous month",new Runnable(){public void run(){setDay(selected.minusMonths(1));}}),
   new LinearLayout.LayoutParams(dp(44),dp(44)));
  TextView monthName=label(month.format(DateTimeFormatter.ofPattern("LLLL yyyy",locale)),21,INK);
  monthName.setGravity(Gravity.CENTER);monthName.setSingleLine(true);monthName.setAutoSizeTextTypeUniformWithConfiguration(13,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  header.addView(monthName,new LinearLayout.LayoutParams(0,dp(44),1));
  header.addView(button("›","Next month",new Runnable(){public void run(){setDay(selected.plusMonths(1));}}),
   new LinearLayout.LayoutParams(dp(44),dp(44)));
  content.addView(header,new LinearLayout.LayoutParams(-1,dp(44)));
  DayOfWeek first=WeekFields.of(locale).getFirstDayOfWeek();
  LinearLayout weekdays=row();
  for(int i=0;i<7;i++){
   DayOfWeek day=first.plus(i);
   TextView v=label(day.getDisplayName(TextStyle.NARROW_STANDALONE,locale),12,DIM);v.setGravity(Gravity.CENTER);
   v.setContentDescription(day.getDisplayName(TextStyle.FULL,locale));weighted(weekdays,v,24,0);
  }
  content.addView(weekdays,new LinearLayout.LayoutParams(-1,dp(24)));
  int offset=(month.atDay(1).getDayOfWeek().getValue()-first.getValue()+7)%7;
  for(int i=0;i<(offset+month.lengthOfMonth()+6)/7;i++){
   LinearLayout week=row();
   for(int j=0;j<7;j++){
    int n=i*7+j+1-offset;
    if(n<1||n>month.lengthOfMonth()){weighted(week,new View(this),39,2);continue;}
    final LocalDate day=month.atDay(n);
    boolean match=day.equals(selected),current=day.equals(today);
    TextView v=button(String.format(locale,"%d",n),day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d",locale))+
     (current?", today":"")+(match?", selected":""),new Runnable(){public void run(){setDay(day);}});
    v.setTextColor(match?BUTTON_INK:current?accent:INK);
    v.setBackground(fill(match?accent:current?SliverTheme.card(surface):0x00000000,10));
    v.setSelected(match);weighted(week,v,39,2);
   }
   content.addView(week,new LinearLayout.LayoutParams(-1,dp(40)));
  }
  spacer(8);
  TextView dayLabel=label(selected.format(DateTimeFormatter.ofPattern("EEEE, MMMM d",locale)),14,accent);
  content.addView(dayLabel,new LinearLayout.LayoutParams(-1,dp(23)));
  addSummary();
  if(visible)loadEvents(false);
 }
 private void addSummary(){
  summary=new LinearLayout(this);summary.setOrientation(LinearLayout.VERTICAL);
  content.addView(summary,new LinearLayout.LayoutParams(-1,-2));
 }
 private void note(String text){
  TextView t=label(text,13,DIM);t.setPadding(0,dp(5),0,dp(9));
  summary.addView(t,new LinearLayout.LayoutParams(-1,-2));
 }
 private void eventHeading(String text){
  TextView t=label(text,13,accent);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
  t.setAccessibilityHeading(true);t.setPadding(0,dp(10),0,dp(5));
  summary.addView(t,new LinearLayout.LayoutParams(-1,-2));
 }
 private boolean unlocked(){
  KeyguardManager manager=getSystemService(KeyguardManager.class);
  return manager!=null&&!manager.isDeviceLocked()&&!manager.isKeyguardLocked();
 }
 private DateTimeFormatter timeFormat(){
  return DateTimeFormatter.ofPattern(DateFormat.is24HourFormat(this)?"HH:mm":"h:mm a",Locale.getDefault());
 }
 private void addEvent(final CoverEvent event,final boolean showTitle){
  String title=event.heading(showTitle),when=event.timeLine(ZoneId.systemDefault(),timeFormat());
  LinearLayout eventRow=row();
  eventRow.setPadding(dp(11),dp(8),dp(10),dp(8));eventRow.setMinimumHeight(dp(52));
  eventRow.setBackground(fill(SliverTheme.card(surface),12));eventRow.setFocusable(true);
  android.util.TypedValue attr=new android.util.TypedValue();
  if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true))eventRow.setForeground(getDrawable(attr.resourceId));
  LinearLayout main=new LinearLayout(this);main.setOrientation(LinearLayout.VERTICAL);
  TextView heading=label(title,15,INK);heading.setMaxLines(2);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
  TextView time=label(when,12,DIM);time.setPadding(0,dp(4),0,0);
  main.addView(heading);main.addView(time);eventRow.addView(main,new LinearLayout.LayoutParams(0,-2,1));
  TextView arrow=label("›",22,accent);arrow.setPadding(dp(8),0,0,0);eventRow.addView(arrow);
  main.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  eventRow.setContentDescription(title+", "+when+(event.id>0&&unlocked()?". Open in Calendar.":". View details."));
  eventRow.setOnClickListener(new View.OnClickListener(){public void onClick(View v){openEvent(event);}});
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);
  summary.addView(eventRow,p);
 }
 private void openEvent(CoverEvent event){
  if(!visible||!WidgetStatus.agendaEnabled(this)||isFinishing())return;
  if(activeEvent!=null)activeEvent.dismiss();
  final boolean unlockedHere=unlocked();
  Display display=Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
  boolean cover=display!=null&&display.getDisplayId()!=Display.DEFAULT_DISPLAY;
  if(unlockedHere&&launchCalendarEvent(event,display))return;
  Locale locale=Locale.getDefault();
  String explanation=!unlockedHere?"Unlock your phone to open this event in Calendar.":
   cover?"Calendar can’t open this event on the cover screen.":"Calendar couldn’t open this event.";
  String details=event.detail(ZoneId.systemDefault(),DateTimeFormatter.ofPattern("EEE, MMM d, yyyy",locale),timeFormat());
  showEventFallback(event.heading(unlockedHere),explanation,details);
 }
 private void openBadgeEvent(){
  final long id=getIntent().getLongExtra(EXTRA_EVENT_ID,-1);
  final long begin=getIntent().getLongExtra(EXTRA_EVENT_START,0);
  if(id<=0||begin<=0)return;
  getIntent().removeExtra(EXTRA_EVENT_ID);getIntent().removeExtra(EXTRA_EVENT_START);
  if(!WidgetStatus.agendaEnabled(this))return;
  if(calendarWorker==null)calendarWorker=Executors.newSingleThreadExecutor();
  final int requestId=++detailRequest;
  final boolean titleAllowed=unlocked();
  final boolean includeActions=titleAllowed&&eventActionsEnabled();
  calendarWorker.execute(new Runnable(){public void run(){
   final CoverEvent event=readBadgeEvent(id,begin,titleAllowed);
   final CoverEventActions actions=event!=null&&includeActions?readBadgeActions(id,begin):null;
   handler.post(new Runnable(){public void run(){
    if(requestId!=detailRequest||!visible||isFinishing()||isDestroyed()||!WidgetStatus.agendaEnabled(CoverTools.this))return;
    if(event==null){SliverPanel.banner(CoverTools.this,"This event is no longer available.");return;}
    String when=event.detail(ZoneId.systemDefault(),DateTimeFormatter.ofPattern("EEE, MMM d, yyyy",Locale.getDefault()),timeFormat());
    boolean reveal=titleAllowed&&unlocked();
    showEventPanel(event.heading(reveal),when,reveal?event:null,reveal&&eventActionsEnabled()?actions:null);
   }});
  }});
 }
 private CoverEvent readBadgeEvent(long id,long begin,boolean includeTitle){
  Uri.Builder u=Instances.CONTENT_URI.buildUpon();
  ContentUris.appendId(u,begin);ContentUris.appendId(u,begin+60000);
  String[] projection=includeTitle?new String[]{Instances.END,Instances.ALL_DAY,Instances.TITLE}:new String[]{Instances.END,Instances.ALL_DAY};
  try(Cursor row=getContentResolver().query(u.build(),projection,
    Instances.EVENT_ID+"=? AND "+Instances.BEGIN+"=? AND "+Instances.VISIBLE+"=1",
    new String[]{Long.toString(id),Long.toString(begin)},null)){
   if(row!=null&&row.moveToFirst())return new CoverEvent(id,begin,row.getLong(0),row.getInt(1)!=0,includeTitle?row.getString(2):null);
  }catch(RuntimeException ignored){}
  return null;
 }
 private boolean eventActionsEnabled(){
  return getSharedPreferences("sliver",MODE_PRIVATE).getBoolean(CoverEventActions.PREF,false);
 }
 private CoverEventActions readBadgeActions(long id,long begin){
  Uri.Builder window=Instances.CONTENT_URI.buildUpon();
  ContentUris.appendId(window,begin);ContentUris.appendId(window,begin+60000);
  try(Cursor row=getContentResolver().query(window.build(),new String[]{Events.EVENT_LOCATION,Events.DESCRIPTION},
    Instances.EVENT_ID+"=? AND "+Instances.BEGIN+"=? AND "+Instances.VISIBLE+"=1",
    new String[]{Long.toString(id),Long.toString(begin)},null)){
   if(row!=null&&row.moveToFirst())return new CoverEventActions(row.getString(0),row.getString(1));
  }catch(RuntimeException ignored){}
  return null;
 }
 private boolean launchCoverAction(Uri destination){
  if(!visible||!unlocked()||!eventActionsEnabled()||!WidgetStatus.agendaEnabled(this))return false;
  Intent intent=new Intent(Intent.ACTION_VIEW,destination);
  try{
   Display display=Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
   if(display==null)return false;
   int id=display.getDisplayId();
   if(id==Display.DEFAULT_DISPLAY){startActivity(intent);return true;}
   ActivityManager manager=getSystemService(ActivityManager.class);
   if(!getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)
     ||manager==null||!manager.isActivityStartAllowedOnDisplay(this,id,intent))return false;
   ActivityOptions opts=ActivityOptions.makeBasic();opts.setLaunchDisplayId(id);
   startActivity(intent,opts.toBundle());return true;
  }catch(RuntimeException unsupported){return false;}
 }
 private void showEventFallback(String title,String why,String details){showEventPanel(title,why+"\n\n"+details,null,null);}
 private void showEventPanel(String title,String details,final CoverEvent calendarEvent,final CoverEventActions actions){
  if(activeEvent!=null)activeEvent.dismiss();
  final Dialog custom=new Dialog(this);
  final PopupStyle style=new PopupStyle(this);
  style.prepare(custom,true,true,true);
  LinearLayout panel=style.frame("Event details");
  final Runnable dismiss=new Runnable(){public void run(){custom.dismiss();}};
  style.grip(panel,dismiss);
  LinearLayout header=row();header.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout summary=new LinearLayout(this);summary.setOrientation(LinearLayout.VERTICAL);
  summary.addView(style.eyebrow("CALENDAR"));
  summary.addView(style.title(title,22));
  header.addView(summary,new LinearLayout.LayoutParams(0,-2,1));
  header.addView(style.close(dismiss),new LinearLayout.LayoutParams(dp(44),dp(44)));
  panel.addView(header,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout facts=new LinearLayout(this);facts.setOrientation(LinearLayout.VERTICAL);
  TextView eventTime=style.text(details,14,style.ink);eventTime.setLineSpacing(dp(3),1);
  eventTime.setPadding(dp(12),dp(9),dp(12),dp(9));eventTime.setBackground(style.fill(style.raised,12));
  facts.addView(eventTime,new LinearLayout.LayoutParams(-1,-2));
  if(actions!=null&&!actions.location.isEmpty()){
   LinearLayout location=new LinearLayout(this);location.setOrientation(LinearLayout.VERTICAL);
   location.setPadding(dp(12),dp(8),dp(12),dp(8));location.setBackground(style.fill(style.raised,12));
   location.addView(style.eyebrow("LOCATION"));location.addView(style.text(actions.location,14,style.ink));
   LinearLayout.LayoutParams bounds=new LinearLayout.LayoutParams(-1,-2);bounds.topMargin=dp(6);facts.addView(location,bounds);
  }
  ScrollView available=style.scroll(calendarEvent==null?132:186);
  available.addView(facts,new ScrollView.LayoutParams(-1,-2));
  LinearLayout.LayoutParams detailsSlot=new LinearLayout.LayoutParams(-1,-2);detailsSlot.topMargin=dp(8);detailsSlot.bottomMargin=dp(9);
  panel.addView(available,detailsSlot);
  if(actions!=null&&(actions.meeting!=null||!actions.location.isEmpty())){
   final TextView feedback=style.text("",12,style.muted);feedback.setVisibility(View.GONE);
   feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   feedback.setPadding(0,dp(4),0,dp(8));panel.addView(feedback,new LinearLayout.LayoutParams(-1,-2));
   LinearLayout shortcuts=row();
   if(actions.meeting!=null)weighted(shortcuts,style.button("Join meeting",true,new Runnable(){public void run(){
    if(launchCoverAction(Uri.parse(actions.meeting)))custom.dismiss();
    else{boolean reveal=feedback.getVisibility()!=View.VISIBLE;feedback.setText("The meeting can’t open here. Unfold to try again.");feedback.setVisibility(View.VISIBLE);if(reveal)SliverMotion.content(feedback);}
   }}),44,actions.location.isEmpty()?0:7);
   if(!actions.location.isEmpty())weighted(shortcuts,style.button("Directions",actions.meeting==null,new Runnable(){public void run(){
    if(launchCoverAction(Uri.parse("geo:0,0?q="+Uri.encode(actions.location))))custom.dismiss();
    else{boolean reveal=feedback.getVisibility()!=View.VISIBLE;feedback.setText("Directions can’t open here. Unfold to try again.");feedback.setVisibility(View.VISIBLE);if(reveal)SliverMotion.content(feedback);}
   }}),44,0);
   LinearLayout.LayoutParams slot=new LinearLayout.LayoutParams(-1,dp(44));slot.bottomMargin=dp(7);
   panel.addView(shortcuts,slot);
  }
  if(calendarEvent!=null){
   TextView nativeButton=style.button("Open in Calendar",actions==null||(actions.meeting==null&&actions.location.isEmpty()),new Runnable(){public void run(){
    if(!unlocked()||!WidgetStatus.agendaEnabled(CoverTools.this))return;
    Display display=Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
    if(launchCalendarEvent(calendarEvent,display))custom.dismiss();
    else{
     String when=calendarEvent.detail(ZoneId.systemDefault(),DateTimeFormatter.ofPattern("EEE, MMM d, yyyy",Locale.getDefault()),timeFormat());
     showEventPanel(calendarEvent.heading(true),"Calendar can’t open this event here.\n\n"+when,null,actions);
    }
   }});
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(44));p.bottomMargin=dp(7);
   panel.addView(nativeButton,p);
  }
  custom.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){
   public void onDismiss(android.content.DialogInterface dialog){if(activeEvent==custom)activeEvent=null;}
  });
  activeEvent=custom;style.present(custom,panel,true);
  panel.requestFocus();
 }
 private boolean launchCalendarEvent(CoverEvent event,Display display){
  if(event.id<=0||display==null)return false;
  Intent intent=new Intent(Intent.ACTION_VIEW,ContentUris.withAppendedId(Events.CONTENT_URI,event.id))
   .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,event.begin)
   .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,event.end)
   .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY,event.allDay);
  try{
   int displayId=display.getDisplayId();
   if(displayId==Display.DEFAULT_DISPLAY){startActivity(intent);return true;}
   ActivityManager manager=getSystemService(ActivityManager.class);
   if(!getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)||
     manager==null||!manager.isActivityStartAllowedOnDisplay(this,displayId,intent))return false;
   ActivityOptions options=ActivityOptions.makeBasic();options.setLaunchDisplayId(displayId);
   startActivity(intent,options.toBundle());return true;
  }catch(RuntimeException unsupported){return false;}
 }
 private static final class EventResult {
  final ArrayList<ArrayList<CoverEvent>> days=new ArrayList<>();
  final int[] counts;
  boolean unavailable;
  EventResult(int count){counts=new int[count];for(int i=0;i<count;i++)days.add(new ArrayList<CoverEvent>());}
 }
 private void loadEvents(final boolean upcoming){
  final int id=++request;
  summary.removeAllViews();
  if(!WidgetStatus.agendaEnabled(this)){note("Turn on Next event in Sliver settings to see events here.");return;}
  if(calendarWorker==null)calendarWorker=Executors.newSingleThreadExecutor();
  final LocalDate first=upcoming?LocalDate.now():selected;
  final boolean titles=unlocked();
  note("Loading events…");
  calendarWorker.execute(new Runnable(){public void run(){
   final EventResult result=readEvents(first,upcoming,titles);
   handler.post(new Runnable(){public void run(){
    if(id==request&&visible&&!isFinishing()&&!isDestroyed()&&summary!=null)
     showEvents(first,upcoming,result,titles&&unlocked());
   }});
  }});
 }
 private void showEvents(LocalDate first,boolean upcoming,EventResult result,boolean titles){
  summary.removeAllViews();
  if(!WidgetStatus.agendaEnabled(this)){note("Turn on Next event to see events here.");return;}
  if(result.unavailable){note("Calendar is unavailable.");return;}
  boolean moreDays=false;
  for(int i=0;i<result.days.size();i++){
   if(i>0&&result.counts[i]==0)continue;
   final LocalDate day=first.plusDays(i);
   if(upcoming){
    if(i==0)eventHeading("Today");
    else{
     if(!moreDays){eventHeading("Upcoming");moreDays=true;}
     eventHeading(day.format(DateTimeFormatter.ofPattern("EEE, MMM d",Locale.getDefault())));
    }
   }
   ArrayList<CoverEvent> events=result.days.get(i);
   if(events.isEmpty())note(upcoming?"No more events today.":"No events this day.");
   for(CoverEvent event:events)addEvent(event,titles);
   int more=result.counts[i]-events.size();
   if(more>0&&upcoming){
    summary.addView(button("Show "+more+" more","Show more events on "+day,new Runnable(){
     public void run(){selected=day;openMode(MONTH);}
    }),new LinearLayout.LayoutParams(-1,dp(44)));
   }else if(more>0)note("+"+more+" more events");
  }
  if(upcoming&&!moreDays){eventHeading("Upcoming");note("No events in the next 6 days.");}
 }
 private EventResult readEvents(LocalDate first,boolean upcoming,boolean titles){
  ZoneId zone=ZoneId.systemDefault();
  int count=upcoming?7:1,cap=upcoming?3:64;
  EventResult result=new EventResult(count);
  LocalDate limit=first.plusDays(count);
  long timeNow=System.currentTimeMillis(), localStart=first.atStartOfDay(zone).toInstant().toEpochMilli();
  long localEnd=limit.atStartOfDay(zone).toInstant().toEpochMilli();
  long utcStart=first.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
  long utcEnd=limit.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
  Uri.Builder u=Instances.CONTENT_URI.buildUpon();
  ContentUris.appendId(u,Math.min(localStart,utcStart));ContentUris.appendId(u,Math.max(localEnd,utcEnd));
  String start=Instances.BEGIN, end=Instances.END, allDay=Instances.ALL_DAY;
  String[] projection=titles?new String[]{start,end,allDay,Instances.TITLE,Instances.EVENT_ID}:new String[]{start,end,allDay};
  try(Cursor list=getContentResolver().query(u.build(),projection,Instances.VISIBLE+"=1",null,allDay+" DESC, "+start+" ASC")){
   if(list==null){result.unavailable=true;return result;}
   while(list.moveToNext()){
    long a=list.getLong(0),b=list.getLong(1);boolean all=list.getInt(2)!=0;
    if(upcoming&&(all?b<=utcStart:(b>a?b<=timeNow:a<timeNow)))continue;
    CoverEvent event=new CoverEvent(titles?list.getLong(4):-1,a,b,all,titles?list.getString(3):null);
    LocalDate begins=event.start(zone).toLocalDate();
    int slot=upcoming?(int)Math.max(0,begins.toEpochDay()-first.toEpochDay()):0;
    if(slot<0||slot>=count||!event.overlaps(first.plusDays(slot),zone))continue;
    if(++result.counts[slot]<=cap)result.days.get(slot).add(event);
   }
  }catch(RuntimeException error){result.unavailable=true;}
  return result;
 }
}
