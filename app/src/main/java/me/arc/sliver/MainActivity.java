package me.arc.sliver;

import me.arc.sliver.appearance.CoverLayoutArtwork;
import me.arc.sliver.appearance.CoverPanelOpacity;
import me.arc.sliver.appearance.CoverPopupEdge;
import me.arc.sliver.appearance.DesignEditions;
import me.arc.sliver.appearance.DirectCoverWallpapers;
import me.arc.sliver.appearance.PhoneEditions;
import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.ScrubBackdrop;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.appearance.ThemeLibrary;
import me.arc.sliver.appearance.ThemeSample;
import me.arc.sliver.appearance.WallpaperHalo;
import me.arc.sliver.appearance.WidgetWallpaper;
import me.arc.sliver.backup.BackupArchive;
import me.arc.sliver.backup.CoverProfiles;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.clock.ClockDayPhase;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.cover.CoverReturnTrace;
import me.arc.sliver.cover.DirectCoverReturn;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.favorites.CoverFavoriteActions;
import me.arc.sliver.favorites.FavoriteRecovery;
import me.arc.sliver.icons.AppIconOverrides;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.icons.IconOverrideFiles;
import me.arc.sliver.icons.IconPackRevision;
import me.arc.sliver.icons.InstalledIconPack;
import me.arc.sliver.icons.PhoneEditionIcons;
import me.arc.sliver.navigation.CoverCards;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.NavigationChoices;
import me.arc.sliver.navigation.NavigationRetirement;
import me.arc.sliver.navigation.ScrubPreferences;
import me.arc.sliver.navigation.ScrubStylePreview;
import me.arc.sliver.navigation.WidgetViewport;
import me.arc.sliver.nowbar.CoverBottomSlot;
import me.arc.sliver.settings.CoverHomeSettingsCopy;
import me.arc.sliver.settings.CoverPermissionNeeds;
import me.arc.sliver.settings.FirstRunGate;
import me.arc.sliver.settings.SettingsFind;
import me.arc.sliver.settings.SettingsPageMotion;
import me.arc.sliver.settings.SettingsRhythm;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.settings.SettingsViewport;
import me.arc.sliver.ui.CoverHaptics;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;
import me.arc.sliver.widget.WidgetStatus;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.ImageDecoder;
import android.widget.FrameLayout;
import android.widget.TextClock;
import java.io.File;
import java.io.FileOutputStream;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.view.WindowManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Display;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.Switch;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;

public class MainActivity extends Activity {
 private static final int INK=0xffeef3fa, DIM=0xffa0adbf, BG=0xff08090b, PANEL=0xff171c25;
 private final ArrayList<App> apps=new ArrayList<>();
 private final ArrayList<String> pins=new ArrayList<>();
 private LinearLayout content;
 private ScrollView scroll;
 private EditText search;
 private SharedPreferences prefs;
 private SystemIcons systemIcons;
 private int settingsScreen;
 private static final int SETTINGS_HOME=0, SETTINGS_APPS=1, SETTINGS_STYLE=2, SETTINGS_GLANCE=3, SETTINGS_MORE=4, SETTINGS_WIDGET=5, SETTINGS_LAYOUT=6, SETTINGS_FIND=7;
 private String settingsQuery="";
 private EditText inlineSettingsSearch;
 private boolean fromSettingsFind;
 private int settingsPage,settingsHomeY,pickerReturnY;
 private static final String[] COVER_MODES={"Continuous list","Letter cards","Favorites + Scrub","Scroll Cards","Tap Pages"};
 private ScrollView settingsScroll;
 private SettingsPageMotion settingsPages;
 private int settingsShellSurface,settingsShellAccent;
 private static final int BACKUP_EXPORT=76,BACKUP_IMPORT=77;
 private boolean backupBusy;
 private void openBackupPicker(boolean write){
  if(backupBusy)return;
  Intent picker=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
   .addCategory(Intent.CATEGORY_OPENABLE).setType(write?"application/zip":"*/*");
  if(write)picker.putExtra(Intent.EXTRA_TITLE,"Sliver-backup-"+java.time.LocalDate.now()+".zip");
  try{startActivityForResult(picker,write?BACKUP_EXPORT:BACKUP_IMPORT);}
  catch(RuntimeException unavailable){SliverPanel.banner(this,"Open Sliver unfolded to choose a file.");}
 }
 private boolean backupAlive(){return !isFinishing()&&!isDestroyed();}
 private void backupResult(final int code,final android.net.Uri uri){
  if(backupBusy)return;
  backupBusy=true;
  new Thread(new Runnable(){public void run(){
   BackupArchive.Data selected=null;boolean success=false;
   try{
    if(code==BACKUP_EXPORT)WidgetBackup.save(getApplicationContext(),uri);
    else selected=WidgetBackup.inspect(getApplicationContext(),uri);
    success=true;
   }catch(java.io.IOException|RuntimeException badFile){}
   final BackupArchive.Data backup=selected;final boolean ok=success;
   runOnUiThread(new Runnable(){public void run(){
    backupBusy=false;if(!backupAlive())return;
    if(!ok){SliverPanel.banner(MainActivity.this,code==BACKUP_EXPORT?
     "Couldn’t save the backup. Try another folder.":"Couldn’t read this Sliver backup. Nothing changed.");return;}
    if(code==BACKUP_EXPORT){SliverPanel.banner(MainActivity.this,"Backup saved to the folder you picked.");return;}
    SliverPanel.show(MainActivity.this,"Restore Sliver settings?",
     "This replaces your current Sliver settings, notes, favorites, and custom images. After reinstalling, grant any Android permissions you want and set up Direct Cover or the optional widget again.",
     false,new SliverPanel.Action("Cancel",false,null),new SliverPanel.Action("Restore",true,new Runnable(){public void run(){applyBackup(backup);}}));
   }});
  }},"Sliver backup file").start();
 }
 private void applyBackup(final BackupArchive.Data backup){
  if(backupBusy)return;backupBusy=true;
  new Thread(new Runnable(){public void run(){
   boolean success=false;
   try{WidgetBackup.restore(getApplicationContext(),backup);success=true;}
   catch(java.io.IOException|RuntimeException unavailable){}
   final boolean ok=success;
   runOnUiThread(new Runnable(){public void run(){
    backupBusy=false;
    if(ok)CoverWidget.refreshAll(MainActivity.this);
    if(!backupAlive())return;
    if(!ok){SliverPanel.banner(MainActivity.this,"Couldn’t restore the backup. Check storage and try again.");return;}
    setupWizard=null;
    pins.clear();
    String stored=prefs.getString("pins","");
    if(!stored.isEmpty())for(String key:stored.split("\n"))if(!pins.contains(key))pins.add(key);
    systemIcons=new SystemIcons(MainActivity.this);scan();
    settingsPage=SETTINGS_MORE;openSettings(0);
    SliverPanel.banner(MainActivity.this,"Sliver settings restored.");
   }});
  }},"Sliver apply backup").start();
 }
 private CoverSetupWizard setupWizard;
 private Bundle restoredSetup;
 private boolean setupChecked;


 private final LinkedHashMap<String,View> letterRows=new LinkedHashMap<>();
 private IndexFeedback indexFeedback;
 private int edge, gestureScrollStart, lastEdgeJump=-2;
 private boolean scrubbing;
 private float downX, downY;
 private final int[] scrollPosition=new int[2], feedbackPosition=new int[2];
 private FrameLayout frame;
 private Wall wall;
 private static final int PICK_WALLPAPER=70,PICK_COVER_PHOTO=71;
 private interface CoverPhotoResult{void accept(Bitmap bitmap);}
 private CoverPhotoResult coverPhotoResult;
 private static final String[] WALL_NAMES={"Midnight Arc","Soft Silver","Pure Black","Your photo","System wallpaper"};
 private int customizationReturnY;
 private Bitmap stagedWallpaper;
 private boolean savingWallpaper;
 private int wallpaperChoiceGeneration;
 private static final class App {
  final String label, key, bucket;
  final ResolveInfo info;
  App(String label, ResolveInfo info) {
   this.label=label;
   this.info=info;
   key=new ComponentName(info.activityInfo.packageName,info.activityInfo.name).flattenToString();
   String s=normalize(label).toUpperCase(Locale.ROOT);
   bucket=s.length()>0&&s.charAt(0)>='A'&&s.charAt(0)<='Z'?s.substring(0,1):"#";
  }
 }
 private static String normalize(String s) {return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}+","").trim().toLowerCase(Locale.ROOT);}
 private int themeSurface(){return SliverTheme.surface(prefs.getInt(SliverTheme.SURFACE_KEY,0));}
 private int accentColor(){return SliverTheme.readable(prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER));}
 private int dp(float x){return Math.round(getResources().getDisplayMetrics().density*x);}
 private GradientDrawable shade(int color,int r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;}
 private TextView label(String s,int sp,int color){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(sp);t.setGravity(Gravity.CENTER_VERTICAL);SliverFonts.apply(t,400);return t;}
 private void touchFeedback(View v){TypedValue a=new TypedValue();if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,a,true))v.setForeground(getDrawable(a.resourceId));}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  NavigationRetirement.apply(this);
  prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  String stored=prefs.getString("pins","");
  if(!stored.isEmpty())for(String s:stored.split("\\n"))if(!pins.contains(s))pins.add(s);
  settingsScreen=1;
  if(state!=null)restoredSetup=state.getBundle("cover_setup_draft");
 }
 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  if(setupWizard!=null)state.putBundle("cover_setup_draft",setupWizard.draft());
 }
 private boolean beginCoverSetup(){
  if(setupWizard!=null)return true;
  if(setupChecked||getClass()!=MainActivity.class)return false;
  setupChecked=true;
  if(restoredSetup!=null&&restoredSetup.getBoolean("preview")){
   setupWizard=new CoverSetupWizard(restoredSetup,true);restoredSetup=null;
   setupWizard.render();return true;
  }
  boolean hasChoices=prefs.contains("pins")||prefs.contains(SliverTheme.ACCENT_KEY)||
   prefs.contains(CoverWidget.CLOCK_SKIN)||prefs.contains("drawer_labels")||
   prefs.contains(CoverCards.ENABLED)||prefs.contains(CoverCards.LIST_SCRUB)||prefs.contains(TapPages.ENABLED);
  try{
   android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
   if(!FirstRunGate.shouldOffer(prefs.getBoolean(FirstRunGate.COMPLETE,false),hasChoices,info.firstInstallTime,info.lastUpdateTime))
    return false;
  }catch(android.content.pm.PackageManager.NameNotFoundException unavailable){return false;}
  setupWizard=new CoverSetupWizard(restoredSetup,false);restoredSetup=null;
  setupWizard.render();return true;
 }
 private void layout(){
  frame=new FrameLayout(this);frame.setBackgroundColor(BG);
  wall=new Wall();frame.addView(wall,new FrameLayout.LayoutParams(-1,-1));applyWallpaperMode();
  LinearLayout base=new LinearLayout(this);base.setOrientation(LinearLayout.VERTICAL);
  frame.addView(base,new FrameLayout.LayoutParams(-1,-1));
  indexFeedback=new IndexFeedback();
  frame.addView(indexFeedback,new FrameLayout.LayoutParams(-1,-1));
  base.setPadding(dp(9),dp(2),dp(9),dp(4));
  LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
  View space=new View(this);head.addView(space,new LinearLayout.LayoutParams(0,dp(36),1));
  TextView magnify=action("⌕","Search apps");
  magnify.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){toggleSearch();}});
  head.addView(magnify,new LinearLayout.LayoutParams(dp(40),dp(36)));
  TextView options=action("⋯","Launcher options");
  options.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){options();}});
  head.addView(options,new LinearLayout.LayoutParams(dp(40),dp(36)));
  base.addView(head);
  search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setHint("Find an app");search.setContentDescription("Find an app");search.setTextColor(INK);search.setHintTextColor(DIM);search.setBackground(shade(PANEL,12));search.setPadding(dp(11),0,dp(11),0);
  search.setVisibility(View.GONE);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int co,int af){}public void onTextChanged(CharSequence s,int st,int be,int co){render(true);}public void afterTextChanged(Editable s){}});
  base.addView(search,new LinearLayout.LayoutParams(-1,dp(38)));
  LinearLayout body=new LinearLayout(this);
  scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
  content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(1),0,dp(1),dp(6));scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
  body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  base.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  setContentView(frame);render(true);
 }
 private TextView action(String s,String desc){TextView t=label(s,23,accentColor());t.setGravity(Gravity.CENTER);t.setContentDescription(desc);touchFeedback(t);return t;}
 private boolean coverNavigationPublishAfterStop;
 private boolean coverSettingsEntry(){
  if(!(this instanceof WidgetSettings))return false;
  if(getIntent().getBooleanExtra(WidgetSettings.FROM_COVER,false))return true;
  android.view.Display display=android.os.Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
  return display!=null&&display.getDisplayId()!=android.view.Display.DEFAULT_DISPLAY;
 }
 @Override protected void onStop(){
  super.onStop();
  if(this instanceof WidgetSettings)
   CoverReturnTrace.note(this,coverSettingsEntry()?(isFinishing()?"Cover Settings closed":"Cover Settings paused"):"Settings closed outside cover route");
  if(isFinishing()&&coverSettingsEntry()){
   coverNavigationPublishAfterStop=false;
   if(getIntent().getBooleanExtra(WidgetSettings.RETURN_ARMED,false))CoverWidget.publishNavigationAfterSettings(this);
   else CoverWidget.resetAfterCoverSettings(this);
  }else if(coverNavigationPublishAfterStop){
   coverNavigationPublishAfterStop=false;
   CoverWidget.publishNavigationAfterSettings(this);
  }
 }
 @Override public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);
  if(focused&&getClass()==MainActivity.class)DirectCoverStartup.resumeUpgrade(this);
 }
 @Override public void onResume(){
  super.onResume();
  if(getClass()==MainActivity.class)DirectCoverStartup.resumeUpgrade(this);
  // The cover search sheet can edit Favorites while Settings is paused.
  pins.clear();pins.addAll(CoverFavoriteActions.read(prefs.getString("pins","")));
  systemIcons=new SystemIcons(this);scan();
  if(getClass()==WidgetSettings.class&&getIntent().getBooleanExtra(WidgetSettings.PICK_FAVORITES,false)){
   getIntent().removeExtra(WidgetSettings.PICK_FAVORITES);
   settingsPage=SETTINGS_APPS;favoritesSettings();refreshWidgetsAfterScan();return;
  }
  if(getClass()==WidgetSettings.class&&getIntent().hasExtra(WidgetSettings.PICK_APP_ICON)){
   String chosen=getIntent().getStringExtra(WidgetSettings.PICK_APP_ICON);getIntent().removeExtra(WidgetSettings.PICK_APP_ICON);
   if(chosen!=null)for(App app:apps)if(chosen.equals(app.key)){settingsPage=SETTINGS_STYLE;editAppIcon(app);return;}
  }
  if(getClass()==WidgetSettings.class&&getIntent().getBooleanExtra(WidgetSettings.PICK_CLOCK,false)){
   getIntent().removeExtra(WidgetSettings.PICK_CLOCK);
   settingsPage=SETTINGS_GLANCE;coverClockStyle();refreshWidgetsAfterScan();return;
  }
  if(beginCoverSetup())return;
  if(settingsScreen==1&&settingsScroll==null)openSettings(0);
  else if(settingsScreen==0)render(false);
  else if(settingsScreen==1&&(settingsPage==SETTINGS_APPS||settingsPage==SETTINGS_STYLE||settingsPage==SETTINGS_HOME||settingsPage==SETTINGS_LAYOUT||settingsPage==SETTINGS_GLANCE))openSettings(settingsScroll==null?0:settingsScroll.getScrollY());
  refreshWidgetsAfterScan();
 }
 private void refreshWidgetsAfterScan(){
  if(InnerSurface.is(this))return;
  long signature=1;
  for(App app:apps){signature=31*signature+app.key.hashCode();signature=31*signature+app.label.hashCode();signature=31*signature+app.info.activityInfo.getIconResource();}
  String packRevision=InstalledIconPack.activeRevision(this);
  boolean changedPack=IconPackRevision.changed(packRevision,prefs.getString("widget_catalog_pack_revision",""));
  if(changedPack||prefs.getLong("widget_catalog_signature",Long.MIN_VALUE)!=signature){
   prefs.edit().putLong("widget_catalog_signature",signature).putString("widget_catalog_pack_revision",packRevision).apply();
   CoverWidget.refreshAll(this);
  }
  else WidgetStatusJob.sync(this);
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  if(settingsScreen!=0||scroll==null||indexFeedback==null)return super.dispatchTouchEvent(e);
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   edge=0;scrubbing=false;lastEdgeJump=-2;downX=e.getRawX();downY=e.getRawY();
   scroll.getLocationOnScreen(scrollPosition);
   float x=downX-scrollPosition[0],y=downY-scrollPosition[1];
   if(search.getVisibility()!=View.VISIBLE&&!letterRows.isEmpty()&&y>=0&&y<scroll.getHeight()){
    if(x>=0&&x<dp(27))edge=-1;
    else if(x<=scroll.getWidth()&&x>scroll.getWidth()-dp(27))edge=1;
   }
  }else if(edge!=0&&action==MotionEvent.ACTION_MOVE){
   float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
   int slop=Math.max(dp(7),ViewConfiguration.get(this).getScaledTouchSlop());
   if(!scrubbing&&(Math.abs(dy)>slop&&Math.abs(dy)>=Math.abs(dx)*.72f||(-edge*dx)>dp(22))){
    scrubbing=true;
    MotionEvent c=MotionEvent.obtain(e);c.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(c);c.recycle();
    gestureScrollStart=scroll.getScrollY();
   }
   if(scrubbing){edgeJump(e.getRawY());return true;}
  }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
   if(scrubbing){
    if(action==MotionEvent.ACTION_UP)edgeJump(e.getRawY());
    indexFeedback.animate().cancel();
    indexFeedback.animate().alpha(0f).setDuration(140).start();
    scrubbing=false;edge=0;return true;
   }
   edge=0;
  }
  return super.dispatchTouchEvent(e);
 }
 private void edgeJump(float rawY){
  ArrayList<String> keys=new ArrayList<>();keys.add("☆");keys.addAll(letterRows.keySet());
  scroll.getLocationOnScreen(scrollPosition);indexFeedback.getLocationOnScreen(feedbackPosition);
  float offset=Math.max(0,Math.min(.999f,(rawY-scrollPosition[1])/Math.max(1,scroll.getHeight())));
  int which=Math.min(keys.size()-1,(int)(keys.size()*offset));
  String key=keys.get(which);
  if(which!=lastEdgeJump){
   View item=letterRows.get(key);
   int destination=which==0?0:item==null?gestureScrollStart:item.getTop();
   scroll.scrollTo(0,destination);
   lastEdgeJump=which;
  }
  indexFeedback.setIndex(keys,which,edge,scrollPosition[1]-feedbackPosition[1],scroll.getHeight(),rawY-feedbackPosition[1]);
 }
 private final class IndexFeedback extends View {
  private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
  private ArrayList<String> keys=new ArrayList<>();
  private int letter=-1,previous=-1,side,listH,listY;
  private float fingerY,shownFingerY;
  private long changed;
  IndexFeedback(){super(MainActivity.this);setAlpha(0f);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
  void setIndex(ArrayList<String> k,int i,int s,int y,int h,float finger){
   boolean starting=getAlpha()<.01f||side!=s;
   if(i!=letter||starting){previous=starting?-1:letter;changed=android.os.SystemClock.uptimeMillis();}
   keys=k;letter=i;side=s;listY=y;listH=h;fingerY=finger;
   if(starting)shownFingerY=finger;
   animate().cancel();setAlpha(1);invalidate();
  }
  @Override protected void onDraw(Canvas c){
   if(keys.isEmpty()||listH<=0||letter<0||letter>=keys.size())return;
   float distance=fingerY-shownFingerY;shownFingerY+=Math.abs(distance)<.75f?distance:distance*.36f;
   float phase=Math.min(1f,(android.os.SystemClock.uptimeMillis()-changed)/155f);
   float eased=1-(1-phase)*(1-phase)*(1-phase);
   float stride=(float)listH/keys.size(), edgeX=side<0?dp(19):getWidth()-dp(19);
   ink.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));ink.setTextAlign(Paint.Align.CENTER);ink.setTextSize(Math.min(dp(11),stride*.76f));
   Paint.FontMetrics fm=ink.getFontMetrics();
   for(int i=0;i<keys.size();i++){
    float y=listY+(i+.5f)*stride;
    float focus=Math.max(0f,1f-Math.abs(y-shownFingerY)/Math.max(dp(68),listH*.24f));
    float x=edgeX-side*dp(25)*focus*focus;
    if(i==letter){ink.setColor(0xd7334056);c.drawCircle(x,y,Math.min(dp(10),stride*.55f),ink);}
    ink.setColor(i==letter?Color.WHITE:0xc4d4dfef);
    c.drawText(keys.get(i),x,y-(fm.ascent+fm.descent)*.5f,ink);
   }
   float cx=side<0?dp(74):getWidth()-dp(74);
   float cy=Math.max(listY+dp(24),Math.min(listY+listH-dp(24),shownFingerY));
   ink.setColor(0xe82a3444);c.drawCircle(cx,cy,dp(22)*(.85f+.15f*eased),ink);
   ink.setTextSize(dp(22));fm=ink.getFontMetrics();float mid=cy-(fm.ascent+fm.descent)*.5f;
   if(previous>=0&&previous<keys.size()&&previous!=letter&&phase<1){
    ink.setColor(INK);ink.setAlpha(Math.round(190*(1-eased)));c.drawText(keys.get(previous),cx,mid-dp(8)*eased,ink);
   }
   ink.setColor(INK);ink.setAlpha(Math.round(255*(.45f+.55f*eased)));c.drawText(keys.get(letter),cx,mid+dp(7)*(1-eased),ink);ink.setAlpha(255);
   if(phase<1||Math.abs(distance)>.75f)postInvalidateOnAnimation();
  }
 }
 private void scan(){
  Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  LinkedHashMap<String,App> distinct=new LinkedHashMap<>();
  for(ResolveInfo r:getPackageManager().queryIntentActivities(query,0)){
   if(r.activityInfo==null||getPackageName().equals(r.activityInfo.packageName))continue;
   CharSequence l=r.loadLabel(getPackageManager());String s=l==null?"":l.toString().trim();if(s.isEmpty())s=r.activityInfo.packageName;
   App item=new App(s,r);
   App old=distinct.get(r.activityInfo.packageName);
   if(old==null||pins.contains(item.key))distinct.put(r.activityInfo.packageName,item);
  }
  apps.clear();apps.addAll(distinct.values());
  final Collator collator=Collator.getInstance();collator.setStrength(Collator.PRIMARY);
  apps.sort(new java.util.Comparator<App>(){@Override public int compare(App a,App b){
   if(!a.bucket.equals(b.bucket)){if(a.bucket.equals("#"))return 1;if(b.bucket.equals("#"))return -1;}
   return collator.compare(a.label,b.label);
  }});
 }
 private void toggleSearch(){
  if(search.getVisibility()==View.VISIBLE){closeSearch();return;}
  search.setVisibility(View.VISIBLE);render(true);search.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);
 }
 private void closeSearch(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);search.setText("");search.clearFocus();search.setVisibility(View.GONE);render(true);}
 @Override public void onBackPressed(){
  if(setupWizard!=null){setupWizard.back();return;}
  if(settingsScreen==3){backFromCustomization();return;}
  if(settingsScreen==2){returnFromSettingsLeaf(pickerReturnY);return;}
  if(settingsScreen==1){backFromSettingsPage();return;}
  if(search!=null&&search.getVisibility()==View.VISIBLE)closeSearch();else openSettings(0);
 }
 protected final void options(){
  settingsPage=SETTINGS_HOME;settingsHomeY=0;fromSettingsFind=false;settingsQuery="";
  if(search!=null&&search.getVisibility()==View.VISIBLE)closeSearch();
  openSettings(0);
 }
 private void exitSettings(){finish();}
 private void openLegacyLauncher(){
  settingsScreen=0;settingsScroll=null;
  if(frame==null){layout();return;}
  applyWallpaperMode();setContentView(frame);render(false);
 }
 private boolean compactSettings(){
  android.content.res.Configuration config=getResources().getConfiguration();
  int displayId=android.view.Display.DEFAULT_DISPLAY,height=0;
  try{
   android.view.Display display=android.os.Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
   if(display!=null)displayId=display.getDisplayId();
   if(android.os.Build.VERSION.SDK_INT>=30){
    android.view.WindowMetrics metrics=getWindowManager().getCurrentWindowMetrics();
    android.graphics.Insets edges=metrics.getWindowInsets().getInsetsIgnoringVisibility(
     android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
    height=Math.round((metrics.getBounds().height()-edges.top-edges.bottom)/getResources().getDisplayMetrics().density);
   }
  }catch(RuntimeException ignored){}
  return SettingsViewport.compact(displayId!=android.view.Display.DEFAULT_DISPLAY,config.screenWidthDp,config.screenHeightDp,height,config.fontScale);
 }
 private void settingsAction(LinearLayout root,TextView action){
  action.setMinHeight(dp(SettingsRhythm.TARGET));
  if(compactSettings()&&root.getChildAt(0) instanceof LinearLayout){
   LinearLayout bar=(LinearLayout)root.getChildAt(0);
   action.setPadding(dp(12),0,dp(12),0);action.setMinWidth(dp(69));
   action.setMaxWidth(dp(185));action.setSingleLine(true);action.setEllipsize(TextUtils.TruncateAt.END);
   bar.addView(action,new LinearLayout.LayoutParams(-2,dp(SettingsRhythm.TARGET)));
  }else root.addView(action,new LinearLayout.LayoutParams(-1,-2));
 }
 private LinearLayout settingsRoot(String description,java.lang.Runnable back){
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(SliverTheme.background(themeSurface()));
  boolean compact=compactSettings();
  root.setPaddingRelative(dp(SettingsRhythm.shellInset(compact)),dp(4),dp(SettingsRhythm.shellInset(compact)),dp(5));
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  SliverGlyph close=new SliverGlyph(this,SliverGlyph.BACK,accentColor());
  close.circle(SliverTheme.card(themeSurface()),0x24ffffff);close.action("Back",back);
  LinearLayout.LayoutParams navigation=new LinearLayout.LayoutParams(dp(48),dp(48));navigation.setMarginEnd(dp(9));
  top.addView(close,navigation);
  TextView label=title(description,14,DIM);label.setAccessibilityHeading(false);
  label.setSingleLine();label.setEllipsize(TextUtils.TruncateAt.END);
  top.addView(label,new LinearLayout.LayoutParams(0,-2,1));root.addView(top);
  return root;
 }
 private TextView title(String text,int sp,int color){
  TextView v=label(text,sp,color);v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  SliverFonts.apply(v,600);v.setIncludeFontPadding(false);return v;
 }
 private LinearLayout panel(){
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setBackground(shade(SliverTheme.card(themeSurface()),17));panel.setClipToOutline(true);return panel;
 }
 private void header(LinearLayout body,String text){
  TextView label=title(text,10,accentColor());label.setLetterSpacing(.16f);label.setPadding(dp(3),0,0,0);
  body.addView(label,new LinearLayout.LayoutParams(-1,dp(28)));
 }
 private LinearLayout settingsBrowseList(){
  LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setTag("settings_browse");return list;
 }
 private void rule(LinearLayout panel){
  if("settings_browse".equals(panel.getTag()))return;
  View rule=new View(this);rule.setBackgroundColor(SliverTheme.rule(themeSurface()));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));p.leftMargin=p.rightMargin=dp(13);panel.addView(rule,p);
 }
 private LinearLayout settingsRow(LinearLayout parent,String symbol,String title,String detail){
  boolean browse="settings_browse".equals(parent.getTag());
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(SettingsRhythm.ROW));row.setPaddingRelative(dp(browse?4:12),dp(8),dp(10),dp(8));
  int glyph=settingsGlyph(symbol);
  View mark;
  if(glyph!=0)mark=new SliverGlyph(this,glyph,browse?INK:accentColor());
  else{TextView textMark=title(symbol,17,browse?INK:accentColor());textMark.setGravity(Gravity.CENTER);mark=textMark;}
  if(!browse)mark.setBackground(shade(SliverTheme.mix(SliverTheme.card(themeSurface()),accentColor(),15),10));
  mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  row.addView(mark,new LinearLayout.LayoutParams(dp(browse?30:32),dp(32)));
  LinearLayout text=new LinearLayout(this);text.setPadding(dp(11),0,dp(5),0);text.setOrientation(LinearLayout.VERTICAL);
  TextView main=title(title,15,INK);text.addView(main);
  TextView sub=label(detail,12,DIM);sub.setPadding(0,dp(3),0,0);sub.setLineSpacing(0,1.12f);text.addView(sub);
  row.addView(text,new LinearLayout.LayoutParams(0,-2,1));parent.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 private int settingsGlyph(String symbol){
  switch(symbol){
   case "⌕":return SliverGlyph.SEARCH;
   case "☆":return SliverGlyph.STAR;
   case "▤":case "▦":return SliverGlyph.APPS;
   case "▧":return SliverGlyph.WALLPAPER;
   case "✎":return SliverGlyph.WRITE;
   case "◉":return SliverGlyph.BELL;
   case "▣":return SliverGlyph.SETTINGS;
   case "⊖":return SliverGlyph.HIDE;
   case "✓":return SliverGlyph.DONE;
   case "?":return SliverGlyph.INFO;
   default:return 0;
  }
 }
 private void settingsLink(LinearLayout parent,String symbol,String label,String subtitle,Runnable tap){
  LinearLayout row=settingsRow(parent,symbol,label,subtitle);
  SliverGlyph cue=new SliverGlyph(this,SliverGlyph.FORWARD,DIM);
  cue.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  row.addView(cue,new LinearLayout.LayoutParams(dp(20),dp(26)));
  if("settings_browse".equals(parent.getTag())){
   int pressed=SliverTheme.mix(SliverTheme.background(themeSurface()),INK,12);
   row.setBackground(new android.graphics.drawable.RippleDrawable(
    new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_focused},{}},
     new int[]{SliverTheme.mix(SliverTheme.background(themeSurface()),INK,24),pressed}),
    null,shade(android.graphics.Color.WHITE,13)));
  }else touchFeedback(row);
  row.setFocusable(true);row.setDefaultFocusHighlightEnabled(true);
  SliverPress.control(row,false,v->tap.run());
 }
 private final class CoverSetupWizard {
  private final String[] names={"Make it yours","Choose a clock","Choose app rows","Pin favorite apps","Start Direct Cover"};
  private final String[] descriptions={
   "Pick a look for Sliver on your cover. Your inner launcher stays as it is.",
   "Choose a clock style or turn it off for more room.",
   "Adjust how apps look in Direct Cover’s A–Z list.",
   "Tap to keep apps at the top of your cover list. This step is optional.",
   "Save your choices, then choose whether to start Direct Cover. The widget is optional."
  };
  final java.util.LinkedHashSet<String> chosen=new java.util.LinkedHashSet<>();
  int step,theme,skin,mode;
  boolean clock=true,labels=true,compact=false;
  final boolean previewOnly;
  private SettingsPreview art;
  CoverSetupWizard(Bundle state,boolean previewOnly){
   this.previewOnly=previewOnly;
   if(state==null)return;
   step=Math.max(0,Math.min(4,state.getInt("step")));theme=bounded(state.getInt("theme"),SliverTheme.THEMES.length);
   skin=CoverClockStyle.valid(state.getInt("skin"));mode=NavigationChoices.canonical(state.getInt("mode"));
   clock=state.getBoolean("clock",true);labels=state.getBoolean("labels",true);compact=state.getBoolean("compact",false);
   ArrayList<String> saved=state.getStringArrayList("apps");if(saved!=null)chosen.addAll(saved);
  }
  int bounded(int n,int length){return Math.max(0,Math.min(length-1,n));}
  Bundle draft(){
   Bundle out=new Bundle();out.putBoolean("preview",previewOnly);out.putInt("step",step);out.putInt("theme",theme);out.putInt("skin",skin);out.putInt("mode",mode);
   out.putBoolean("clock",clock);out.putBoolean("labels",labels);out.putBoolean("compact",compact);
   out.putStringArrayList("apps",new ArrayList<>(chosen));return out;
  }
  int opacity(){
   return SliverTheme.presetOpacity(theme);
  }
  void updatePreview(){
   int accent=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[theme]],surface=SliverTheme.THEME_SURFACE[theme];
   art.setTheme(accent,theme!=0,surface,SliverTheme.THEME_COVER[theme],opacity(),null);
   ArrayList<SettingsPreview.Item> samples=previewPins(chosen);
   if(samples.isEmpty()&&step!=3){
    for(App app:apps){
     if(samples.size()>=2)break;
     android.graphics.drawable.Drawable icon=systemIcons.drawable(ComponentName.unflattenFromString(app.key),app.info);
     samples.add(new SettingsPreview.Item(app.label,icon));
    }
   }
   art.setDirectCover(true);
   art.show(SettingsPreview.COVER,clock,skin,labels,compact,samples,WidgetStatus.battery(MainActivity.this),false,null);
  }
  void back(){
   hideKeyboard();
   if(step>0){step--;render();}else if(previewOnly)closePreview();else finish();
  }
  void hideKeyboard(){
   View focus=getCurrentFocus();
   InputMethodManager ime=getSystemService(InputMethodManager.class);
   if(focus!=null&&ime!=null)ime.hideSoftInputFromWindow(focus.getWindowToken(),0);
  }
  void closePreview(){
   hideKeyboard();setupWizard=null;settingsPage=SETTINGS_MORE;openSettings(0);
  }
  void complete(boolean save){
   if(previewOnly){closePreview();return;}
   hideKeyboard();
   SharedPreferences.Editor edit=prefs.edit().putBoolean(FirstRunGate.COMPLETE,true);
   if(save){
    edit.putInt(SliverTheme.ACCENT_KEY,SliverTheme.COLORS[SliverTheme.THEME_ACCENT[theme]])
      .putInt(SliverTheme.SURFACE_KEY,SliverTheme.THEME_SURFACE[theme]).putInt(SliverTheme.COVER_KEY,SliverTheme.THEME_COVER[theme])
      .putInt(SliverTheme.OPACITY_KEY,opacity()).putBoolean(SliverTheme.TINT_KEY,theme!=0)
      .putInt(CoverWidget.CLOCK_SKIN,skin).putBoolean("widget_clock_enabled",clock)
      .putBoolean(CoverCards.ENABLED,mode==1).putBoolean(CoverCards.LIST_SCRUB,mode==2)
      .putBoolean(CoverCards.SCROLL_CARDS,mode==3).putBoolean(TapPages.ENABLED,mode==TapPages.MODE)
      .putBoolean("drawer_labels",labels).putBoolean("compact_rows",compact).putString("pins",TextUtils.join("\n",chosen));
   }
   edit.apply();
   if(save){pins.clear();pins.addAll(chosen);}
   setupWizard=null;settingsPage=SETTINGS_HOME;openSettings(0);
   CoverWidget.refreshAll(MainActivity.this);
  }
  void render(){
   LinearLayout root=settingsRoot((previewOnly?"SETUP PREVIEW":"SLIVER SETUP")+"   ·   "+(step+1)+" / "+names.length,new Runnable(){public void run(){back();}});
   ScrollView scroller=new ScrollView(MainActivity.this);
   LinearLayout page=new LinearLayout(MainActivity.this);page.setOrientation(LinearLayout.VERTICAL);
   page.setPadding(dp(5),dp(6),dp(5),dp(12));scroller.addView(page);
   TextView titleView=title(names[step],29,INK);titleView.setAccessibilityHeading(true);page.addView(titleView);
   TextView detail=label(previewOnly&&step==4?"That’s the last step. This preview hasn’t changed your settings.":descriptions[step],14,DIM);detail.setPadding(0,dp(5),0,dp(11));page.addView(detail);
   if(previewOnly&&step==0){
    TextView notice=label("Preview only. Your current settings won’t change.",12,accentColor());
    notice.setPadding(0,0,0,dp(10));page.addView(notice);
   }
   if(step==0&&!previewOnly){
    LinearLayout backup=panel();page.addView(backup);
    settingsLink(backup,"↓","Restore a backup","Already used Sliver? Pick your saved backup.",new Runnable(){public void run(){openBackupPicker(false);}});
   }
   if(step!=4){
    art=new SettingsPreview(MainActivity.this);page.addView(art,new LinearLayout.LayoutParams(-1,dp(161)));updatePreview();
   }
   switch(step){
    case 0:
     header(page,"Theme");
     previewChoices(page,SliverTheme.THEMES,theme).setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup g,int c){if(c>0){theme=c-1;skin=CoverClockStyle.forTheme(theme);updatePreview();}}});
     break;
    case 1:
     header(page,"Clock styles");
     Switch visible=previewToggle(page,"Show clock","Hide it for an apps-first cover.",clock);
     visible.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton button,boolean enabled){clock=enabled;updatePreview();}});
     previewChoices(page,CoverClockStyle.NAMES,skin).setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup g,int c){if(c>0){skin=c-1;visible.setChecked(true);updatePreview();}}});
     break;
    case 2:
     header(page,"App rows");
     previewToggle(page,"App names","Show labels where the layout allows.",labels).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean b){labels=b;updatePreview();}});
     previewToggle(page,"Compact rows","Fit more apps on the cover.",compact).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean b){compact=b;updatePreview();}});
     break;
    case 3:
     addFavoritePicker(page);
     break;
    default:
     header(page,"Your setup");
     LinearLayout summary=panel();page.addView(summary);
     settingsRow(summary,"●",SliverTheme.THEMES[theme],(clock?CoverClockStyle.name(skin):"No clock")+" · A–Z scrub");
     header(page,"On your Flip");
     setupInstruction(page,"1","Set up Direct Cover","After finishing, tap Direct Cover in Sliver Settings and choose whether to grant Appear on top.");
     setupInstruction(page,"2","Start and fold","Start Direct Cover, then fold and unlock the cover to use A–Z.");
     setupInstruction(page,"3","Prefer a widget?","It’s still available under Sliver Settings → Cover widget.");
   }
   root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));
   LinearLayout actions=new LinearLayout(MainActivity.this);actions.setGravity(Gravity.CENTER_VERTICAL);
   TextView skip=title(previewOnly?"Close preview":"Skip setup",13,DIM);skip.setGravity(Gravity.CENTER);skip.setOnClickListener(new View.OnClickListener(){public void onClick(View v){complete(false);}});touchFeedback(skip);
   actions.addView(skip,new LinearLayout.LayoutParams(0,dp(48),1));
   TextView next=title(step==4?(previewOnly?"Done":"Finish setup"):"Continue",14,0xff152132);next.setGravity(Gravity.CENTER);
   next.setBackground(shade(accentColor(),14));touchFeedback(next);
   next.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(step==4)complete(true);else{hideKeyboard();step++;render();}}});
   actions.addView(next,new LinearLayout.LayoutParams(0,dp(48),2));root.addView(actions);
   root.setFocusableInTouchMode(true);setContentView(root);root.requestFocus();
  }
  void setupInstruction(LinearLayout page,String number,String heading,String text){
   LinearLayout line=panel();page.addView(line);settingsRow(line,number,heading,text);
   View gap=new View(MainActivity.this);page.addView(gap,new LinearLayout.LayoutParams(-1,dp(7)));
  }
  void addFavoritePicker(LinearLayout page){
   final TextView count=label("",12,accentColor());count.setPadding(0,dp(6),0,dp(5));page.addView(count);
   final Runnable tally=new Runnable(){public void run(){count.setText(chosen.size()==1?"1 favorite selected":chosen.size()+" favorites selected");}};
   tally.run();
   final EditText query=themeInput("Find an app","",80);page.addView(query,new LinearLayout.LayoutParams(-1,dp(45)));
   final LinearLayout matches=panel();page.addView(matches);
   final Runnable filter=new Runnable(){public void run(){
    matches.removeAllViews();String q=normalize(query.getText().toString());
    int shown=0;
    for(final App app:apps){
     if(!q.isEmpty()&&!normalize(app.label).contains(q))continue;
     if(shown++>=30){matches.addView(label("Search to narrow the list.",12,DIM));break;}
     android.widget.CheckBox box=new android.widget.CheckBox(MainActivity.this);box.setText(app.label);box.setTextColor(INK);
     box.setMinHeight(dp(46));box.setChecked(chosen.contains(app.key));
     box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean checked){if(checked)chosen.add(app.key);else chosen.remove(app.key);tally.run();updatePreview();}});
     matches.addView(box,new LinearLayout.LayoutParams(-1,-2));
    }
    if(shown==0)matches.addView(label("No matching apps.",13,DIM));
   }};
   redrawWhenTyped(query,filter);filter.run();
  }
 }
 private void backFromSettingsPage(){
  if(settingsPage==SETTINGS_HOME){
   if(!settingsQuery.isEmpty()&&inlineSettingsSearch!=null&&inlineSettingsSearch.isAttachedToWindow()){
    inlineSettingsSearch.setText("");inlineSettingsSearch.clearFocus();return;
   }
   exitSettings();return;
  }
  if(fromSettingsFind&&settingsPage!=SETTINGS_FIND){
   fromSettingsFind=false;settingsPage=SETTINGS_HOME;openSettings(0,-1);return;
  }
  fromSettingsFind=false;settingsPage=SETTINGS_HOME;openSettings(settingsHomeY,-1);
 }
 private void showSettingsPage(int page){
  settingsHomeY=settingsScroll==null?0:settingsScroll.getScrollY();
  settingsPage=page;openSettings(0,1);
 }
 private void pageLink(LinearLayout list,String icon,String name,String detail,final int page){
  settingsLink(list,icon,name,detail,new Runnable(){public void run(){showSettingsPage(page);}});
 }
 private void openSettings(int y){openSettings(y,0);}
 private void openSettings(int y,int motion){
  settingsScreen=1;applyWallpaperMode();
  int surface=themeSurface(),accent=accentColor();
  boolean sameShell=settingsPages!=null&&settingsPages.isAttachedToWindow()
   &&settingsShellSurface==surface&&settingsShellAccent==accent;
  if(!sameShell){
   settingsShellSurface=surface;settingsShellAccent=accent;
   LinearLayout root=settingsRoot("Sliver settings",this::backFromSettingsPage);
   settingsPages=new SettingsPageMotion(this);
   root.addView(settingsPages,new LinearLayout.LayoutParams(-1,0,1));
   setContentView(root);
  }
  boolean compact=compactSettings();
  settingsScroll=new ScrollView(this);settingsScroll.setFillViewport(false);
  settingsScroll.setClipToPadding(false);settingsScroll.setVerticalScrollBarEnabled(false);
  LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);int pageGutter=dp(SettingsRhythm.contentInset(compact));
  body.setPaddingRelative(pageGutter,dp(SettingsRhythm.PAGE_TOP),pageGutter,dp(SettingsRhythm.PAGE_BOTTOM));settingsScroll.addView(body);
  String[] headings={"Settings","Apps & favorites","Appearance","Clock & glance","Backup & support","Samsung cover widget","Cover Home","Find a setting"};
  String[] descriptions={"Make Sliver work the way you use your cover.","Choose which apps appear and what comes first.","Change the look of Direct Cover.","Choose what to show beside the clock.","Save a copy of Sliver or troubleshoot your cover.","An optional Sliver panel inside Samsung’s cover home.","Choose your launcher layout and how to move around it.","Search by name or by what you want to change."};
  if(settingsPage!=SETTINGS_HOME)settingsHeading(body,headings[settingsPage],descriptions[settingsPage],compact);
  if(settingsPage==SETTINGS_HOME){
   body.setFocusableInTouchMode(true);
   TextView dashboardTitle=title("Sliver",compact?30:38,INK);
   dashboardTitle.setLetterSpacing(-.035f);dashboardTitle.setAccessibilityHeading(true);
   body.addView(dashboardTitle);
   LinearLayout search=settingsBrowseList();
   body.addView(search);
   LinearLayout dashboard=new LinearLayout(this);dashboard.setOrientation(LinearLayout.VERTICAL);body.addView(dashboard);
   renderSettingsFind(search,dashboard);
   buildCoverDashboard(dashboard,compact);
   body.requestFocus();
  }else{
   LinearLayout items=settingsPage==SETTINGS_LAYOUT||settingsPage==SETTINGS_FIND?settingsBrowseList():panel();body.addView(items);
   switch(settingsPage){
   case SETTINGS_FIND:renderSettingsFind(items,null);break;
   case SETTINGS_LAYOUT:{
    boolean initial=prefs.getBoolean(CoverGridPolicy.ENABLED,false);
    final boolean[] draft={initial};
    LinearLayout choiceRow=new LinearLayout(this);
    choiceRow.setBaselineAligned(false);
    items.addView(choiceRow,new LinearLayout.LayoutParams(-1,-2));
    LinearLayout[] choices=new LinearLayout[2];
    TextView state=label("",13,DIM);state.setPaddingRelative(0,dp(12),0,dp(10));
    state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);items.addView(state);
    Runnable gridGestures=()->startActivity(new Intent(this,DirectCoverSetup.class).putExtra(DirectCoverSetup.EXTRA_SECTION,DirectCoverSetup.GESTURES));
    TextView modeToolsTitle=settingsSection(body,"");
    LinearLayout currentTools=panel();body.addView(currentTools);
    TextView apply=title("",14,SliverTheme.background(themeSurface()));apply.setGravity(Gravity.CENTER);apply.setMinHeight(dp(48));
    apply.setPaddingRelative(dp(10),dp(7),dp(10),dp(7));
    apply.setBackground(shade(accentColor(),SettingsRhythm.CORNER));
    apply.setFocusable(true);apply.setDefaultFocusHighlightEnabled(true);items.addView(apply);
    Runnable renderTools=()->{
     boolean useGrid=prefs.getBoolean(CoverGridPolicy.ENABLED,false);
     modeToolsTitle.setText(useGrid?"ON YOUR COVER · GRID":"ON YOUR COVER · A–Z");
     currentTools.removeAllViews();
     if(useGrid){
      settingsLink(currentTools,"▦","Widgets","Add, preview, and arrange widgets",this::openGridWidgetSettings);rule(currentTools);
      settingsLink(currentTools,"∿","Grid Home gestures","Set swipe up and swipe down",gridGestures);
     }else settingsLink(currentTools,"∿","A–Z rail & quick tools","Side, letter feedback, and shortcuts",this::scrubFeelSettings);
    };
    Runnable renderChoice=()->{
     boolean installed=prefs.getBoolean(CoverGridPolicy.ENABLED,false);
     for(int i=0;i<choices.length;i++)if(choices[i]!=null){
      boolean selected=draft[0]==(i==1);
      choices[i].setSelected(selected);choices[i].setBackground(choiceSurface(selected));
     }
     state.setText(draft[0]==installed?CoverHomeSettingsCopy.mode(installed)+" is in use.":CoverHomeSettingsCopy.mode(draft[0])+" preview. Your layout hasn’t changed yet.");
     apply.setText("Use "+CoverHomeSettingsCopy.mode(draft[0]));apply.setVisibility(draft[0]==installed?View.GONE:View.VISIBLE);
    };
    for(int i=0;i<2;i++){
     boolean useGrid=i==1;
     LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);
     tile.setPaddingRelative(dp(10),dp(10),dp(10),dp(10));
     tile.setFocusable(true);tile.setDefaultFocusHighlightEnabled(true);choices[i]=tile;
     tile.addView(layoutArtwork(useGrid),new LinearLayout.LayoutParams(-1,dp(compact?84:112)));
     TextView name=title(CoverHomeSettingsCopy.mode(useGrid),16,INK);
     name.setPaddingRelative(0,dp(8),0,dp(4));tile.addView(name);
     tile.addView(label(useGrid?"Pages, icons, and widgets":"Favorites and edge scrub",12,DIM));
     LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-1,1);
     if(i==1)size.setMarginStart(dp(10));choiceRow.addView(tile,size);
     SliverPress.control(tile,false,v->{draft[0]=useGrid;renderChoice.run();});
    }
    SliverPress.control(apply,false,v->{
     prefs.edit().putBoolean(CoverGridPolicy.ENABLED,draft[0]).apply();renderChoice.run();renderTools.run();
    });
    renderChoice.run();renderTools.run();
    settingsSection(body,"BOTH LAYOUTS");
    LinearLayout shared=settingsBrowseList();body.addView(shared);
    Switch coverTouch=previewToggle(shared,"Cover haptics","Light feedback for gestures and actions",CoverHaptics.enabled(this));
    coverTouch.setOnCheckedChangeListener((button,on)->prefs.edit().putBoolean(CoverHaptics.KEY,on).apply());
    break;
   }
   case SETTINGS_APPS:{
    boolean only=prefs.getBoolean(CoverAllowlist.ENABLED,false);
    settingsLink(items,"☆","Choose favorites",pins.size()==1?"1 pinned app":pins.size()+" pinned apps",new Runnable(){public void run(){favoritesSettings();}});rule(items);
    int missing=missingFavorites().size();
    if(missing>0){
     settingsLink(items,"◌",missing+" missing",missing==1?"One saved Favorite is unavailable":"Saved Favorites that aren’t available",
      new Runnable(){public void run(){pickerReturnY=settingsScroll.getScrollY();missingFavoritesSettings();}});
     rule(items);
    }
    settingsLink(items,"↕","Reorder favorites","Change which pinned apps come first",new Runnable(){public void run(){favoriteOrderSettings();}});rule(items);
    settingsLink(items,"▦","Favorites groups","Work, Games, and custom one-tap folders",new Runnable(){public void run(){
     startActivity(new Intent(MainActivity.this,FavoriteGroupsEditor.class));
    }});rule(items);
    addFavoriteNamesSetting(items);
    settingsSection(body,"APP VISIBILITY");
    LinearLayout visibility=panel();body.addView(visibility);
    boolean directAll=prefs.getBoolean(CoverAllowlist.DIRECT_ALL,true);
    Switch allApps=previewToggle(visibility,"Show all launchable apps","Bypasses the checked-app filter on Direct Cover. Hidden apps still stay hidden.",
     directAll);
    allApps.setOnCheckedChangeListener((button,on)->{
     prefs.edit().putBoolean(CoverAllowlist.DIRECT_ALL,on).apply();
     if(DirectCoverStartup.enabled(this)&&android.provider.Settings.canDrawOverlays(this))DirectCoverStartup.restart(this);
     openSettings(settingsScroll.getScrollY());
    });
    String filterStatus=!only?"Off · use the full app list":directAll?"On for the Samsung widget · bypassed on Direct Cover":"On · only checked apps appear";
    settingsLink(visibility,"✓","Cover app filter",filterStatus,()->widgetAppPicker(false,true));
    if(!only||directAll){
     rule(visibility);
     settingsLink(visibility,"⊖","Hidden apps","Hide apps from the cover list",new Runnable(){public void run(){widgetAppPicker(true,false);}});
    }
    break;
   }
   case SETTINGS_STYLE:{
    settingsLink(items,"▧","Direct Cover wallpaper",DirectCoverWallpapers.name(DirectCoverWallpaper.selected(this))+" · change wallpaper",new Runnable(){public void run(){
     startActivity(new Intent(MainActivity.this,DirectCoverWallpaperSettings.class));
    }});rule(items);
    settingsLink(items,"◈","Themes",SliverTheme.NAMES[SliverTheme.preset(prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER))]+" · "+SliverTheme.surfaceName(themeSurface()),new Runnable(){public void run(){themeSettings();}});rule(items);
    settingsLink(items,"◌","Wallpaper Halo",prefs.getBoolean(WallpaperHalo.ENABLED,false)?"On · clock and status":"Off",this::wallpaperHaloSettings);
    settingsLink(items,"◐","Panel frost","Adjust how much of your wallpaper shows through",
     ()->startActivity(new Intent(this,DirectCoverSetup.class).putExtra(DirectCoverSetup.EXTRA_SECTION,DirectCoverSetup.FROST)));
    settingsSection(body,"ICONS & TEXT");
    LinearLayout typography=panel();body.addView(typography);
    settingsLink(typography,"◇","App icons","Icon packs and individual app images",this::appIconSettings);
    rule(typography);settingsLink(typography,"≋","App rows",(prefs.getBoolean("drawer_labels",true)?"Names on":"Icons only")+" · "+(prefs.getBoolean("compact_rows",false)?"Compact":"Comfortable"),new Runnable(){public void run(){appLayoutSettings();}});rule(items);
    rule(typography);settingsLink(typography,"◇","App icon size",AppIconSize.label(prefs),new Runnable(){public void run(){appIconSizeSettings();}});
    rule(typography);settingsLink(typography,"Aa","Font",SliverFonts.NAMES[SliverFonts.choice(this)],this::interfaceFontSettings);
    settingsSection(body,"SAVED SETUPS");
    LinearLayout profiles=panel();body.addView(profiles);
    settingsLink(profiles,"▱","Cover Profiles","Save or switch a cover setup",this::coverProfiles);
    addSettingsPreview(body);break;
   }
   case SETTINGS_GLANCE:{
    settingsLink(items,"Aa","Clock",!prefs.getBoolean("widget_clock_enabled",true)?"Hidden":CoverClockStyle.name(prefs.getInt(CoverWidget.CLOCK_SKIN,0)),new Runnable(){public void run(){coverClockStyle();}});rule(items);
    String[] modes={"Automatic","On tap only","Hidden"};
    settingsLink(items,"▰","Battery",modes[CoverWidget.batteryMode(this)],new Runnable(){public void run(){widgetBattery();}});rule(items);
    settingsLink(items,"✎","Quick Capture",prefs.getBoolean(QuickCapture.ENABLED,false)?"Cover shortcut on · saved notes":"Cover shortcut off · saved notes",new Runnable(){public void run(){quickCaptureSettings();}});rule(items);
    settingsLink(items,"◇","Glance slot",GlanceSlot.LABELS[GlanceSlot.mode(prefs)],new Runnable(){public void run(){glanceSettings();}});rule(items);
    settingsLink(items,"▦","Next calendar event",WidgetStatus.agendaEnabled(this)?(WidgetStatus.agendaTitles(this)?"Title and time":"Start time only"):
     prefs.getBoolean("widget_agenda",false)?"Waiting for Calendar access":"Off",new Runnable(){public void run(){agendaSettings();}});rule(items);
    Switch agendaNote=previewToggle(items,"Pinned note under Agenda","Direct Cover only · shows a shortcut to your pinned note",
     prefs.getBoolean(GlanceSlot.DIRECT_NOTE,false));
    agendaNote.setOnCheckedChangeListener((button,on)->prefs.edit().putBoolean(GlanceSlot.DIRECT_NOTE,on).apply());rule(items);
    Switch agendaNotices=previewToggle(items,GlanceSlot.NOTICE_BUTTON_LABEL,"Show a tappable count on A–Z Home. Swipe down for notifications either way.",
     prefs.getBoolean(GlanceSlot.DIRECT_NOTICES,false));
    agendaNotices.setOnCheckedChangeListener((button,on)->prefs.edit().putBoolean(GlanceSlot.DIRECT_NOTICES,on).apply());
    addSettingsPreview(body);break;
   }
   case SETTINGS_WIDGET:{
    settingsLink(items,"?","Add the cover widget","Instructions for Samsung’s cover screen",new Runnable(){public void run(){coverSetup();}});rule(items);
    int mode=TapPages.mode(prefs);
    settingsLink(items,"▤","Widget navigation",COVER_MODES[mode],new Runnable(){public void run(){coverNavigation();}});rule(items);
    settingsLink(items,"◈","Widget theme & backdrop","Presets, photo and widget opacity",new Runnable(){public void run(){themeSettings();}});rule(items);
    settingsLink(items,"◐","Widget scrub background",prefs.getBoolean(ScrubBackdrop.ENABLED,false)?"Photo":"Theme color",new Runnable(){public void run(){scrubBackground();}});
    addSettingsPreview(body);break;
   }
   case SETTINGS_MORE:{
    settingsLink(items,"↑","Export backup","Save settings, notes, favorites, and custom images",new Runnable(){public void run(){openBackupPicker(true);}});rule(items);
    settingsLink(items,"↓","Restore backup","Restore from a Sliver backup file",new Runnable(){public void run(){openBackupPicker(false);}});rule(items);
    if(getClass()==MainActivity.class){
     settingsLink(items,"◇","Preview first-run setup","Try the guide without changing your settings",new Runnable(){public void run(){
      setupWizard=new CoverSetupWizard(null,true);setupWizard.render();
     }});rule(items);
    }
    settingsLink(items,"⟳","Refresh app icons","Reload icons from One UI",new Runnable(){public void run(){
     systemIcons=new SystemIcons(MainActivity.this);scan();CoverWidget.refreshAll(MainActivity.this);
     SliverPanel.banner(MainActivity.this,"Icons refreshed");
    }});rule(items);
    settingsLink(items,"◇","Display diagnostics","Check which screen Sliver is using",new Runnable(){public void run(){coverRoutingCheck();}});
    TextView version=label("Sliver "+appVersion(),12,DIM);
    version.setPadding(dp(2),dp(12),0,0);body.addView(version);break;
   }
   default:break;
   }
  }
  final ScrollView current=settingsScroll;
  if(android.os.Build.VERSION.SDK_INT>=28)current.setAccessibilityPaneTitle(headings[settingsPage]);
  current.setClickable(true); // Do not retarget touches through a fading, outgoing page.
  settingsPages.show(current,motion);
  if(y>0)current.post(()->current.scrollTo(0,y));
  if(motion!=0&&!sameShell)SliverMotion.page(current,motion>0);
 }
 private CoverLayoutArtwork layoutArtwork(boolean grid){
  return new CoverLayoutArtwork(this,grid,SliverTheme.background(themeSurface()),INK,accentColor());
 }
 private android.graphics.drawable.Drawable choiceSurface(boolean selected){
  int fill=selected?SliverTheme.mix(SliverTheme.card(themeSurface()),accentColor(),12):SliverTheme.card(themeSurface());
  GradientDrawable state=shade(fill,SettingsRhythm.CORNER);
  if(selected)state.setStroke(dp(2),accentColor());
  return new android.graphics.drawable.RippleDrawable(
   android.content.res.ColorStateList.valueOf(SliverTheme.hairline(INK)),state,shade(android.graphics.Color.WHITE,SettingsRhythm.CORNER));
 }
 private void buildCoverDashboard(LinearLayout host,boolean compact){
  addPermissionSetup(host);
  settingsSection(host,"YOUR COVER");
  boolean grid=prefs.getBoolean(CoverGridPolicy.ENABLED,false);
  LinearLayout hero=new LinearLayout(this);hero.setGravity(Gravity.CENTER_VERTICAL);hero.setFocusable(true);
  hero.setPaddingRelative(dp(12),dp(9),dp(12),dp(9));hero.setBackground(choiceSurface(false));hero.setDefaultFocusHighlightEnabled(true);
  hero.addView(layoutArtwork(grid),new LinearLayout.LayoutParams(dp(compact?82:106),dp(compact?69:84)));
  LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);
  copy.setPaddingRelative(dp(12),0,dp(6),0);
  TextView title=title(CoverHomeSettingsCopy.mode(grid),compact?19:22,INK);copy.addView(title);
  TextView action=label("Change layout",13,accentColor());action.setPadding(0,dp(4),0,0);copy.addView(action);
  hero.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
  SliverGlyph next=new SliverGlyph(this,SliverGlyph.FORWARD,DIM);next.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  hero.addView(next,new LinearLayout.LayoutParams(dp(22),dp(32)));
  hero.setContentDescription(CoverHomeSettingsCopy.mode(grid)+", change cover layout");
  SliverPress.control(hero,false,v->showSettingsPage(SETTINGS_LAYOUT));host.addView(hero);
  settingsSection(host,"PERSONALIZE");
  LinearLayout featured=panel();host.addView(featured);
  pageLink(featured,"◈","Appearance","Wallpaper, themes, frost, and icons",SETTINGS_STYLE);rule(featured);
  pageLink(featured,"☆","Apps & favorites","Pinned apps, labels, and filters",SETTINGS_APPS);rule(featured);
  pageLink(featured,"Aa","Clock & glance","Clock styles, battery, and calendar",SETTINGS_GLANCE);
  settingsSection(host,"ACTIVITY");
  LinearLayout activity=panel();host.addView(activity);
  settingsLink(activity,"◒","Now Bar & bottom slot",CoverSlotPreview.caption(prefs),settingsActivity(CoverShortcutsSettings.class));rule(activity);
  settingsLink(activity,"◉","Notifications & Now Playing","Alerts, replies, and media controls",settingsActivity(SliverLab.class));
  settingsSection(host,"SETUP & SUPPORT");
  LinearLayout support=panel();host.addView(support);
  String status=DirectCoverService.active()?"Running":DirectCoverStartup.enabled(this)?"Paused":"Off";
  settingsLink(support,"▣","Direct Cover setup",status+" · start, stop, or manage access",settingsActivity(DirectCoverSetup.class));rule(support);
  pageLink(support,"?","Backup & support","Backups and troubleshooting",SETTINGS_MORE);
  settingsSection(host,"OTHER SURFACES");
  LinearLayout optional=panel();host.addView(optional);
  pageLink(optional,"▤","Samsung cover widget","Optional panel in Samsung’s cover home",SETTINGS_WIDGET);rule(optional);
  settingsLink(optional,"⌂","Inner screen launcher","Experimental · separate from the cover launcher",settingsActivity(InnerHomeSettings.class));
 }
 private SettingsFind.Item findItem(String icon,String title,String path,String words,int category,Runnable task){
  return new SettingsFind.Item(icon,title,path,words,()->{
   if(category<0){task.run();return;}
   fromSettingsFind=true;settingsPage=category;
   if(task==null)openSettings(0,1);else task.run();
  });
 }
 private Runnable settingsActivity(Class<?> type){return ()->startActivity(new Intent(this,type));}
 private void renderSettingsFind(LinearLayout host,LinearLayout dashboard){
  java.util.List<SettingsFind.Item> entries=java.util.Arrays.asList(
   findItem("▤","Cover Home layout","Cover Home","grid home az a-z scrub list mode swipe gesture haptics",SETTINGS_LAYOUT,null),
   findItem("☆","Show Favorite names","Apps & favorites","hide icon only labels app rows",SETTINGS_APPS,null),
   findItem("☆","Choose favorites","Apps & favorites","pin add favorite apps",SETTINGS_APPS,this::favoritesSettings),
   findItem("↕","Reorder favorites","Apps & favorites","move sort pinned apps order",SETTINGS_APPS,this::favoriteOrderSettings),
   findItem("✓","Cover app filter","Apps & favorites","hidden hide allowlist available apps",SETTINGS_APPS,null),
   findItem("▦","Grid Home widgets","Cover Home","widget picker preview add resize", -1,this::openGridWidgetSettings),
   findItem("∿","A–Z rail & quick tools","Cover Home","scrub alphabet sensitivity rail left right vibration haptics",SETTINGS_LAYOUT,this::scrubFeelSettings),
   findItem("◒","Now Bar & bottom slot","Cover Home","player live activity media charging pocket list pixel shortcuts next event", -1,settingsActivity(CoverShortcutsSettings.class)),
   findItem("▧","Direct Cover wallpaper","Appearance","background photo image display", -1,settingsActivity(DirectCoverWallpaperSettings.class)),
   findItem("◈","Themes","Appearance","colors style pink princess edition contrast",SETTINGS_STYLE,this::themeSettings),
   findItem("◇","App icons","Appearance","icon pack chalk ink size image",SETTINGS_STYLE,this::appIconSettings),
   findItem("≋","App rows & labels","Appearance","hide names labels favorites density compact icons",SETTINGS_STYLE,this::appLayoutSettings),
   findItem("Aa","Font","Appearance","typeface text manrope",SETTINGS_STYLE,this::interfaceFontSettings),
   findItem("Aa","Clock","Clock & glance","time pixel princess battery clockface",SETTINGS_GLANCE,this::coverClockStyle),
   findItem("▰","Battery","Clock & glance","percent charging tap estimate",SETTINGS_GLANCE,this::widgetBattery),
   findItem("▦","Next calendar event","Clock & glance","meeting agenda title permission",SETTINGS_GLANCE,this::agendaSettings),
   findItem("◉",GlanceSlot.NOTICE_BUTTON_LABEL,"Clock & glance","scrub a-z hide notif alerts count button swipe down panel",SETTINGS_GLANCE,null),
   findItem("✎","Quick Capture","Clock & glance","pocket list pinned note notes memo",SETTINGS_GLANCE,this::quickCaptureSettings),
   findItem("✓","Show all launchable apps","Apps & favorites","installed applications exclusions visibility",SETTINGS_APPS,null),
   findItem("◐","Panel frost","Appearance","glass opacity translucency transparency popup blur", -1,
    ()->startActivity(new Intent(this,DirectCoverSetup.class).putExtra(DirectCoverSetup.EXTRA_SECTION,DirectCoverSetup.FROST))),
   findItem("∿","Grid Home gestures","Cover Home","swipe up down all apps swipe search alerts", -1,
    ()->startActivity(new Intent(this,DirectCoverSetup.class).putExtra(DirectCoverSetup.EXTRA_SECTION,DirectCoverSetup.GESTURES))),
   findItem("◉","Notifications & Now Playing","Activity","media alerts popup replies permission", -1,settingsActivity(SliverLab.class)),
   findItem("▣","Direct Cover setup","Setup & support","overlay appear on top permission restart wake cover display usage", -1,settingsActivity(DirectCoverSetup.class)),
   findItem("↕","Backup & restore","Setup & support","export import reset recover data",SETTINGS_MORE,null),
   findItem("▤","Samsung cover widget","Other surfaces","samsung widget cover navigation",SETTINGS_WIDGET,null),
   findItem("⌂","Inner screen launcher","Other surfaces","android default home experimental niagara", -1,settingsActivity(InnerHomeSettings.class))
  );
  LinearLayout searchRow=new LinearLayout(this);searchRow.setGravity(Gravity.CENTER_VERTICAL);
  searchRow.setPaddingRelative(dp(8),dp(2),dp(6),dp(2));
  searchRow.setBackground(settingsSearchSurface(false));
  SliverGlyph searchGlyph=new SliverGlyph(this,SliverGlyph.SEARCH,DIM);
  searchGlyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  searchRow.addView(searchGlyph,new LinearLayout.LayoutParams(dp(30),dp(48)));
  EditText input=themeInput("Search settings",settingsQuery,80);input.setMinHeight(dp(48));
  if(dashboard!=null)inlineSettingsSearch=input;
  input.setBackground(null);
  input.setPaddingRelative(dp(8),dp(10),dp(10),dp(10));
  input.setOnFocusChangeListener((view,focused)->searchRow.setBackground(settingsSearchSurface(focused)));
  input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH|
   android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  input.setOnEditorActionListener((view,action,event)->{
   if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
   InputMethodManager ime=getSystemService(InputMethodManager.class);
   if(ime!=null)ime.hideSoftInputFromWindow(input.getWindowToken(),0);
   return true;
  });
  searchRow.addView(input,new LinearLayout.LayoutParams(0,-2,1));
  SliverGlyph clear=new SliverGlyph(this,SliverGlyph.CLOSE,INK);
  clear.action("Clear settings search",()->input.setText(""));
  searchRow.addView(clear,new LinearLayout.LayoutParams(dp(48),dp(48)));
  LinearLayout.LayoutParams fieldSpace=new LinearLayout.LayoutParams(-1,-2);
  fieldSpace.topMargin=dp(6);fieldSpace.bottomMargin=dp(8);host.addView(searchRow,fieldSpace);
  TextView status=label("",13,DIM);status.setPaddingRelative(dp(10),dp(6),dp(10),dp(6));
  status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);host.addView(status);
  LinearLayout matches=settingsBrowseList();host.addView(matches,new LinearLayout.LayoutParams(-1,-2));
  Runnable refresh=()->{
   settingsQuery=input.getText().toString();boolean blank=settingsQuery.trim().isEmpty();
   clear.setVisibility(blank?View.INVISIBLE:View.VISIBLE);matches.removeAllViews();
   if(dashboard!=null){
    dashboard.setVisibility(blank?View.VISIBLE:View.GONE);
    status.setVisibility(blank?View.GONE:View.VISIBLE);
    matches.setVisibility(blank?View.GONE:View.VISIBLE);
    if(blank)return;
   }
   java.util.List<SettingsFind.Item> found=blank?entries.subList(0,6):SettingsFind.matches(entries,settingsQuery);
   status.setText(blank?"Popular settings":found.isEmpty()?"No settings found. Try “clock”, “widgets” or “frost”.":found.size()==1?"1 setting":found.size()+" settings");
   for(SettingsFind.Item hit:found)settingsLink(matches,hit.icon,hit.title,hit.path,()->{
    InputMethodManager ime=getSystemService(InputMethodManager.class);
    if(ime!=null)ime.hideSoftInputFromWindow(input.getWindowToken(),0);
    input.clearFocus();hit.action.run();
   });
  };
  redrawWhenTyped(input,refresh);refresh.run();
 }
 private GradientDrawable settingsSearchSurface(boolean focused){
  GradientDrawable surface=shade(SliverTheme.card(themeSurface()),16);
  if(focused)surface.setStroke(dp(2),accentColor());
  return surface;
 }
 private void addPermissionSetup(LinearLayout body){
  boolean supported=DirectCoverDisplay.supported();
  boolean overlay=supported&&android.provider.Settings.canDrawOverlays(this);
  boolean enabled=DirectCoverStartup.enabled(this);
  boolean notices=prefs.getBoolean(SliverLab.WIDGET_NOTICES,false)||prefs.getBoolean(SliverLab.WIDGET_MEDIA,false)
   ||prefs.getBoolean(SmartGlance.LIVE,false)||CoverBottomSlot.playback(prefs);
  int missing=CoverPermissionNeeds.missing(supported,overlay,enabled,
   overlay&&enabled&&DirectCoverReturn.granted(this),notices,notices&&LabNotifications.granted(this),
   prefs.getBoolean("widget_agenda",false),calendarGranted());
  if(missing==0)return;
  settingsSection(body,"PERMISSION SETUP");
  LinearLayout access=settingsBrowseList();body.addView(access);
  if((missing&CoverPermissionNeeds.OVERLAY)!=0)
   settingsLink(access,"▣","Allow Appear on top","Required only for Direct Cover",()->openPermissionSettings(new Intent(
    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())),
    "Android Settings → Apps → Special access → Appear on top."));
  if((missing&CoverPermissionNeeds.NOTIFICATIONS)!=0)
   settingsLink(access,"◉","Allow Notification Access","For the alerts, media or live updates you turned on",()->openPermissionSettings(
    new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),"Find Notification Access in Android Settings."));
  if((missing&CoverPermissionNeeds.CALENDAR)!=0)
   settingsLink(access,"▦","Allow Calendar access","Next event is on, but can’t read your calendar",this::requestAgendaAccess);
  if((missing&CoverPermissionNeeds.OPTIONAL_USAGE)!=0)
   settingsLink(access,"↶","Set up Samsung app handoff","Optional · Usage Access",()->openPermissionSettings(
    new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS),"Find Usage Access in Android Settings."));
 }
 private void openPermissionSettings(Intent intent,String fallback){
  try{startActivity(intent);}catch(RuntimeException unavailable){SliverPanel.banner(this,fallback);}
 }
 private boolean calendarGranted(){
  return checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==android.content.pm.PackageManager.PERMISSION_GRANTED;
 }
 private void requestAgendaAccess(){
  if(calendarGranted()){refreshSettings();return;}
  SharedPreferences prompts=getSharedPreferences("sliver_permission_ui",MODE_PRIVATE);
  if(prompts.getBoolean("calendar_requested",false)&&!shouldShowRequestPermissionRationale(android.Manifest.permission.READ_CALENDAR)){
   openPermissionSettings(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    android.net.Uri.parse("package:"+getPackageName())),"Open Sliver’s app info → Permissions → Calendar.");
   return;
  }
  prompts.edit().putBoolean("calendar_requested",true).apply();
  requestPermissions(new String[]{android.Manifest.permission.READ_CALENDAR},AGENDA_PERMISSION);
 }
 private void openGridWidgetSettings(){
  android.view.Display d=android.os.Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
  if(d==null||d.getDisplayId()!=android.view.Display.DEFAULT_DISPLAY&&DirectCoverDisplay.current(this)==null){SliverPanel.banner(this,"Unfold to manage Grid Home widgets.");return;}
  startActivity(new Intent(this,CoverGridWidgetSettings.class));
 }
 private void addFavoriteNamesSetting(LinearLayout featured){
  boolean show=prefs.getBoolean("direct_cover_favorite_names",prefs.getBoolean("drawer_labels",true));
  Switch favoriteNames=previewToggle(featured,"Show Favorite names","Direct Cover Favorites · off shows icons only",show);
  favoriteNames.setOnCheckedChangeListener((button,checked)->
   prefs.edit().putBoolean("direct_cover_favorite_names",checked).apply());
 }
 private void settingsHeading(LinearLayout body,String name,String description,boolean compact){
  TextView heading=title(name,compact?25:32,INK);heading.setLetterSpacing(-.025f);
  heading.setAccessibilityHeading(true);body.addView(heading);
  TextView detail=label(description,14,DIM);detail.setLineSpacing(0,1.16f);
  detail.setPaddingRelative(0,dp(5),0,dp(14));body.addView(detail);
 }
 private TextView settingsSection(LinearLayout body,String name){
  TextView section=title(name,11,DIM);section.setLetterSpacing(.085f);
  section.setPaddingRelative(0,dp(SettingsRhythm.SECTION),0,dp(5));section.setAccessibilityHeading(true);body.addView(section);return section;
 }
 private void interfaceFontSettings(){
  final int[] font={SliverFonts.choice(this)};
  LinearLayout body=customizePanel("Font","Changes app text on the cover and in Sliver. Your clock keeps its own style.",new Runnable(){public void run(){
   prefs.edit().putInt(SliverFonts.PREF,font[0]).apply();
   CoverWidget.refreshAll(MainActivity.this);
   backFromCustomization();
  }});
  LinearLayout preview=panel();preview.setPadding(dp(14),dp(6),dp(14),dp(6));body.addView(preview);
  final TextView heading=label("Favorites",12,accentColor());heading.setPadding(0,dp(6),0,dp(8));preview.addView(heading);
  final TextView names=label("Messenger    ·    Spotify",17,INK);names.setSingleLine(true);names.setEllipsize(TextUtils.TruncateAt.END);
  names.setPadding(0,0,0,dp(6));preview.addView(names);
  final Runnable sample=new Runnable(){public void run(){
   heading.setTypeface(SliverFonts.face(MainActivity.this,font[0],600));
   names.setTypeface(SliverFonts.face(MainActivity.this,font[0],400));
  }};
  sample.run();
  android.widget.RadioGroup choices=previewChoices(body,SliverFonts.NAMES,font[0]);
  for(int i=0;i<choices.getChildCount();i++){
   View child=choices.getChildAt(i);
   if(child instanceof TextView)((TextView)child).setTypeface(SliverFonts.face(this,i,400));
  }
  choices.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){font[0]=SliverFonts.valid(id-1);sample.run();}
  });
 }
 private boolean editingAppIcon;
 private void appIconSettings(){
  editingAppIcon=false;
  if(settingsScreen==1)customizationReturnY=settingsScroll==null?0:settingsScroll.getScrollY();
  settingsScreen=3;
  final LinearLayout root=settingsRoot("Appearance",new Runnable(){public void run(){backFromCustomization();}});
  settingsHeading(root,"App icons","Pick an app below to edit its icon.",compactSettings());
  LinearLayout entry=panel();root.addView(entry);
  settingsLink(entry,"◇","Icon style","Pack, icon size, and reset options",this::appIconTools);
  settingsSection(root,"INDIVIDUAL APPS");
  final EditText filter=themeInput("Find an app","",80);
  filter.setSingleLine(true);filter.setMinHeight(dp(48));
  LinearLayout.LayoutParams filterLp=new LinearLayout.LayoutParams(-1,-2);filterLp.bottomMargin=dp(8);root.addView(filter,filterLp);
  final ListView list=new ListView(this);
  list.setDivider(new ColorDrawable(SliverTheme.rule(themeSurface())));list.setDividerHeight(dp(1));
  root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  final ArrayList<App> matches=new ArrayList<>();
  final SystemIcons icons=new SystemIcons(this);
  final android.widget.BaseAdapter adapter=new android.widget.BaseAdapter(){
   public int getCount(){return matches.size();}
   public Object getItem(int position){return matches.get(position);}
   public long getItemId(int position){return position;}
   public View getView(int position,View convert,android.view.ViewGroup parent){
    final App app=matches.get(position);ComponentName component=ComponentName.unflattenFromString(app.key);
    LinearLayout row=new LinearLayout(MainActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(53));
    row.setPadding(dp(9),0,dp(9),0);
    ImageView preview=new ImageView(MainActivity.this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
    preview.setImageDrawable(icons.drawable(component,app.info));preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.addView(preview,new LinearLayout.LayoutParams(dp(29),dp(29)));
    TextView name=label(app.label,15,INK);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);name.setPadding(dp(12),0,dp(6),0);
    row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
    if(AppIconOverrides.exists(MainActivity.this,component))row.addView(label("Custom",12,accentColor()));
    return row;
   }
  };
  list.setAdapter(adapter);
  TextView empty=label("",14,DIM);empty.setGravity(Gravity.CENTER);empty.setPaddingRelative(dp(12),dp(12),dp(12),dp(12));
  empty.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));list.setEmptyView(empty);
  final Runnable refresh=new Runnable(){public void run(){
   String query=normalize(filter.getText().toString());matches.clear();
   for(App app:apps)if(query.isEmpty()||normalize(app.label).contains(query))matches.add(app);
   empty.setText(query.isEmpty()?"No apps are available to edit.":"No apps match. Try a shorter name.");
   adapter.notifyDataSetChanged();
  }};
  redrawWhenTyped(filter,refresh);refresh.run();
  list.setOnItemClickListener(new AdapterView.OnItemClickListener(){public void onItemClick(AdapterView<?> p,View row,int position,long id){
   if(position<0||position>=matches.size())return;
   InputMethodManager ime=getSystemService(InputMethodManager.class);if(ime!=null)ime.hideSoftInputFromWindow(filter.getWindowToken(),0);
   editAppIcon(matches.get(position));
  }});
  root.setFocusableInTouchMode(true);setContentView(root);root.requestFocus();
 }
 private void appIconTools(){
  SettingsSurface surface=new SettingsSurface(this,new PopupStyle(this),"Icon style",
   "Changes Sliver’s icons only. Individual app icons keep their overrides.",this::appIconSettings);
  editingAppIcon=true;settingsScreen=3;
  LinearLayout packCard=surface.group(surface.content,"PACK & SIZE");
  settingsLink(packCard,"◇","App icon size",AppIconSize.label(prefs),new Runnable(){public void run(){appIconSizeSettings();}});
  String packId=prefs.getString(InstalledIconPack.PREF,""),packLabel="Phone icons";
  if(PhoneEditions.icon(packId)>=0)packLabel=PhoneEditions.iconName(packId);
  else if(!packId.isEmpty()){
   try{packLabel=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(packId,0)).toString();}
   catch(android.content.pm.PackageManager.NameNotFoundException unavailable){packLabel="Phone icons · selected pack unavailable";}
  }
  settingsLink(packCard,"◇","Icon pack",packLabel,new Runnable(){public void run(){chooseIconPack();}});
  final int overrideCount=AppIconOverrides.count(this);
  LinearLayout maintenance=surface.group(surface.content,"MAINTENANCE");
  settingsLink(maintenance,"↻","Refresh pack icons","Reload artwork without removing custom icons",new Runnable(){
   public void run(){
    reloadAppIconArtwork();
    appIconSettings();
    SliverPanel.banner(MainActivity.this,"App icons refreshed.");
   }
  });
  rule(maintenance);
  String overrideLabel=overrideCount<0?"Check your custom icons":overrideCount==0?"No Sliver overrides":overrideCount==1?"1 custom icon":overrideCount+" custom icons";
  settingsLink(maintenance,"↺","Reset all custom icons",overrideLabel,new Runnable(){
   public void run(){confirmResetAppIcons();}
  });
 }
 private void reloadAppIconArtwork(){
  InstalledIconPack.invalidate();
  systemIcons=new SystemIcons(this);
  CoverWidget.refreshAll(this);
  if(DirectCoverService.active())DirectCoverStartup.restart(this);
 }
 private void confirmResetAppIcons(){
  final int count=AppIconOverrides.count(this);
  if(count<=0){
   SliverPanel.banner(this,count==0?"No Sliver custom icons to reset. To reload the pack, use Refresh pack icons.":"Couldn’t read your custom icons.");
   return;
  }
  String what=count==1?"your custom icon":"all "+count+" custom icons";
  String text="Remove "+what+"? Sliver will use the selected icon pack, with phone icons where needed. Your pack and icon size won’t change.";
  SliverPanel.show(this,"Reset custom icons?",text,true,
   new SliverPanel.Action("Cancel",false,null),
   SliverPanel.Action.destructive("Reset all",new Runnable(){public void run(){
    IconOverrideFiles.Result result=AppIconOverrides.clearAll(MainActivity.this);
    if(result.cleared>0)reloadAppIconArtwork();
    appIconSettings();
    String message=result.success()?(result.cleared==0?"No custom icons to reset.":result.cleared==1?"Custom icon reset.":result.cleared+" custom icons reset.")
      :result.remaining<0?"Couldn’t reset custom icons.":result.remaining==1?"One custom icon couldn’t be reset.":result.remaining+" custom icons couldn’t be reset.";
    SliverPanel.banner(MainActivity.this,message);
   }}));
 }
 private void chooseIconPack(){
  editingAppIcon=true;
  final ArrayList<InstalledIconPack.Entry> packs=InstalledIconPack.discover(this);
  for(int i=PhoneEditions.IDS.length-1;i>=0;i--)packs.add(0,new InstalledIconPack.Entry(PhoneEditions.IDS[i],PhoneEditions.iconName(PhoneEditions.IDS[i])));
  final String active=prefs.getString(InstalledIconPack.PREF,"");
  final String[] selection={active};
  int selected=0;
  final String[] labels=new String[packs.size()+1];labels[0]="Phone icons";
  for(int i=0;i<packs.size();i++){
   InstalledIconPack.Entry entry=packs.get(i);labels[i+1]=entry.label;
   for(int j=0;j<packs.size();j++)if(j!=i&&entry.label.equals(packs.get(j).label)){labels[i+1]+=" · "+entry.id;break;}
   if(entry.id.equals(active))selected=i+1;
  }
  if(selected==0)selection[0]="";
  LinearLayout body=customizePanel("Icon pack","Choose a built-in style or an installed pack. Individual icons still override it.",new Runnable(){public void run(){
   if(!selection[0].isEmpty()&&PhoneEditions.icon(selection[0])<0&&InstalledIconPack.load(MainActivity.this,selection[0])==null){
    SliverPanel.banner(MainActivity.this,"This pack doesn’t contain a supported appfilter.");return;
   }
   prefs.edit().putString(InstalledIconPack.PREF,selection[0]).apply();
   reloadAppIconArtwork();appIconSettings();
  }});
  header(body,"Icon preview");
  final LinearLayout preview=panel();preview.setOrientation(LinearLayout.HORIZONTAL);preview.setGravity(Gravity.CENTER_VERTICAL);
  preview.setPadding(dp(8),dp(7),dp(8),dp(7));body.addView(preview,new LinearLayout.LayoutParams(-1,dp(85)));
  final TextView info=label("",12,DIM);info.setPadding(0,dp(7),0,dp(8));body.addView(info);
  final Runnable redraw=new Runnable(){public void run(){
   SystemIcons images=new SystemIcons(MainActivity.this,selection[0]);
   preview.removeAllViews();
   ArrayList<App> samples=new ArrayList<>();
   if(!selection[0].isEmpty()&&PhoneEditions.icon(selection[0])<0){
    for(App app:apps){
     if(images.packDrawable(ComponentName.unflattenFromString(app.key))!=null)samples.add(app);
     if(samples.size()>=4)break;
    }
   }
   int mapped=samples.size();
   for(App app:apps){if(samples.size()>=4)break;if(!samples.contains(app))samples.add(app);}
   for(App app:samples){
    LinearLayout col=new LinearLayout(MainActivity.this);col.setGravity(Gravity.CENTER);col.setOrientation(LinearLayout.VERTICAL);
    preview.addView(col,new LinearLayout.LayoutParams(0,-1,1));
    ImageView icon=new ImageView(MainActivity.this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    icon.setImageDrawable(images.drawable(ComponentName.unflattenFromString(app.key),app.info));
    col.addView(icon,new LinearLayout.LayoutParams(dp(31),dp(31)));
    TextView appLabel=label(app.label,11,INK);appLabel.setGravity(Gravity.CENTER);appLabel.setSingleLine(true);appLabel.setEllipsize(TextUtils.TruncateAt.END);
    col.addView(appLabel,new LinearLayout.LayoutParams(-1,dp(24)));
   }
   info.setText(packs.isEmpty()?"No compatible packs are installed. Install an Android launcher icon pack, then reopen this screen.":
    selection[0].isEmpty()?"Using icons supplied by your phone.":
    PhoneEditions.icon(selection[0])>=0?"Styles every app locally. Your custom icons still take priority.":
    mapped==0?"No matching icons found on this phone. Unmatched apps use phone icons.":
    "Apps missing from the pack keep their phone icons.");
  }};
  previewChoices(body,labels,selected).setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){
    if(id>0&&id<=labels.length){selection[0]=id==1?"":packs.get(id-2).id;redraw.run();}
   }
  });
  redraw.run();
 }
 private void editAppIcon(final App app){
  final ComponentName component=ComponentName.unflattenFromString(app.key);
  if(component==null)return;
  editingAppIcon=true;
  final boolean[] reset={false};
  final Bitmap[] picked={null};
  final SystemIcons icons=new SystemIcons(this);
  LinearLayout body=customizePanel(app.label,"Preview your icon before applying. Sliver won’t change your phone’s home screen.",new Runnable(){public void run(){
   if((reset[0]||picked[0]!=null)&&!AppIconOverrides.save(MainActivity.this,component,reset[0]?null:picked[0])){
    SliverPanel.banner(MainActivity.this,"Couldn’t save that icon.");return;
   }
   coverPhotoResult=null;
   systemIcons=new SystemIcons(MainActivity.this);CoverWidget.refreshAll(MainActivity.this);appIconSettings();
  }});
  final ImageView sample=new ImageView(this);sample.setScaleType(ImageView.ScaleType.FIT_CENTER);
  sample.setImageDrawable(icons.drawable(component,app.info));sample.setContentDescription(app.label+" icon preview");
  LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(64),dp(64));size.setMargins(dp(10),dp(8),0,dp(14));body.addView(sample,size);
  settingsLink(body,"+","Choose image","Transparent PNGs work well",new Runnable(){public void run(){
   coverPhotoResult=new CoverPhotoResult(){public void accept(Bitmap bitmap){picked[0]=bitmap;reset[0]=false;sample.setImageBitmap(bitmap);}};
   try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK_COVER_PHOTO);}
   catch(RuntimeException unavailable){coverPhotoResult=null;SliverPanel.banner(MainActivity.this,"Open Sliver unfolded to pick an icon.");}
  }});
  settingsLink(body,"↺","Use default icon","Use the selected pack or phone icon",new Runnable(){public void run(){
   coverPhotoResult=null;picked[0]=null;reset[0]=true;sample.setImageDrawable(icons.defaultDrawable(component,app.info));
  }});
 }
 private String appVersion(){
  try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
  catch(android.content.pm.PackageManager.NameNotFoundException missing){return "";}
 }
 private void addSettingsPreview(LinearLayout body){
  header(body,"Cover preview");
  SettingsPreview coverPreview=new SettingsPreview(this);body.addView(coverPreview,new LinearLayout.LayoutParams(-1,dp(201)));
  showCoverPreview(coverPreview,prefs.getBoolean("widget_clock_enabled",true),prefs.getInt(CoverWidget.CLOCK_SKIN,0));
  TextView sample=label("Sample wallpaper and event",11,DIM);
  sample.setPadding(dp(3),dp(6),0,0);body.addView(sample);
 }
 private void refreshSettings(){if(settingsScreen==1)openSettings(settingsScroll==null?0:settingsScroll.getScrollY());}
 private ArrayList<SettingsPreview.Item> previewPins(Iterable<String> keys){
  ArrayList<SettingsPreview.Item> items=new ArrayList<>();
  for(String key:keys)for(App app:apps)if(key.equals(app.key)){
   android.graphics.drawable.Drawable icon=items.size()<4&&systemIcons!=null?systemIcons.drawable(ComponentName.unflattenFromString(key),app.info):null;
   items.add(new SettingsPreview.Item(app.label,icon));break;
  }
  return items;
 }
 private ArrayList<SettingsPreview.Item> drawerSample(java.util.Set<String> hidden){
  ArrayList<SettingsPreview.Item> sample=new ArrayList<>();
  for(App app:apps){
   if(hidden.contains(app.info.activityInfo.packageName)&&!pins.contains(app.key))continue;
   android.graphics.drawable.Drawable icon=systemIcons==null?null:systemIcons.drawable(ComponentName.unflattenFromString(app.key),app.info);
   sample.add(new SettingsPreview.Item(app.label,icon));if(sample.size()==3)break;
  }
  return sample;
 }
 private java.util.Set<String> savedCoverAllowlist(){
  return prefs.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet());
 }
 private ArrayList<String> coverPins(boolean only,java.util.Set<String> allowed){
  ArrayList<String> keep=new ArrayList<>();
  for(String key:pins){
   ComponentName app=ComponentName.unflattenFromString(key);
   if(app!=null&&CoverAllowlist.allows(only,allowed,app.getPackageName()))keep.add(key);
  }
  return keep;
 }
 private ArrayList<SettingsPreview.Item> savedCoverPins(){
  return previewPins(coverPins(prefs.getBoolean(CoverAllowlist.ENABLED,false),savedCoverAllowlist()));
 }
 private ArrayList<SettingsPreview.Item> coverDrawerPreview(boolean only,java.util.Set<String> allowed){
  if(!only)return drawerSample(prefs.getStringSet("hidden_cover_packages",java.util.Collections.<String>emptySet()));
  ArrayList<SettingsPreview.Item> sample=new ArrayList<>();
  for(App app:apps)if(allowed.contains(app.info.activityInfo.packageName)){
   if(sample.size()==4)break;
   sample.add(new SettingsPreview.Item(app.label,systemIcons==null?null:systemIcons.drawable(ComponentName.unflattenFromString(app.key),app.info)));
  }
  return sample;
 }
 private void showCoverPreview(SettingsPreview preview,boolean visible,int skin){
  showCoverPreview(preview,visible,skin,CoverWidget.batteryMode(this),WidgetStatus.agendaEnabled(this));
 }
 private void showCoverPreview(SettingsPreview preview,boolean visible,int skin,int battery,boolean agenda){
  boolean direct=settingsPage!=SETTINGS_WIDGET;
  preview.setDirectCover(direct);
  preview.show(SettingsPreview.COVER,visible,skin,direct&&prefs.getBoolean("direct_cover_favorite_names",prefs.getBoolean("drawer_labels",true)),prefs.getBoolean("compact_rows",false),savedCoverPins(),
   battery==2?null:WidgetStatus.battery(this),agenda,null);
 }
 private void showStatusPreview(SettingsPreview preview,int battery,boolean agenda){
  showCoverPreview(preview,prefs.getBoolean("widget_clock_enabled",true),prefs.getInt(CoverWidget.CLOCK_SKIN,0),battery,agenda);
 }
 private void backFromCustomization(){
  wallpaperChoiceGeneration++;stagedWallpaper=null;coverPhotoResult=null;
  if(editingAppIcon){appIconSettings();return;}
  returnFromSettingsLeaf(customizationReturnY);
 }
 private void returnFromSettingsLeaf(int y){
  if(InnerSurface.is(this)){finish();return;}
  if(fromSettingsFind){fromSettingsFind=false;settingsPage=SETTINGS_HOME;openSettings(0,-1);}
  else openSettings(y,-1);
 }
 private LinearLayout customizePanel(String title,String description,final Runnable save){
  boolean entering=settingsScreen==1;
  if(entering)customizationReturnY=settingsScroll==null?0:settingsScroll.getScrollY();
  settingsScreen=3;
  LinearLayout root=settingsRoot("Sliver settings",this::backFromCustomization);
  ScrollView scroller=new ScrollView(this);scroller.setFillViewport(false);scroller.setVerticalScrollBarEnabled(false);
  LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
  boolean compact=compactSettings();int inset=dp(SettingsRhythm.contentInset(compact));
  body.setPaddingRelative(inset,dp(SettingsRhythm.PAGE_TOP),inset,dp(SettingsRhythm.PAGE_BOTTOM));
  settingsHeading(body,title,description,compact);
  scroller.addView(body);root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));
  PopupStyle controls=new PopupStyle(this);
  SettingsSurface.footer(root,controls,inset,"Cancel",this::backFromCustomization,"Apply changes",save).setTag("customization_apply");
  if(android.os.Build.VERSION.SDK_INT>=28)scroller.setAccessibilityPaneTitle(title);
  root.setFocusableInTouchMode(true);setContentView(root);root.requestFocus();
  if(entering)SliverMotion.page(scroller,true);return body;
 }
 private LinearLayout editorSection(LinearLayout host,String title,String caption,boolean expanded){
  LinearLayout frame=panel();LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(-1,-2);
  space.topMargin=dp(10);host.addView(frame,space);
  LinearLayout row=settingsRow(frame,"",title,caption);row.removeViewAt(0);
  SliverGlyph arrow=new SliverGlyph(this,SliverGlyph.FORWARD,DIM);
  arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  row.addView(arrow,new LinearLayout.LayoutParams(dp(28),dp(44)));
  LinearLayout detail=new LinearLayout(this);detail.setOrientation(LinearLayout.VERTICAL);
  detail.setPaddingRelative(dp(10),dp(3),dp(10),dp(10));frame.addView(detail);
  java.util.function.Consumer<Boolean> describe=on->{
   row.setContentDescription(title+(on?", expanded. ":", collapsed. ")+caption);
   arrow.setRotation(on?-90f:90f);
  };
  final boolean[] open={expanded};detail.setVisibility(expanded?View.VISIBLE:View.GONE);describe.accept(expanded);
  row.setFocusable(true);row.setDefaultFocusHighlightEnabled(true);
  SliverPress.control(row,false,v->{
   boolean on=open[0]=!open[0];
   SliverMotion.disclosure(detail,on);describe.accept(on);
  });
  return detail;
 }
 private void editorPreview(LinearLayout host,View view,int height,String title){
  LinearLayout card=editorSection(host,title,"Sample content · changes here aren’t saved until you apply",true);
  card.addView(view,new LinearLayout.LayoutParams(-1,dp(height)));
 }
 private Switch previewToggle(LinearLayout body,String title,String caption,boolean check){
  LinearLayout row=settingsRow(body,"",title,caption);
  row.removeViewAt(0);
  final Switch toggle=new Switch(this);toggle.setChecked(check);toggle.setContentDescription(title);
  toggle.setThumbTintList(new android.content.res.ColorStateList(
   new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{accentColor(),DIM}));
  toggle.setTrackTintList(new android.content.res.ColorStateList(
   new int[][]{{android.R.attr.state_checked},new int[]{}},
   new int[]{SliverTheme.mix(SliverTheme.card(themeSurface()),accentColor(),45),SliverTheme.rule(themeSurface())}));
  toggle.setMinHeight(dp(SettingsRhythm.TARGET));row.addView(toggle,new LinearLayout.LayoutParams(-2,-2));
  row.setOnClickListener(v->{if(toggle.isEnabled())toggle.toggle();});return toggle;
 }
 private android.widget.RadioGroup previewChoices(LinearLayout body,String[] entries,int chosen){
  android.widget.RadioGroup group=new android.widget.RadioGroup(this);
  group.setPaddingRelative(dp(10),dp(4),dp(10),dp(4));group.setBackground(shade(SliverTheme.card(themeSurface()),SettingsRhythm.CORNER));
  for(int i=0;i<entries.length;i++){
   android.widget.RadioButton button=new android.widget.RadioButton(this);
   button.setId(i+1);button.setText(entries[i]);button.setTextColor(INK);button.setTextSize(14);button.setMinHeight(dp(SettingsRhythm.TARGET));button.setPaddingRelative(dp(2),dp(6),dp(5),dp(6));
   button.setButtonTintList(new android.content.res.ColorStateList(
    new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{accentColor(),DIM}));
   button.setDefaultFocusHighlightEnabled(true);
   group.addView(button,new android.widget.RadioGroup.LayoutParams(-1,-2));
  }
  group.check(chosen+1);body.addView(group);return group;
 }
 private EditText themeInput(String hint,String value,int length){
  EditText input=new EditText(this);input.setSingleLine(true);input.setHint(hint);input.setContentDescription(hint);
  input.setText(value);input.setTextSize(14);input.setTextColor(INK);input.setHintTextColor(DIM);
  input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(length)});
  input.setPadding(dp(12),0,dp(12),0);input.setBackground(shade(SliverTheme.card(themeSurface()),12));return input;
 }
 private void redrawWhenTyped(EditText input,final Runnable redraw){
  input.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int st,int count,int after){}
   public void onTextChanged(CharSequence s,int st,int before,int count){redraw.run();}
   public void afterTextChanged(Editable e){}
  });
 }

 private void settingsTabs(LinearLayout strip,String[] labels,final View[] pages,int initial,final java.util.function.IntConsumer onTab){
  strip.setGravity(Gravity.CENTER_VERTICAL);strip.setBackground(shade(SliverTheme.card(themeSurface()),14));
  final TextView[] buttons=new TextView[labels.length];
  final int[] selected={initial};
  final Runnable draw=new Runnable(){public void run(){
   for(int i=0;i<pages.length;i++){
    boolean active=i==selected[0];pages[i].setVisibility(active?View.VISIBLE:View.GONE);
    buttons[i].setSelected(active);buttons[i].setTextColor(active?0xff152132:DIM);
    buttons[i].setBackground(active?shade(accentColor(),11):null);
   }
   if(onTab!=null)onTab.accept(selected[0]);
  }};
  for(int i=0;i<labels.length;i++){
   final int tab=i;
   TextView option=title(labels[i],13,INK);option.setGravity(Gravity.CENTER);option.setMinHeight(dp(48));option.setMaxLines(2);option.setFocusable(true);option.setDefaultFocusHighlightEnabled(true);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));strip.addView(option,lp);
   buttons[i]=option;touchFeedback(option);option.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    selected[0]=tab;draw.run();
   }});
  }
  draw.run();
 }
 private LinearLayout settingsPage(LinearLayout parent){
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
  page.setPadding(0,dp(8),0,dp(8));parent.addView(page,new LinearLayout.LayoutParams(-1,-2));return page;
 }
 private void settingsPreviewDock(LinearLayout body,View preview){
  // Keep previews in the same scroll surface, with a visible way to reclaim space.
  LinearLayout.LayoutParams dock=new LinearLayout.LayoutParams(-1,-2);dock.bottomMargin=dp(12);
  body.addView(preview,dock);
  if(!(preview instanceof LinearLayout))return;
  LinearLayout stack=(LinearLayout)preview;
  View sample=stack.getChildAt(0);if(sample==null)return;
  stack.removeView(sample);LinearLayout.LayoutParams sampleSize=(LinearLayout.LayoutParams)sample.getLayoutParams();
  LinearLayout previewFrame=new LinearLayout(this);previewFrame.setOrientation(LinearLayout.VERTICAL);
  stack.addView(previewFrame,0,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout previewArea=editorSection(previewFrame,"Live preview","Sample only · apply to save",true);
  previewArea.addView(sample,sampleSize);
 }
 private LinearLayout optionGridRow(LinearLayout grid,int position){
  if((position&1)!=0)return (LinearLayout)grid.getChildAt(grid.getChildCount()-1);
  LinearLayout row=new LinearLayout(this);grid.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 private void gridOption(LinearLayout row,View child){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(2),dp(2),dp(4));row.addView(child,lp);
 }
 private void tileState(LinearLayout tile,boolean selected){
  GradientDrawable fill=shade(SliverTheme.card(themeSurface()),14);
  if(selected)fill.setStroke(dp(2),accentColor());
  tile.setBackground(fill);tile.setSelected(selected);
 }
 private LinearLayout themeTile(String name,int raw,int surface,int finish,int opacity,boolean tint,int clock){
  LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);
  tile.setPadding(dp(6),dp(6),dp(6),dp(5));tileState(tile,false);touchFeedback(tile);
  ThemeSample miniature=new ThemeSample(this,raw,surface,finish,opacity,tint);miniature.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  tile.addView(miniature,new LinearLayout.LayoutParams(-1,dp(57)));
  TextView label=title(name,12,INK);label.setGravity(Gravity.CENTER);label.setMaxLines(2);
  label.setPadding(dp(2),dp(3),dp(2),0);label.setMinHeight(dp(27));tile.addView(label,new LinearLayout.LayoutParams(-1,-2));
  TextView detail=label(CoverClockStyle.known(clock)?CoverClockStyle.name(clock):"Keeps current clock",11,DIM);
  detail.setGravity(Gravity.CENTER);detail.setMinHeight(dp(19));detail.setMaxLines(1);
  tile.addView(detail,new LinearLayout.LayoutParams(-1,-2));
  return tile;
 }
 private android.widget.RadioGroup themeStripChoices(LinearLayout page,String[] entries,int selected,int[] swatches){
  android.widget.HorizontalScrollView scroll=new android.widget.HorizontalScrollView(this);
  scroll.setHorizontalScrollBarEnabled(false);scroll.setClipToPadding(false);
  final android.widget.RadioGroup group=new android.widget.RadioGroup(this);
  group.setOrientation(LinearLayout.HORIZONTAL);
  for(int i=0;i<entries.length;i++){
   final android.widget.RadioButton chip=new android.widget.RadioButton(this);chip.setId(i+1);
   chip.setText(entries[i]);chip.setTextColor(INK);chip.setTextSize(13);chip.setSingleLine();chip.setMinHeight(dp(48));
   chip.setPadding(dp(2),0,dp(10),0);chip.setCompoundDrawablePadding(dp(6));chip.setBackground(shade(SliverTheme.card(themeSurface()),12));
   chip.setButtonTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{accentColor(),DIM}));
   if(swatches!=null&&i<swatches.length){
    GradientDrawable dot=shade(swatches[i],6);dot.setStroke(dp(1),SliverTheme.rule(themeSurface()));
    dot.setBounds(0,0,dp(16),dp(16));chip.setCompoundDrawablesRelative(null,null,dot,null);
   }
   android.widget.RadioGroup.LayoutParams lp=new android.widget.RadioGroup.LayoutParams(-2,-2);lp.setMarginEnd(dp(6));group.addView(chip,lp);
  }
  group.check(selected+1);scroll.addView(group);page.addView(scroll,new LinearLayout.LayoutParams(-1,-2));return group;
 }
 private int themePresetOpacity(int preset){
  return SliverTheme.presetOpacity(preset);
 }
 private void coverProfiles(){
  final ArrayList<CoverProfiles.Profile> profiles=CoverProfiles.read(prefs);
  final EditText name=themeInput("New profile name","",28);
  LinearLayout body=customizePanel("Cover Profiles","Save a cover layout and switch between setups. Notes, permissions, and notification privacy stay the same.",new Runnable(){public void run(){
   String value=name.getText().toString().trim();
   if(value.isEmpty()){name.requestFocus();SliverPanel.banner(MainActivity.this,"Name this profile first.");return;}
   if(!CoverProfiles.save(MainActivity.this,prefs,value)){
    SliverPanel.banner(MainActivity.this,profiles.size()>=CoverProfiles.MAX?"Delete a profile to save another.":"Couldn’t save this layout.");return;
   }
   InputMethodManager input=getSystemService(InputMethodManager.class);if(input!=null)input.hideSoftInputFromWindow(name.getWindowToken(),0);
   coverProfiles();SliverPanel.banner(MainActivity.this,"Profile saved.");
  }});
  TextView apply=((View)body.getParent().getParent()).findViewWithTag("customization_apply");
  if(apply!=null)apply.setText("Save current layout");
  LinearLayout again=panel();body.addView(again);
  header(again,"CURRENT COVER");
  SettingsPreview current=new SettingsPreview(this);
  again.addView(current,new LinearLayout.LayoutParams(-1,dp(120)));
  showCoverPreview(current,prefs.getBoolean("widget_clock_enabled",true),prefs.getInt(CoverWidget.CLOCK_SKIN,0));
  again.addView(name,new LinearLayout.LayoutParams(-1,dp(49)));
  header(body,"SAVED LAYOUTS");
  if(profiles.isEmpty())body.addView(label("Try Work, Weekend, or a setup with a different clock.",13,DIM));
  for(final CoverProfiles.Profile layout:profiles){
   LinearLayout card=panel();body.addView(card);
   settingsLink(card,"▱",layout.name,CoverClockStyle.name(layout.number("cover_clock_skin",0))+" · "+layout.pins().size()+" favorites",new Runnable(){public void run(){
    SliverPanel.show(MainActivity.this,"Switch to "+layout.name+"?","If you want to keep your current layout, save it as a profile first.",false,
     new SliverPanel.Action("Cancel",false,null),new SliverPanel.Action("Switch",true,new Runnable(){public void run(){
      if(!CoverProfiles.apply(MainActivity.this,prefs,layout)){SliverPanel.banner(MainActivity.this,"Couldn’t switch layouts.");return;}
      pins.clear();pins.addAll(layout.pins());systemIcons=new SystemIcons(MainActivity.this);scan();
      CoverWidget.refreshAll(MainActivity.this);backFromCustomization();SliverPanel.banner(MainActivity.this,"Switched to "+layout.name+".");
     }}));
   }});
   SettingsPreview sample=new SettingsPreview(this);
   int surface=SliverTheme.surface(layout.number("theme_surface",0));
   sample.setTheme(layout.number("theme_accent",SliverTheme.SILVER),layout.flag("theme_tint_clock",false),surface,
    layout.number("theme_cover_backdrop",0),layout.number("theme_cover_opacity",100),CoverProfiles.artwork(this,layout));
   sample.setHaloDesign(layout.number(WallpaperHalo.STYLE,0));
   sample.setHaloPreview(layout.flag("widget_halo_enabled",false),layout.number("widget_halo_intensity",48));
   sample.setBatteryPreview(layout.flag("widget_battery_inline",true),layout.flag("widget_battery_details",true));
   sample.setClockOnly(true);
   sample.show(SettingsPreview.COVER,layout.flag("widget_clock_enabled",true),layout.number("cover_clock_skin",0),layout.flag("direct_cover_favorite_names",false),
    layout.flag("compact_rows",false),previewPins(layout.pins()),layout.number("widget_battery_mode",0)==2?null:WidgetStatus.battery(this),WidgetStatus.agendaEnabled(this),null);
   card.addView(sample,new LinearLayout.LayoutParams(-1,dp(102)));
   settingsLink(card,"×","Remove profile","Doesn’t change your current cover",new Runnable(){public void run(){
    SliverPanel.show(MainActivity.this,"Remove "+layout.name+"?",null,false,new SliverPanel.Action("Cancel",false,null),
     SliverPanel.Action.destructive("Remove",new Runnable(){public void run(){
      if(CoverProfiles.remove(MainActivity.this,prefs,layout))coverProfiles();
      else SliverPanel.banner(MainActivity.this,"Couldn’t remove this profile.");
     }}));
   }});
  }
 }
 private void themeSettings(){
  final int custom=SliverTheme.SURFACES.length,saved=prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),savedSurface=themeSurface();
  final int[] choice={SliverTheme.preset(saved)}, panelChoice={SliverTheme.customSurface(savedSurface)?custom:savedSurface},
   finish={SliverTheme.finish(prefs.getInt(SliverTheme.COVER_KEY,0))},opacity={SliverTheme.opacity(prefs.getInt(SliverTheme.OPACITY_KEY,100))};
  final boolean[] tint={prefs.getBoolean(SliverTheme.TINT_KEY,false)};
  final int[] themeClock={CoverClockStyle.valid(prefs.getInt(CoverWidget.CLOCK_SKIN,CoverClockStyle.CLASSIC))};
  final String currentPack=prefs.getString(InstalledIconPack.PREF,"");
  final String[] themePack={currentPack};
  final int[] themeFont={SliverFonts.choice(this)},themeFrost={CoverPopupEdge.transparency(this)};
  final boolean[] themeBackground={false};
  final boolean clockVisible=prefs.getBoolean("widget_clock_enabled",true);
  final Bitmap[] photo={null};
  final EditText hex=themeInput("Accent hex color",SliverTheme.hex(saved),7);
  final EditText background=themeInput("Panel hex color",SliverTheme.hex(SliverTheme.customSurface(savedSurface)?savedSurface:SliverTheme.background(savedSurface)),7);
  final EditText name=themeInput("Theme name (optional)","",28);
  final ArrayList<ThemeLibrary.Recipe> stored=ThemeLibrary.read(prefs.getString(ThemeLibrary.KEY,""));
  LinearLayout body=customizePanel("Cover themes",compactSettings()?"Preview first, then tap Apply.":"Preview a preset or mix its parts in Customize. Your Favorites and saved photo are never deleted.",new Runnable(){public void run(){
   Integer color=choice[0]<SliverTheme.COLORS.length?Integer.valueOf(SliverTheme.COLORS[choice[0]]):SliverTheme.parse(hex.getText().toString());
   Integer surface=panelChoice[0]<custom?Integer.valueOf(panelChoice[0]):SliverTheme.parse(background.getText().toString());
   if(color==null||surface==null){SliverPanel.banner(MainActivity.this,"Enter a six-digit hex color, like #9CB5FF.");return;}
   if(finish[0]==SliverTheme.PHOTO&&photo[0]==null&&WidgetWallpaper.load(MainActivity.this)==null){
    SliverPanel.banner(MainActivity.this,"Choose a photo first, or switch to Transparent.");return;
   }
   String named=ThemeLibrary.clean(name.getText().toString());
   if(!named.isEmpty()&&!ThemeLibrary.save(stored,new ThemeLibrary.Recipe(named,color,surface,finish[0],opacity[0],tint[0],themeClock[0],themePack[0],themeFont[0],themeFrost[0]))){
    SliverPanel.banner(MainActivity.this,"You can save up to eight themes. Remove one from the Saved tab.");return;
   }
   if(finish[0]==SliverTheme.PHOTO&&photo[0]!=null&&!WidgetWallpaper.save(MainActivity.this,photo[0])){
    SliverPanel.banner(MainActivity.this,"Couldn’t save the cover photo.");return;
   }
   SharedPreferences.Editor themeWrite=prefs.edit().putInt(SliverTheme.ACCENT_KEY,color).putInt(SliverTheme.SURFACE_KEY,surface).putInt(SliverTheme.COVER_KEY,finish[0])
    .putInt(SliverTheme.OPACITY_KEY,opacity[0]).putBoolean(SliverTheme.TINT_KEY,tint[0])
    .putInt(CoverWidget.CLOCK_SKIN,themeClock[0]).putString(ThemeLibrary.KEY,ThemeLibrary.write(stored))
    .putString(InstalledIconPack.PREF,themePack[0]).putInt(SliverFonts.PREF,themeFont[0]).putInt(CoverPanelOpacity.KEY,themeFrost[0]);
   if(themeBackground[0])themeWrite.putInt(DirectCoverWallpaper.SELECTED,DirectCoverWallpapers.THEME);
   themeWrite.apply();systemIcons=new SystemIcons(MainActivity.this);
   if(DirectCoverStartup.enabled(MainActivity.this))DirectCoverStartup.restart(MainActivity.this);
   InputMethodManager ime=getSystemService(InputMethodManager.class);if(ime!=null)ime.hideSoftInputFromWindow(name.getWindowToken(),0);
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(LinearLayout.VERTICAL);
  final SettingsPreview preview=new SettingsPreview(this);dock.addView(preview,new LinearLayout.LayoutParams(-1,dp(compactSettings()?98:126)));
  final LinearLayout sample=new LinearLayout(this);sample.setGravity(Gravity.CENTER_VERTICAL);
  sample.setPadding(dp(11),0,dp(7),0);LinearLayout.LayoutParams sampleLp=new LinearLayout.LayoutParams(-1,dp(33));
  sampleLp.topMargin=dp(4);dock.addView(sample,sampleLp);
  if(compactSettings())sample.setVisibility(View.GONE);
  final TextView example=title("Settings preview",12,INK);sample.addView(example,new LinearLayout.LayoutParams(0,-1,1));
  final TextView marker=title("●",13,INK);marker.setGravity(Gravity.CENTER);sample.addView(marker,new LinearLayout.LayoutParams(dp(30),dp(25)));
  settingsPreviewDock(body,dock);

  final LinearLayout tabs=new LinearLayout(this);
  LinearLayout.LayoutParams tabLp=new LinearLayout.LayoutParams(-1,-2);
  tabLp.topMargin=dp(5);dock.addView(tabs,tabLp);
  final LinearLayout collection=settingsPage(body);
  final LinearLayout customize=settingsPage(body);
  final LinearLayout savedPage=settingsPage(body);
  final ScrollView themeScroll=(ScrollView)body.getParent();
  final LinearLayout familyStrip=new LinearLayout(this);familyStrip.setOrientation(LinearLayout.VERTICAL);
  LinearLayout.LayoutParams familyLp=new LinearLayout.LayoutParams(-1,-2);
  familyLp.topMargin=dp(5);dock.addView(familyStrip,familyLp);
  final java.util.LinkedHashSet<String> themeFilters=new java.util.LinkedHashSet<>(java.util.Arrays.asList(
   "All","Studio Collection","Phone Editions","Cover Editions","Design Editions"));
  themeFilters.addAll(java.util.Arrays.asList(SliverTheme.THEME_FAMILIES));themeFilters.add("Archived");
  final String[] families=themeFilters.toArray(new String[0]);
  final android.widget.RadioGroup familyPicker=themeStripChoices(familyStrip,families,0,null);
  familyPicker.setContentDescription("Filter themes by style");
  settingsTabs(tabs,new String[]{"Presets","Customize","Saved"},new View[]{collection,customize,savedPage},0,new java.util.function.IntConsumer(){public void accept(int group){
   familyStrip.setVisibility(group==0?View.VISIBLE:View.GONE);
   themeScroll.scrollTo(0,0);
  }});
  final ArrayList<LinearLayout> presetTiles=new ArrayList<>();
  final ArrayList<LinearLayout> savedTiles=new ArrayList<>();
  final LinearLayout savedPanel=settingsPage(savedPage);
  final TextView empty=label("No saved themes yet.",13,DIM);savedPanel.addView(empty);
  TextView nameNote=label("Name your current draft to save it when you tap Apply.",12,DIM);
  nameNote.setPadding(0,dp(6),0,dp(5));savedPage.addView(nameNote);savedPage.addView(name,new LinearLayout.LayoutParams(-1,dp(48)));
  LinearLayout style=editorSection(customize,"Clock, icons & font","Choose the details that carry across the cover",true);
  settingsSection(style,"CLOCK FACE");
  final android.widget.RadioGroup clocks=themeStripChoices(style,CoverClockStyle.NAMES,themeClock[0],null);
  clocks.setContentDescription("Clock style for this theme");
  settingsSection(style,"APP ICONS");
  final String[] packChoices=new String[PhoneEditions.IDS.length+2],packIds=new String[packChoices.length];
  packChoices[0]="Current";packIds[0]=currentPack;packChoices[1]="Phone icons";packIds[1]="";
  for(int i=0;i<PhoneEditions.IDS.length;i++){packChoices[i+2]=PhoneEditions.ICONS[i];packIds[i+2]=PhoneEditions.IDS[i];}
  final android.widget.RadioGroup packs=themeStripChoices(style,packChoices,0,null);
  packs.setContentDescription("App icon style");
  TextView iconTip=label("Individual app icons still override this style. Installed packs are under Appearance → App icons.",12,DIM);
  style.addView(iconTip);
  settingsSection(style,"INTERFACE FONT");
  final android.widget.RadioGroup fonts=themeStripChoices(style,SliverFonts.NAMES,themeFont[0],null);
  LinearLayout glass=editorSection(customize,"Wallpaper & frost","Wallpaper source, backdrop, and panel transparency",false);
  settingsSection(glass,"PANEL FROST");
  final TextView frostLabel=label("",12,DIM);glass.addView(frostLabel);
  final SeekBar frost=new SeekBar(this);frost.setMax(CoverPanelOpacity.MAX);frost.setProgress(themeFrost[0]);
  frost.setContentDescription("Panel frost");glass.addView(frost,new LinearLayout.LayoutParams(-1,dp(46)));
  settingsSection(glass,"DIRECT COVER WALLPAPER");
  final Switch editionBackground=previewToggle(glass,"Use the theme’s cover background","Keeps your saved custom photo available under My photo",false);
  editionBackground.setOnCheckedChangeListener((button,on)->themeBackground[0]=on);
  settingsLink(glass,"▧","Change wallpaper","Keep, replace, or remove your own photo",()->{
   startActivity(new Intent(MainActivity.this,DirectCoverWallpaperSettings.class));
  });
  settingsSection(glass,"THEME & WIDGET BACKDROP");
  final android.widget.RadioGroup coverStyle=themeStripChoices(glass,SliverTheme.COVER_FINISHES,finish[0],null);
  final TextView pick=title("Choose widget photo",14,accentColor());pick.setGravity(Gravity.CENTER);
  pick.setBackground(shade(SliverTheme.card(themeSurface()),12));touchFeedback(pick);glass.addView(pick,new LinearLayout.LayoutParams(-1,dp(48)));
  final TextView opacityLabel=label("",12,DIM);glass.addView(opacityLabel,new LinearLayout.LayoutParams(-1,dp(26)));
  final android.widget.SeekBar alpha=new android.widget.SeekBar(this);alpha.setMax(100);alpha.setProgress(opacity[0]);alpha.setContentDescription("Cover backdrop opacity");
  glass.addView(alpha,new LinearLayout.LayoutParams(-1,dp(44)));
  LinearLayout colorsPage=editorSection(customize,"Colors","Accent color, panel color, and clock tint",false);
  settingsSection(colorsPage,"ACCENT COLOR");
  final android.widget.RadioGroup colors=themeStripChoices(colorsPage,SliverTheme.NAMES,choice[0],SliverTheme.COLORS);
  colorsPage.addView(hex,new LinearLayout.LayoutParams(-1,dp(48)));
  final Switch tintSwitch=previewToggle(colorsPage,"Tint the clock","Use your accent color on compatible clock styles",tint[0]);
  settingsSection(colorsPage,"PANEL COLOR");
  String[] surfaces=java.util.Arrays.copyOf(SliverTheme.SURFACES,custom+1);surfaces[custom]="Custom color";
  int[] cards=new int[custom];for(int i=0;i<custom;i++)cards[i]=SliverTheme.card(i);
  final android.widget.RadioGroup panelStyle=themeStripChoices(colorsPage,surfaces,panelChoice[0],cards);
  colorsPage.addView(background,new LinearLayout.LayoutParams(-1,dp(48)));
  TextView contrastNote=label("Custom panel colors are darkened for readable text.",11,DIM);colorsPage.addView(contrastNote);

  final boolean[] adjusting={false};
  final Runnable update=new Runnable(){public void run(){
   if(adjusting[0])return;
   Integer candidate=choice[0]<SliverTheme.COLORS.length?Integer.valueOf(SliverTheme.COLORS[choice[0]]):SliverTheme.parse(hex.getText().toString());
   Integer customColor=panelChoice[0]<custom?Integer.valueOf(panelChoice[0]):SliverTheme.parse(background.getText().toString());
   int raw=candidate==null?saved:candidate,surface=customColor==null?savedSurface:customColor;
   int color=SliverTheme.readable(raw);
   preview.setStudioWallpaper(themeBackground[0]);
   preview.setTheme(raw,tint[0],surface,finish[0],opacity[0],photo[0]);
   showCoverPreview(preview,clockVisible,themeClock[0]);
   example.setText(clockVisible?CoverClockStyle.name(themeClock[0])+" clock":"Clock hidden");
   sample.setBackground(shade(SliverTheme.background(surface),12));example.setTextColor(color);
   marker.setTextColor(color);marker.setBackground(shade(SliverTheme.mix(SliverTheme.card(surface),color,13),9));
   hex.setVisibility(choice[0]==SliverTheme.COLORS.length?View.VISIBLE:View.GONE);
   background.setVisibility(panelChoice[0]==custom?View.VISIBLE:View.GONE);
   pick.setVisibility(finish[0]==SliverTheme.PHOTO?View.VISIBLE:View.GONE);
   boolean visible=finish[0]!=0;alpha.setVisibility(visible?View.VISIBLE:View.GONE);opacityLabel.setVisibility(visible?View.VISIBLE:View.GONE);
   opacityLabel.setText("Opacity  ·  "+opacity[0]+"%");
   frostLabel.setText(themeFrost[0]==0?"Solid panels":"Transparency  ·  "+themeFrost[0]+" of "+CoverPanelOpacity.MAX);
   for(int i=0;i<presetTiles.size();i++)tileState(presetTiles.get(i),candidate!=null&&customColor!=null&&
    candidate==SliverTheme.COLORS[SliverTheme.THEME_ACCENT[i]]&&customColor==SliverTheme.THEME_SURFACE[i]&&
    finish[0]==SliverTheme.THEME_COVER[i]&&opacity[0]==themePresetOpacity(i)&&tint[0]==(i!=0));
   String named=ThemeLibrary.clean(name.getText().toString());
   for(LinearLayout tile:savedTiles)tileState(tile,!named.isEmpty()&&named.equals(tile.getTag()));
  }};
  coverPhotoResult=new CoverPhotoResult(){public void accept(Bitmap bitmap){
   photo[0]=bitmap;coverStyle.check(SliverTheme.PHOTO+1);update.run();
  }};
  pick.setOnClickListener(new View.OnClickListener(){public void onClick(View view){
   Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
   try{startActivityForResult(intent,PICK_COVER_PHOTO);}
   catch(RuntimeException e){SliverPanel.banner(MainActivity.this,"Open Sliver unfolded to choose a photo.");}
  }});
  alpha.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar seek){}
   public void onStopTrackingTouch(android.widget.SeekBar seek){}
   public void onProgressChanged(android.widget.SeekBar seek,int value,boolean manual){
    int surface=panelChoice[0]<custom?panelChoice[0]:savedSurface;
    boolean changed=SliverTheme.lightCover(surface,finish[0],opacity[0])!=SliverTheme.lightCover(surface,finish[0],value);
    opacity[0]=value;
    if(adjusting[0])return;
    if(changed)update.run();
    else{opacityLabel.setText("Opacity  ·  "+value+"%");preview.updateOpacity(value);for(LinearLayout tile:presetTiles)tileState(tile,false);}
   }
  });
  clocks.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){
    if(id>0){themeClock[0]=CoverClockStyle.valid(id-1);update.run();}
   }
  });
  colors.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0){choice[0]=id-1;update.run();}}
  });
  panelStyle.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0){panelChoice[0]=id-1;update.run();}}
  });
  coverStyle.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0){finish[0]=id-1;update.run();}}
  });
  tintSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton button,boolean checked){tint[0]=checked;update.run();}
  });
  packs.setOnCheckedChangeListener((group,id)->{if(id>0&&id<=packIds.length){themePack[0]=packIds[id-1];update.run();}});
  fonts.setOnCheckedChangeListener((group,id)->{if(id>0){themeFont[0]=SliverFonts.valid(id-1);update.run();}});
  editionBackground.setOnCheckedChangeListener((button,on)->{themeBackground[0]=on;update.run();});
  frost.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){}
   public void onProgressChanged(SeekBar bar,int value,boolean fromUser){themeFrost[0]=value;update.run();}
  });
  redrawWhenTyped(hex,update);redrawWhenTyped(background,update);
  for(int i=0;i<SliverTheme.THEMES.length;i++){
   final int preset=i;
   final LinearLayout tile=themeTile(SliverTheme.THEMES[i],SliverTheme.COLORS[SliverTheme.THEME_ACCENT[i]],SliverTheme.THEME_SURFACE[i],
    SliverTheme.THEME_COVER[i],themePresetOpacity(i),i!=0,CoverClockStyle.forTheme(i));
   int editionIndex=PhoneEditions.preset(i);
   if(editionIndex>=0){
    LinearLayout iconsPreview=new LinearLayout(this);iconsPreview.setGravity(Gravity.CENTER);
    for(int j=0;j<Math.min(3,apps.size());j++){
     App app=apps.get(j);ComponentName key=ComponentName.unflattenFromString(app.key);
     if(key==null)continue;
     android.graphics.drawable.Drawable raw=systemIcons.phoneDrawable(key,app.info);
     ImageView sampleIcon=new ImageView(this);sampleIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
     sampleIcon.setImageDrawable(PhoneEditionIcons.render(this,raw,key.getPackageName(),editionIndex,
      SliverTheme.COLORS[SliverTheme.THEME_ACCENT[i]]));
     LinearLayout.LayoutParams iconSize=new LinearLayout.LayoutParams(dp(22),dp(22));iconSize.setMarginEnd(dp(4));
     iconsPreview.addView(sampleIcon,iconSize);
    }
    if(iconsPreview.getChildCount()>0)tile.addView(iconsPreview,new LinearLayout.LayoutParams(-1,dp(29)));
   }
   String edition=DesignEditions.caption(i);
   if(!edition.isEmpty()){
    TextView caption=label(edition,11,0xffd9dfec);
    caption.setPadding(0,0,0,dp(3));
    caption.setMaxLines(2);tile.addView(caption);
   }
   presetTiles.add(tile);
   tile.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    adjusting[0]=true;
    colors.check(SliverTheme.THEME_ACCENT[preset]+1);panelStyle.check(SliverTheme.THEME_SURFACE[preset]+1);
    coverStyle.check(SliverTheme.THEME_COVER[preset]+1);alpha.setProgress(themePresetOpacity(preset));
    themeClock[0]=CoverClockStyle.forTheme(preset);clocks.check(themeClock[0]+1);
    int editionId=PhoneEditions.preset(preset);
    if(editionId>=0){
     packs.check(editionId+3);fonts.check(PhoneEditions.FONTS[editionId]+1);frost.setProgress(PhoneEditions.FROST[editionId]);
     editionBackground.setChecked(DirectCoverWallpaper.selected(MainActivity.this)!=DirectCoverWallpapers.PHOTO);
    }else{
     packs.check(1);
     int font=SliverTheme.studio(preset)?preset==44?SliverFonts.FRAUNCES:preset==42?SliverFonts.JAKARTA:SliverFonts.MANROPE:
      SliverFonts.choice(MainActivity.this);
     fonts.check(font+1);
     frost.setProgress(CoverPopupEdge.transparency(MainActivity.this));editionBackground.setChecked(false);
    }
    tintSwitch.setChecked(preset!=0);name.setText("");adjusting[0]=false;update.run();
   }});
  }
  final Runnable filterPresets=new Runnable(){public void run(){
   int filter=Math.max(0,familyPicker.getCheckedRadioButtonId()-1),count=0;
   collection.removeAllViews();
   for(int order=0;order<presetTiles.size();order++){
    int limit=PhoneEditions.FIRST_PRESET,phoneCount=presetTiles.size()-limit;
    int rest=order-phoneCount,coverCount=limit-DesignEditions.COVER_FIRST_PRESET;
    int i=order<phoneCount?limit+order:rest<coverCount?DesignEditions.COVER_FIRST_PRESET+rest:
     (rest-coverCount+DesignEditions.FIRST_PRESET)%DesignEditions.COVER_FIRST_PRESET;
    LinearLayout option=presetTiles.get(i);
    if(option.getParent() instanceof LinearLayout)((LinearLayout)option.getParent()).removeView(option);
    if(SliverTheme.showInCollection(i,families[filter]))gridOption(optionGridRow(collection,count++),option);
   }
   if((count&1)!=0)gridOption((LinearLayout)collection.getChildAt(collection.getChildCount()-1),new View(MainActivity.this));
   themeScroll.scrollTo(0,0);
  }};
  familyPicker.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0)filterPresets.run();}
  });
  filterPresets.run();
  empty.setVisibility(stored.isEmpty()?View.VISIBLE:View.GONE);
  for(final ThemeLibrary.Recipe recipe:new ArrayList<ThemeLibrary.Recipe>(stored)){
   final LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);savedPanel.addView(row,new LinearLayout.LayoutParams(-1,-2));
   final LinearLayout tile=themeTile(recipe.name,recipe.accent,recipe.surface,recipe.finish,recipe.opacity,recipe.tint,recipe.clock);
   tile.setTag(recipe.name);savedTiles.add(tile);gridOption(row,tile);
   tile.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    adjusting[0]=true;
    name.setText(recipe.name);hex.setText(SliverTheme.hex(recipe.accent));colors.check(SliverTheme.preset(recipe.accent)+1);
    if(SliverTheme.customSurface(recipe.surface))background.setText(SliverTheme.hex(recipe.surface));
    panelStyle.check((SliverTheme.customSurface(recipe.surface)?custom:recipe.surface)+1);
    coverStyle.check(recipe.finish+1);alpha.setProgress(recipe.opacity);tintSwitch.setChecked(recipe.tint);
    if(CoverClockStyle.known(recipe.clock)){themeClock[0]=recipe.clock;clocks.check(themeClock[0]+1);}
    if(recipe.iconPack!=null){
     int found=java.util.Arrays.asList(packIds).indexOf(recipe.iconPack);
     if(found>=0)packs.check(found+1);else{packs.clearCheck();themePack[0]=recipe.iconPack;}
    }
    if(recipe.font>=0)fonts.check(SliverFonts.valid(recipe.font)+1);
    if(recipe.frost>=0)frost.setProgress(CoverPanelOpacity.clamp(recipe.frost));
    editionBackground.setChecked(false);
    adjusting[0]=false;update.run();
   }});
   TextView remove=title("×",21,DIM);remove.setGravity(Gravity.CENTER);remove.setContentDescription("Remove "+recipe.name);
   row.addView(remove,new LinearLayout.LayoutParams(dp(49),dp(49)));touchFeedback(remove);
   remove.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    SliverPanel.show(MainActivity.this,"Remove saved theme?","This removes "+recipe.name+" from Saved, not from your current cover.",false,
     new SliverPanel.Action("Keep",false,null),new SliverPanel.Action("Remove",true,new Runnable(){public void run(){
      stored.remove(recipe);prefs.edit().putString(ThemeLibrary.KEY,ThemeLibrary.write(stored)).apply();savedTiles.remove(tile);savedPanel.removeView(row);
      if(name.getText().toString().equals(recipe.name))name.setText("");
      empty.setVisibility(stored.isEmpty()?View.VISIBLE:View.GONE);update.run();
     }}));
   }});
  }
  redrawWhenTyped(name,update);
  update.run();
 }
 private void wallpaperHaloSettings(){
  final boolean[] enabled={prefs.getBoolean(WallpaperHalo.ENABLED,false)};
  final int[] strength={SliverTheme.opacity(prefs.getInt(WallpaperHalo.INTENSITY,WallpaperHalo.DEFAULT))};
  final int[] design={WallpaperHalo.design(prefs.getInt(WallpaperHalo.STYLE,0))};
  LinearLayout body=customizePanel("Wallpaper Halo","Style the light behind the clock and status. Your wallpaper stays unchanged.",new Runnable(){public void run(){
   prefs.edit().putBoolean(WallpaperHalo.ENABLED,enabled[0]).putInt(WallpaperHalo.INTENSITY,strength[0]).putInt(WallpaperHalo.STYLE,design[0]).apply();
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  final SettingsPreview preview=new SettingsPreview(this);
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(LinearLayout.VERTICAL);
  dock.addView(preview,new LinearLayout.LayoutParams(-1,dp(148)));settingsPreviewDock(body,dock);
  preview.setHaloPreview(enabled[0],strength[0]);showStatusPreview(preview,CoverWidget.batteryMode(this),WidgetStatus.agendaEnabled(this));
  final Switch toggle=previewToggle(body,"Show halo","App rows and wallpaper stay unchanged",enabled[0]);
  preview.setHaloDesign(design[0]);
  previewChoices(body,new String[]{"Soft wash","Horizon","Constellation"},design[0])
   .setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup group,int id){
    if(id>0){design[0]=WallpaperHalo.design(id-1);preview.setHaloDesign(design[0]);if(!toggle.isChecked())toggle.setChecked(true);}
   }});
  final TextView readout=title("Intensity  ·  "+strength[0]+"%",14,INK);
  body.addView(readout,new LinearLayout.LayoutParams(-1,dp(32)));
  final android.widget.SeekBar slider=new android.widget.SeekBar(this);
  slider.setMax(100);slider.setProgress(strength[0]);slider.setContentDescription("Halo intensity");
  slider.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor()));
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accentColor()));
  body.addView(slider,new LinearLayout.LayoutParams(-1,dp(48)));slider.setEnabled(enabled[0]);
  toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton button,boolean on){
   enabled[0]=on;slider.setEnabled(on);preview.setHaloPreview(on,strength[0]);
  }});
  slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar s){}
   public void onStopTrackingTouch(android.widget.SeekBar s){}
   public void onProgressChanged(android.widget.SeekBar s,int value,boolean user){
    strength[0]=value;readout.setText("Intensity  ·  "+value+"%");preview.setHaloPreview(enabled[0],value);
   }
  });
 }
 private void scrubBackground(){
  final boolean[] usePhoto={prefs.getBoolean(ScrubBackdrop.ENABLED,false)};
  final int[] strength={SliverTheme.opacity(prefs.getInt(ScrubBackdrop.STRENGTH,ScrubBackdrop.DEFAULT_STRENGTH))};
  final Bitmap[] staged={null};final Bitmap saved=ScrubBackdrop.load(this);
  final ScrubPalette palette=ScrubPalette.resolve(themeSurface(),prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),
   prefs.getInt(SliverTheme.COVER_KEY,0),prefs.getInt(SliverTheme.OPACITY_KEY,100),false);
  LinearLayout body=customizePanel("Scrub background","Add a photo behind the scrub browser. It won’t change your widget or Samsung wallpaper.",new Runnable(){public void run(){
   if(usePhoto[0]&&staged[0]==null&&saved==null){SliverPanel.banner(MainActivity.this,"Choose a photo first, or switch to Theme color.");return;}
   if(usePhoto[0]&&staged[0]!=null&&!ScrubBackdrop.save(MainActivity.this,staged[0])){
    SliverPanel.banner(MainActivity.this,"Couldn’t save the scrub photo.");return;
   }
   prefs.edit().putBoolean(ScrubBackdrop.ENABLED,usePhoto[0]).putInt(ScrubBackdrop.STRENGTH,strength[0]).apply();
   backFromCustomization();
  }});
  final FrameLayout preview=new FrameLayout(this);body.addView(preview,new LinearLayout.LayoutParams(-1,dp(179)));
  LinearLayout sample=new LinearLayout(this);sample.setOrientation(LinearLayout.VERTICAL);sample.setPadding(dp(13),dp(9),dp(12),dp(7));
  preview.addView(sample,new FrameLayout.LayoutParams(-1,-1));
  TextClock live=new TextClock(this);live.setFormat12Hour("h:mm");live.setFormat24Hour("HH:mm");live.setTextSize(29);live.setTextColor(palette.clock);
  sample.addView(live,new LinearLayout.LayoutParams(-1,dp(43)));
  sample.addView(label("M   ·   2 apps",12,palette.accent),new LinearLayout.LayoutParams(-1,dp(24)));
  sample.addView(label("◇   Maps",14,palette.ink),new LinearLayout.LayoutParams(-1,dp(28)));
  sample.addView(label("◇   Music",14,palette.ink),new LinearLayout.LayoutParams(-1,dp(28)));
  final TextView note=label("Sample apps. The photo is softly tinted to keep labels readable.",11,DIM);
  note.setPadding(0,dp(7),0,dp(7));body.addView(note);
  final android.widget.RadioGroup choices=previewChoices(body,new String[]{"Theme color","Photo"},usePhoto[0]?1:0);
  final TextView pick=title("Choose scrub photo",14,accentColor());
  pick.setGravity(Gravity.CENTER);pick.setBackground(shade(SliverTheme.card(themeSurface()),12));touchFeedback(pick);
  body.addView(pick,new LinearLayout.LayoutParams(-1,dp(44)));
  final TextView level=label("",12,DIM);body.addView(level,new LinearLayout.LayoutParams(-1,dp(28)));
  final android.widget.SeekBar slider=new android.widget.SeekBar(this);slider.setMax(100);slider.setProgress(strength[0]);slider.setContentDescription("Scrub photo strength");
  body.addView(slider,new LinearLayout.LayoutParams(-1,dp(42)));
  final Runnable redraw=new Runnable(){public void run(){
   Bitmap photo=staged[0]==null?saved:staged[0];
   preview.setBackground(ScrubBackdrop.drawable(MainActivity.this,palette,usePhoto[0]?photo:null,strength[0]));
   pick.setVisibility(usePhoto[0]?View.VISIBLE:View.GONE);level.setVisibility(usePhoto[0]?View.VISIBLE:View.GONE);
   slider.setVisibility(usePhoto[0]?View.VISIBLE:View.GONE);
   level.setText("Photo strength  ·  "+strength[0]+"%");
  }};
  coverPhotoResult=new CoverPhotoResult(){public void accept(Bitmap bitmap){
   staged[0]=bitmap;choices.check(2);redraw.run();
  }};
  choices.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0){usePhoto[0]=id==2;redraw.run();}}
  });
  slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar bar){}
   public void onStopTrackingTouch(android.widget.SeekBar bar){}
   public void onProgressChanged(android.widget.SeekBar bar,int progress,boolean manual){strength[0]=progress;redraw.run();}
  });
  pick.setOnClickListener(new View.OnClickListener(){public void onClick(View view){
   Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
   try{startActivityForResult(intent,PICK_COVER_PHOTO);}catch(RuntimeException e){SliverPanel.banner(MainActivity.this,"Open Sliver unfolded to choose a photo.");}
  }});
  redraw.run();
 }
 private void coverClockStyle(){
  final boolean[] visible={prefs.getBoolean("widget_clock_enabled",true)};
  final int[] skin={CoverClockStyle.valid(prefs.getInt(CoverWidget.CLOCK_SKIN,0))};
  final java.util.Set<String> dynamic=new java.util.LinkedHashSet<>(prefs.getStringSet(DynamicClockDetails.PREF,DynamicClockDetails.EMPTY));
  final int[] phase={-1},solarSize={DynamicClockDetails.dockSize(prefs.getInt(DynamicClockDetails.SOLAR_SPLIT_SIZE,1))};
  final boolean[] syncing={false},dots={prefs.getBoolean(DynamicClockDetails.SOLAR_DOTS,false)};
  LinearLayout body=customizePanel("Cover clock","Pick a style to see it on your cover. Tap Apply when ready.",new Runnable(){public void run(){
   prefs.edit().putInt(CoverWidget.CLOCK_SKIN,skin[0]).putBoolean("widget_clock_enabled",visible[0])
    .putStringSet(DynamicClockDetails.PREF,new java.util.LinkedHashSet<>(dynamic))
    .putBoolean(DynamicClockDetails.SOLAR_DOTS,dots[0]).putInt(DynamicClockDetails.SOLAR_SPLIT_SIZE,solarSize[0]).apply();
   DynamicClockDetails.sync(MainActivity.this);
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  final SettingsPreview preview=new SettingsPreview(this);
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(LinearLayout.VERTICAL);
  dock.addView(preview,new LinearLayout.LayoutParams(-1,dp(compactSettings()?98:129)));settingsPreviewDock(body,dock);
  showCoverPreview(preview,visible[0],skin[0]);
  final Switch toggle=previewToggle(body,"Show clock","Hide it to make more room for favorites",visible[0]);
  final LinearLayout detail=editorSection(body,"Clock details","Time-of-day effects, solar arc, and preview time",false);
  final Switch reactive=previewToggle(detail,"Time-of-day detail","Optional for this face. Uses local time, not sunrise data.",DynamicClockDetails.enabled(dynamic,skin[0]));
  final Switch phaseDot=previewToggle(detail,"Solar phase dot","Add a small moving point to the scene",dots[0]);
  final TextView arcSize=title("",14,accentColor());
  arcSize.setPadding(dp(8),0,dp(8),0);arcSize.setGravity(Gravity.CENTER_VERTICAL);
  detail.addView(arcSize,new LinearLayout.LayoutParams(-1,dp(48)));
  final TextView phasePreview=title("",13,accentColor());
  phasePreview.setPadding(dp(8),0,dp(8),0);phasePreview.setGravity(Gravity.CENTER_VERTICAL);
  detail.addView(phasePreview,new LinearLayout.LayoutParams(-1,dp(48)));
  final LinearLayout tabs=new LinearLayout(this);
  LinearLayout.LayoutParams tabLp=new LinearLayout.LayoutParams(-1,-2);
  tabLp.topMargin=dp(5);dock.addView(tabs,tabLp);
  int detailsIndex=body.indexOfChild(detail.getParent() instanceof View?(View)detail.getParent():detail);
  final LinearLayout[] pages={settingsPage(body),settingsPage(body),settingsPage(body)};
  View detailFrame=(View)detail.getParent();
  if(detailsIndex>=0){body.removeView(detailFrame);body.addView(detailFrame);}
  final ArrayList<LinearLayout> tiles=new ArrayList<>();
  final Runnable update=new Runnable(){public void run(){
   boolean on=DynamicClockDetails.enabled(dynamic,skin[0]);
   syncing[0]=true;reactive.setChecked(on);syncing[0]=false;
   reactive.setEnabled(visible[0]);
   ((View)phaseDot.getParent()).setVisibility(visible[0]&&on&&CoverClockStyle.solar(skin[0])?View.VISIBLE:View.GONE);
   phasePreview.setVisibility(visible[0]&&on?View.VISIBLE:View.GONE);
   int shown=phase[0]<0?ClockDayPhase.current():phase[0];
   phasePreview.setText("Preview: "+DynamicClockDetails.LABEL[shown]+"  ›");
   arcSize.setVisibility(visible[0]&&skin[0]==CoverClockStyle.SOLAR_SPLIT?View.VISIBLE:View.GONE);
   String sizeName=DynamicClockDetails.SIZE_LABELS[solarSize[0]];
   arcSize.setText("Arc size: "+sizeName+"  ›");
   arcSize.setContentDescription("Arc size "+sizeName+". Activate to cycle through the sizes.");
   preview.setSolarSplitSizePreview(solarSize[0]);
   preview.setDynamicPreview(on,phase[0],dots[0]);
   showCoverPreview(preview,visible[0],skin[0]);
   for(LinearLayout tile:tiles)tileState(tile,visible[0]&&((Integer)tile.getTag())==skin[0]);
  }};
  toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean enabled){
   visible[0]=enabled;update.run();
  }});
  reactive.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean checked){
   if(syncing[0])return;
   String id=Integer.toString(skin[0]);if(checked)dynamic.add(id);else dynamic.remove(id);
   phase[0]=-1;update.run();
  }});
  phaseDot.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton button,boolean checked){dots[0]=checked;update.run();}});
  SliverPress.control(arcSize,false,new View.OnClickListener(){public void onClick(View v){
   solarSize[0]=(solarSize[0]+1)%DynamicClockDetails.SIZE_LABELS.length;update.run();
  }});
  SliverPress.control(phasePreview,false,new View.OnClickListener(){public void onClick(View v){
   int now=phase[0]<0?ClockDayPhase.current():phase[0];phase[0]=(now+1)%4;update.run();
  }});
  final int[] category=new int[CoverClockStyle.NAMES.length];
  for(int i=0;i<category.length;i++)category[i]=i==CoverClockStyle.GALLERY?0:i>=CoverClockStyle.SOLAR_ARC?1:i>=15?2:
    i==2||i==6||i==8||i==10||i==11||i==12||i==13||i==14?1:0;
  final ArrayList<SettingsPreview.Item> sample=new ArrayList<>();
  final int[] mounted={-1};
  settingsTabs(tabs,new String[]{"Classic","Modern","Playful"},pages,category[skin[0]],new java.util.function.IntConsumer(){public void accept(int group){
   if(mounted[0]==group)return;
   if(mounted[0]>=0)pages[mounted[0]].removeAllViews();
   mounted[0]=group;tiles.clear();
   int i=0;
   for(int id=0;id<category.length;id++){
    if(category[id]!=group)continue;
    final int option=id;
    final LinearLayout tile=new LinearLayout(MainActivity.this);tile.setOrientation(LinearLayout.VERTICAL);tile.setTag(id);
    tile.setPadding(dp(5),dp(5),dp(5),dp(4));tiles.add(tile);
    tileState(tile,visible[0]&&skin[0]==id);touchFeedback(tile);tile.setFocusable(true);tile.setDefaultFocusHighlightEnabled(true);
    SettingsPreview thumbnail=new SettingsPreview(MainActivity.this);
    thumbnail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    tile.addView(thumbnail,new LinearLayout.LayoutParams(-1,dp(85)));
    thumbnail.setClockOnly(true);
    thumbnail.show(SettingsPreview.COVER,true,id,false,false,sample,null,false,null);
    TextView name=title(CoverClockStyle.name(id),12,INK);name.setGravity(Gravity.CENTER);name.setMaxLines(2);name.setMinHeight(dp(34));
    tile.addView(name,new LinearLayout.LayoutParams(-1,-2));
    tile.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
     skin[0]=option;phase[0]=-1;if(toggle.isChecked())update.run();else toggle.setChecked(true);
    }});
    gridOption(optionGridRow(pages[group],i++),tile);
   }
   if((i&1)!=0)gridOption((LinearLayout)pages[group].getChildAt(pages[group].getChildCount()-1),new View(MainActivity.this));
  }});
 }
 private void appIconSizeSettings(){
  final boolean returnToIcons=settingsScreen==3;
  final int[] selected={AppIconSize.initial(prefs)};
  LinearLayout body=customizePanel("App icon size","One size for Favorites, the app list, folders, scrub and search. Doesn’t resize icons in Niagara.",new Runnable(){public void run(){
   prefs.edit().putInt(AppIconSize.KEY,selected[0]).apply();
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  if(returnToIcons)editingAppIcon=true;
  final TextView value=title("",16,INK);value.setGravity(Gravity.CENTER);value.setPadding(0,dp(5),0,0);body.addView(value);
  final LinearLayout sample=panel();sample.setOrientation(LinearLayout.HORIZONTAL);
  sample.setGravity(Gravity.CENTER);sample.setMinimumHeight(dp(66));body.addView(sample,new LinearLayout.LayoutParams(-1,dp(66)));
  final ArrayList<ImageView> visuals=new ArrayList<>();
  final ArrayList<App> examples=new ArrayList<>();
  for(String pin:pins){
   for(App app:apps)if(app.key.equals(pin)&&!examples.contains(app)){examples.add(app);break;}
   if(examples.size()==4)break;
  }
  for(App app:apps){if(examples.size()==4)break;if(!examples.contains(app))examples.add(app);}
  SystemIcons previewIcons=new SystemIcons(this);
  for(App app:examples){
   android.widget.FrameLayout cell=new android.widget.FrameLayout(this);
   sample.addView(cell,new LinearLayout.LayoutParams(0,-1,1));
   ImageView icon=new ImageView(this);icon.setContentDescription(app.label);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
   ComponentName component=ComponentName.unflattenFromString(app.key);
   android.graphics.drawable.Icon art=previewIcons.widgetIcon(component,app.info,app.info.getIconResource(),AppIconSize.dp(AppIconSize.MAX));
   if(art!=null)try{icon.setImageDrawable(art.loadDrawable(this));}catch(RuntimeException ignored){}
   else icon.setImageDrawable(previewIcons.drawable(component,app.info));
   cell.addView(icon,new android.widget.FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));
   visuals.add(icon);
  }
  if(examples.isEmpty())sample.addView(label("App previews will appear once Sliver can see your apps.",13,DIM));
  final Runnable update=new Runnable(){public void run(){
   value.setText(selected[0]+"%");
   int size=dp(AppIconSize.dp(selected[0]));
   for(ImageView icon:visuals){
    android.view.ViewGroup.LayoutParams lp=icon.getLayoutParams();lp.width=size;lp.height=size;icon.setLayoutParams(lp);
   }
  }};
  final android.widget.SeekBar slider=new android.widget.SeekBar(this);
  slider.setId(View.generateViewId());value.setLabelFor(slider.getId());
  slider.setContentDescription("App icon size");
  slider.setMax((AppIconSize.MAX-AppIconSize.MIN)/AppIconSize.STEP);
  slider.setProgress((selected[0]-AppIconSize.MIN)/AppIconSize.STEP);
  slider.setKeyProgressIncrement(1);
  slider.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor()));
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accentColor()));
  body.addView(slider,new LinearLayout.LayoutParams(-1,dp(48)));
  body.addView(label("60% small  ·  100% standard  ·  140% large",12,DIM));
  slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar seek){}
   public void onStopTrackingTouch(android.widget.SeekBar seek){}
   public void onProgressChanged(android.widget.SeekBar seek,int step,boolean user){
    selected[0]=AppIconSize.percent(AppIconSize.MIN+step*AppIconSize.STEP);update.run();
   }
  });
  update.run();
 }
 private void appLayoutSettings(){
  final boolean[] names={prefs.getBoolean("drawer_labels",true)}, dense={prefs.getBoolean("compact_rows",false)};
  final boolean[] favoriteNames={prefs.getBoolean("direct_cover_favorite_names",names[0])};
  final boolean[] favoriteEdited={false};
  LinearLayout body=customizePanel("App rows","Set list spacing and choose whether Favorites show names on Direct Cover.",new Runnable(){public void run(){
   SharedPreferences.Editor edit=prefs.edit().putBoolean("drawer_labels",names[0]).putBoolean("compact_rows",dense[0]);
   if(favoriteEdited[0])edit.putBoolean("direct_cover_favorite_names",favoriteNames[0]);
   edit.apply();
   render(false);CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  LinearLayout display=editorSection(body,"Compare app layouts","Preview Favorites or the app list",true);
  LinearLayout tabs=new LinearLayout(this);display.addView(tabs);
  final SettingsPreview preview=new SettingsPreview(this);display.addView(preview,new LinearLayout.LayoutParams(-1,dp(121)));
  final ArrayList<SettingsPreview.Item> sample=coverDrawerPreview(prefs.getBoolean(CoverAllowlist.ENABLED,false),savedCoverAllowlist());
  final SettingsPreview favoriteSample=new SettingsPreview(this);display.addView(favoriteSample,new LinearLayout.LayoutParams(-1,dp(121)));
  settingsTabs(tabs,new String[]{"Favorites","A–Z list"},new View[]{favoriteSample,preview},0,null);
  final ArrayList<SettingsPreview.Item> favorites=savedCoverPins();
  final Runnable redraw=new Runnable(){public void run(){
   preview.show(SettingsPreview.DRAWER,false,0,names[0],dense[0],sample,null,false,null);
   favoriteSample.show(SettingsPreview.FAVORITES,false,0,favoriteNames[0],dense[0],favorites,null,false,null);
  }};
  redraw.run();
  settingsSection(body,"LABELS & SPACING");
  final Switch favoriteLabels=previewToggle(body,"Show Favorite names","Direct Cover only. Turn off for icons without labels.",favoriteNames[0]);
  final CompoundButton.OnCheckedChangeListener saveFavorite=new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean checked){favoriteNames[0]=checked;favoriteEdited[0]=true;redraw.run();}
  };
  favoriteLabels.setOnCheckedChangeListener(saveFavorite);
  previewToggle(body,"App names","Show names in the alphabetical list",names[0]).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean checked){
    names[0]=checked;
    if(!favoriteEdited[0]&&!prefs.contains("direct_cover_favorite_names")){
     favoriteNames[0]=checked;
     favoriteLabels.setOnCheckedChangeListener(null);favoriteLabels.setChecked(checked);favoriteLabels.setOnCheckedChangeListener(saveFavorite);
    }
    redraw.run();
   }
  });
  previewToggle(body,"Compact rows","Fit more icons into the list",dense[0]).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean checked){dense[0]=checked;redraw.run();}
  });
 }
 private void coverSetup(){
  SliverPanel.show(this,"Use Sliver on FlexWindow",
   "Open Samsung Settings → Cover screen → Widgets and look for Sliver Cover Home. If it isn’t listed, try adding Sliver through the MultiStar Launcher Widget. Swipe up for apps, tap the time for Agenda or the date for Month, and manage your pinned apps in Sliver Settings → Favorites.",
   false,new SliverPanel.Action("Done",true,null));
 }
 private static final int AGENDA_PERMISSION=91;
 private void quickCaptureSettings(){
  final boolean[] enabled={prefs.getBoolean(QuickCapture.ENABLED,false)};
  LinearLayout body=customizePanel("Quick Capture","Jot notes on the cover. Your notes stay on this device unless you export a Sliver backup.",new Runnable(){public void run(){
   prefs.edit().putBoolean(QuickCapture.ENABLED,enabled[0]).apply();CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  previewToggle(body,"Show cover shortcut","Adds a small note icon beside Search.",enabled[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean on){enabled[0]=on;}});
  LinearLayout notes=panel();body.addView(notes);
  settingsLink(notes,"≡","Saved notes","Read, edit, copy, or delete",new Runnable(){public void run(){
   startActivity(new Intent(MainActivity.this,QuickCapture.class).putExtra(QuickCapture.LIBRARY,true));
  }});
 }
 private void glanceSettings(){
  final int[] selected={GlanceSlot.mode(prefs)};
  final boolean[] stack={prefs.getBoolean(GlanceStack.ENABLED,false)},context={prefs.getBoolean(GlanceStack.CONTEXT,false)};
  final boolean[] live={prefs.getBoolean(SmartGlance.LIVE,false)},dnd={prefs.getBoolean(SmartGlance.DND,false)};
  LinearLayout body=customizePanel("Glance slot","Live updates can take the spot, then your usual glance comes back.",new Runnable(){public void run(){
   prefs.edit().putInt(GlanceSlot.MODE,selected[0]).putBoolean(SmartGlance.LIVE,live[0]).putBoolean(SmartGlance.DND,dnd[0])
    .putBoolean(GlanceStack.ENABLED,stack[0]).putBoolean(GlanceStack.CONTEXT,context[0]).apply();
   CoverWidget.refreshAll(MainActivity.this);SmartGlance.force(MainActivity.this);backFromCustomization();
  }});
  final TextView smartSample=label("",13,DIM);
  final Runnable showSmartSample=new Runnable(){public void run(){
   smartSample.setText(live[0]?(dnd[0]?"Example: Delivery in progress · 65% · DND":"Example: Delivery in progress · 65%"):
    (dnd[0]?"Example: Do Not Disturb":"Only the fallback below is shown."));
  }};
  header(body,"SMART GLANCE");
  previewToggle(body,"Glance stack","Tap the glance line, then swipe between cards",stack[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean on){stack[0]=on;}});
  previewToggle(body,"Context cards","Recognize Android Car mode. Start a Gaming session from the stack.",context[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean on){context[0]=on;}});
  previewToggle(body,"Live updates",LabNotifications.granted(this)?"Show compatible ongoing activity while unlocked":"Needs Sliver’s optional Notification Access",live[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean on){live[0]=on;showSmartSample.run();}});
  previewToggle(body,"Do Not Disturb","Shows when Android’s Do Not Disturb filter is active",dnd[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean on){dnd[0]=on;showSmartSample.run();}});
  smartSample.setPadding(dp(4),dp(3),dp(4),dp(7));body.addView(smartSample);showSmartSample.run();
  settingsLink(body,"◇","Check Grab Live Activity","One-time check while Grab’s live card is visible",new Runnable(){public void run(){
   if(!LabNotifications.unlocked(MainActivity.this))return;
   SliverPanel.show(MainActivity.this,"Grab Live Activity check",SliverLiveActivity.diagnoseGrab(MainActivity.this),false,
    new SliverPanel.Action("Done",true,null));
  }});
  header(body,"WHEN NOTHING IS ACTIVE");
  LinearLayout preview=panel();body.addView(preview);
  final TextView sample=label("",14,INK);sample.setPadding(dp(10),dp(8),dp(10),dp(8));preview.addView(sample);
  final String[] messages={"Preview: Next · Mon 9:30","Preview: Pinned note · 3 lines","Preview: Checklist progress · 2/5 done","Preview: No glance line"};
  sample.setText(messages[selected[0]]);
  previewChoices(body,GlanceSlot.LABELS,selected[0]).setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0&&id<=GlanceSlot.LABELS.length){selected[0]=id-1;sample.setText(messages[selected[0]]);}}
  });
  TextView help=label("Pin a note from Notes → More note actions. For a checklist, start task lines with [ ] and mark finished ones [x].",13,DIM);body.addView(help);
  LinearLayout notes=panel();body.addView(notes);
  settingsLink(notes,"≡","Open Notes","Pin the note you want on the cover",new Runnable(){public void run(){
   startActivity(new Intent(MainActivity.this,QuickCapture.class).putExtra(QuickCapture.LIBRARY,true));
  }});
 }
 private void agendaSettings(){
  final boolean[] enabled={prefs.getBoolean("widget_agenda",false)},titles={WidgetStatus.agendaTitles(this)},
   actions={prefs.getBoolean("next_event_actions",false)};
  LinearLayout body=customizePanel("Next event","Show the upcoming start time on your cover. Only turn on titles if you’re okay with seeing them while the cover is locked.",new Runnable(){public void run(){
   prefs.edit().putBoolean(WidgetStatus.AGENDA_TITLE,titles[0]).putBoolean("next_event_actions",actions[0]).apply();
   setAgenda(enabled[0]);
   if(enabled[0]&&!calendarGranted())requestAgendaAccess();
  }});
  final SettingsPreview preview=new SettingsPreview(this);editorPreview(body,preview,compactSettings()?132:180,"Cover preview");
  final Runnable redraw=new Runnable(){public void run(){
   preview.setAgendaTitles(titles[0]);
   showStatusPreview(preview,CoverWidget.batteryMode(MainActivity.this),enabled[0]);
  }};
  settingsSection(body,"CALENDAR ON COVER");
  previewToggle(body,"Show next event","Calendar permission is requested only when applying.",enabled[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean checked){enabled[0]=checked;redraw.run();}});
  previewToggle(body,"Show event title","Replaces Next on the cover. Long titles are shortened.",titles[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean checked){titles[0]=checked;redraw.run();}});
  previewToggle(body,"Next Event Actions","On the unlocked event card, show Join or Directions when available.",actions[0])
   .setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean on){actions[0]=on;}});
  redraw.run();
 }
 private void setAgenda(boolean enabled){
  prefs.edit().putBoolean("widget_agenda",enabled).apply();CoverWidget.refreshAll(this);
  if(settingsScreen==3)backFromCustomization();else refreshSettings();
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);
  if(code==AGENDA_PERMISSION){
   CoverWidget.refreshAll(this);refreshSettings();
   if(!calendarGranted())SliverPanel.banner(this,"Next event is waiting for Calendar access. You can grant it from Sliver Settings.");
  }
 }
 private void coverRoutingCheck(){
  final String report=RoutingCheck.report(this);
  SliverPanel.show(this,"Cover routing check",report,false,new SliverPanel.Action("Close",false,null),
   new SliverPanel.Action("Copy",true,new Runnable(){public void run(){
    android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
    if(clipboard!=null)clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Sliver cover routing",report));
   }}));
 }
 private void scrubFeelSettings(){
  final int[] curve={ScrubPreferences.clampCurve(prefs.getInt(ScrubPreferences.CURVE,ScrubPreferences.DEFAULT_CURVE))};
  final boolean[] haptics={prefs.getBoolean(ScrubPreferences.HAPTICS,true)},emphasis={prefs.getBoolean(ScrubPreferences.EMPHASIS,true)};
  final boolean[] left={prefs.getBoolean(CoverExtras.LEFT_RAIL,false)},gentle={prefs.getBoolean(CoverCards.GENTLE_FLING,false)};
  final boolean[] noticeButton={prefs.getBoolean(GlanceSlot.DIRECT_NOTICES,false)};
  final int[] tool={CoverExtras.tool(prefs.getInt(CoverExtras.TOOL,0))};
  LinearLayout body=customizePanel("Scrub & quick tools","Preview the A–Z feel and pick a shortcut for your cover.",new Runnable(){public void run(){
   prefs.edit().putInt(ScrubPreferences.CURVE,curve[0]).putBoolean(ScrubPreferences.HAPTICS,haptics[0])
    .putBoolean(ScrubPreferences.EMPHASIS,emphasis[0]).putBoolean(CoverExtras.LEFT_RAIL,left[0])
    .putBoolean(CoverCards.GENTLE_FLING,gentle[0]).putInt(CoverExtras.TOOL,tool[0])
    .putBoolean(GlanceSlot.DIRECT_NOTICES,noticeButton[0]).apply();
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  ScrubPalette palette=ScrubPalette.resolve(themeSurface(),prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),
   prefs.getInt(SliverTheme.COVER_KEY,0),prefs.getInt(SliverTheme.OPACITY_KEY,100),false);
  final ScrubStylePreview preview=new ScrubStylePreview(this,palette);
  preview.setOptions(curve[0],haptics[0],emphasis[0]);preview.setLeft(left[0]);
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(LinearLayout.VERTICAL);
  dock.addView(preview,new LinearLayout.LayoutParams(-1,dp(compactSettings()?136:174)));settingsPreviewDock(body,dock);
  final TextView readout=title("Thumb arc  ·  "+curve[0]+"%",14,INK);
  readout.setPadding(dp(7),dp(6),dp(7),0);body.addView(readout,new LinearLayout.LayoutParams(-1,dp(34)));
  android.widget.SeekBar slider=new android.widget.SeekBar(this);
  slider.setId(View.generateViewId());readout.setLabelFor(slider.getId());
  slider.setMax(100);slider.setProgress(curve[0]);slider.setContentDescription("Thumb arc depth");
  slider.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor()));
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accentColor()));
  body.addView(slider,new LinearLayout.LayoutParams(-1,dp(48)));
  slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar bar){}
   public void onStopTrackingTouch(android.widget.SeekBar bar){}
   public void onProgressChanged(android.widget.SeekBar bar,int value,boolean manual){
    curve[0]=value;readout.setText("Thumb arc  ·  "+value+"%");
    preview.setOptions(curve[0],haptics[0],emphasis[0]);
   }
  });
  previewToggle(body,"Haptic ticks","Feel one tick as you cross each letter",haptics[0]).setOnCheckedChangeListener(
   new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean value){
    haptics[0]=value;preview.setOptions(curve[0],haptics[0],emphasis[0]);
   }});
  previewToggle(body,"Show active letter bubble","Keeps the selected letter easy to spot next to the rail",emphasis[0]).setOnCheckedChangeListener(
   new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton v,boolean value){
    emphasis[0]=value;preview.setOptions(curve[0],haptics[0],emphasis[0]);
   }});
  previewToggle(body,"Left-hand scrub rail","Mirror the rail for your left thumb.",left[0]).setOnCheckedChangeListener((v,checked)->{left[0]=checked;preview.setLeft(checked);});
  previewToggle(body,"Slower list flings","Fast swipes coast less.",gentle[0]).setOnCheckedChangeListener((v,checked)->gentle[0]=checked);
  header(body,"A–Z HOME");
  previewToggle(body,GlanceSlot.NOTICE_BUTTON_LABEL,"Show a tappable count. Swipe down for notifications either way.",noticeButton[0])
   .setOnCheckedChangeListener((v,checked)->noticeButton[0]=checked);
  header(body,"QUICK TOOL");
  body.addView(label("Adds a shortcut on your cover. Quick Switch needs two recent apps opened from Sliver.",12,DIM));
  previewChoices(body,new String[]{"None","Quick Switch","Shuffle Favorites"},tool[0])
   .setOnCheckedChangeListener((group,id)->{if(id>0)tool[0]=CoverExtras.tool(id-1);});
 }
 private void showCoverReturnTrace(){
  if(!CoverReturnTrace.enabled(this)){
   SliverPanel.show(this,"Reset diagnostics","Record only whether Sliver tried to reset Favorites. No app names, messages, or uploads.",false,
    new SliverPanel.Action("Cancel",false,null),new SliverPanel.Action("Start recording",true,new Runnable(){public void run(){
     CoverReturnTrace.start(MainActivity.this);SliverPanel.banner(MainActivity.this,"Recording locally. Try opening an app or Settings from the cover.");
    }}));
   return;
  }
  SliverPanel.show(this,"Reset diagnostics","Copy the local report to share it. Recording stops and the saved trace is cleared.",false,
   new SliverPanel.Action("Close",false,null),new SliverPanel.Action("Copy report",true,new Runnable(){public void run(){
    android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
    if(clipboard!=null){
     clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Sliver reset report",CoverReturnTrace.report(MainActivity.this)));
     CoverReturnTrace.stop(MainActivity.this);SliverPanel.banner(MainActivity.this,"Reset report copied.");
    }
   }}));
 }
 private void coverNavigation(){
  final int[] mode={TapPages.mode(prefs)},sample={0};
  final boolean[] arrows={prefs.getBoolean(CoverCards.ARROWS,true)},picker={prefs.getBoolean(CoverCards.PICKER,true)};
  final boolean[] quick={prefs.getBoolean(CoverCards.QUICK_EDGE,false)},scrubPins={prefs.getBoolean(CoverCards.SCRUB_FAVORITES,false)};
  final boolean[] gentle={prefs.getBoolean(CoverCards.GENTLE_FLING,false)},roomy={prefs.getBoolean(CoverCards.ROOMY_CONTINUOUS,false)};
  final boolean[] jump={prefs.getBoolean(CoverExtras.JUMP,false)},left={prefs.getBoolean(CoverExtras.LEFT_RAIL,false)};
  final int[] tool={CoverExtras.tool(prefs.getInt(CoverExtras.TOOL,0))};
  LinearLayout body=customizePanel("Cover navigation","Pick a layout. Only options for that layout are shown.",new Runnable(){public void run(){
   SharedPreferences.Editor edit=prefs.edit().putBoolean(CoverCards.ENABLED,mode[0]==1).putBoolean(CoverCards.ARROWS,arrows[0]).putBoolean(CoverCards.PICKER,picker[0]).putBoolean(CoverCards.LIST_SCRUB,mode[0]==2).putBoolean(CoverCards.SCROLL_CARDS,mode[0]==3).putBoolean(TapPages.ENABLED,mode[0]==TapPages.MODE).putBoolean(CoverCards.GENTLE_FLING,gentle[0]).putBoolean(CoverCards.ROOMY_CONTINUOUS,roomy[0]).putBoolean(CoverCards.QUICK_EDGE,quick[0]).putBoolean(CoverCards.SCRUB_FAVORITES,scrubPins[0]);
   edit.putBoolean(CoverExtras.JUMP,jump[0]).putBoolean(CoverExtras.LEFT_RAIL,left[0]).putInt(CoverExtras.TOOL,tool[0]);
   int widgets=CoverWidget.applyNavigation(MainActivity.this,prefs,edit);
   coverNavigationPublishAfterStop=widgets>0;
   if(widgets>0&&coverSettingsEntry()){
    finish();
    return;
   }
   backFromCustomization();
   String name=NavigationChoices.LABELS[NavigationChoices.row(mode[0])];
   SliverPanel.banner(MainActivity.this,widgets==0?name+" saved for your cover widget.":name+" saved.");
  }});
  settingsLink(body,"◎","Reset diagnostics","Optional local report for stuck Favorites",new Runnable(){public void run(){
   showCoverReturnTrace();
  }});
  if(coverSettingsEntry()){
   View action=getWindow().getDecorView().findViewWithTag("customization_apply");
   if(action instanceof TextView)((TextView)action).setText("Apply & return");
  }
  final LinearLayout mock=panel();mock.setPadding(dp(12),dp(8),dp(12),dp(8));body.addView(mock);
  final TextView hint=label("",12,DIM);hint.setPadding(dp(2),dp(9),0,dp(7));body.addView(hint);
  final View[] layoutOptions=new View[8];
  final int[] layoutMasks={18,2,1,4,4,4,1,4};
  final Runnable redraw=new Runnable(){public void run(){
   for(int option=0;option<layoutOptions.length;option++)
    layoutOptions[option].setVisibility((layoutMasks[option]&(1<<mode[0]))!=0?View.VISIBLE:View.GONE);
   mock.removeAllViews();
   TextView caption=title("COVER PREVIEW  ·  SAMPLE APPS",10,accentColor());caption.setLetterSpacing(.10f);
   mock.addView(caption,new LinearLayout.LayoutParams(-1,dp(23)));
   String[] pages={"Favorites","A","M","S"};
   if(mode[0]==0){
    int sampleRow=dp(WidgetViewport.continuousAppRowHeight(33,true,roomy[0]));
    mock.addView(label("A     Audio",14,INK),new LinearLayout.LayoutParams(-1,sampleRow));
    mock.addView(label("M     Maps",14,INK),new LinearLayout.LayoutParams(-1,sampleRow));
    mock.addView(label("S     Slides",14,INK),new LinearLayout.LayoutParams(-1,sampleRow));
    hint.setText(roomy[0]?"Taller A–Z rows mean fewer apps pass per swipe. Favorites stay the same.":
     "Swipe to browse one continuous A–Z list. Favorites stay at the top.");
   }else if(mode[0]==TapPages.MODE){
    final String[] pageNames={"Favorites","All apps","All apps"};
    final String[][] examples={{"Pinned app","Pinned app"},{"Audio","Camera"},{"Maps","Messages"}};
    for(String example:examples[sample[0]])mock.addView(label("◆     "+example,14,INK), new LinearLayout.LayoutParams(-1,dp(34)));
    LinearLayout controls=(LinearLayout)getLayoutInflater().inflate(R.layout.widget_card_controls,mock,false);
    controls.setVisibility(View.VISIBLE);mock.addView(controls);
    TextView home=controls.findViewById(R.id.widget_card_home),prev=controls.findViewById(R.id.widget_card_prev),
     next=controls.findViewById(R.id.widget_card_next),counter=controls.findViewById(R.id.widget_card_picker);
    for(TextView button:new TextView[]{home,prev,next,counter})button.setTextColor(accentColor());
    counter.setText(pageNames[sample[0]]+"  ·  "+(sample[0]+1)+"/"+pageNames.length);
    prev.setContentDescription("Previous page");next.setContentDescription("Next page");
    prev.setAlpha(sample[0]>0?1f:.35f);next.setAlpha(sample[0]+1<pageNames.length?1f:.35f);
    home.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]=0;run();}});
    if(sample[0]>0)prev.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]--;run();}});
    if(sample[0]+1<pageNames.length)next.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]++;run();}});
    hint.setText("Favorites open first. Tap the arrows for the next set of apps. No swiping or scrubbing needed.");
   }else if(mode[0]==3){
    LinearLayout sampleCard=new LinearLayout(MainActivity.this);sampleCard.setOrientation(LinearLayout.VERTICAL);
    sampleCard.setPadding(dp(12),dp(6),dp(12),dp(8));
    sampleCard.setBackground(shade(SliverTheme.card(themeSurface()),14));mock.addView(sampleCard);
    TextView letter=title(sample[0]==0?"A":"M",20,accentColor());sampleCard.addView(letter);
    sampleCard.addView(label(sample[0]==0?"Audio":"Maps",15,INK),new LinearLayout.LayoutParams(-1,dp(36)));
    sampleCard.addView(label(sample[0]==0?"Authenticator":"Messages",15,INK),new LinearLayout.LayoutParams(-1,dp(36)));
    sampleCard.setContentDescription("Sample letter card. Tap to preview the next letter.");
    sampleCard.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]=1-sample[0];run();}});
    hint.setText("Open Scroll Cards, then swipe across the card or use the arrows. Swipe the right edge vertically to step through letters.");
   }else if(mode[0]==2){
    mock.addView(label("◆     Your pinned apps",14,INK),new LinearLayout.LayoutParams(-1,dp(48)));
    TextView jump=title(quick[0]?"Search   ⌕":"Scrub  ≡    Search  ⌕",13,accentColor());
    jump.setContentDescription("Search and Scrub controls");jump.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
    mock.addView(jump,new LinearLayout.LayoutParams(-1,dp(36)));touchFeedback(jump);
    jump.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
     SliverPanel.banner(MainActivity.this,"On the cover, tap here and drag the "+(left[0]?"left":"right")+"-hand rail.");
    }});
    hint.setText("Only Favorites appear on the widget. Tap Scrub to browse all apps, then release to jump to that letter in the continuous list."+(quick[0]?" Tap the blank right edge below the next event to open Scrub.":"")+(scrubPins[0]?" Scrub starts on Favorites.":"")+(gentle[0]?" Fast swipes coast less.":""));
   }else{
    String[] row={"◆     Your pinned apps","A     Audio","M     Maps","S      Settings"};
    mock.addView(label(row[sample[0]],14,INK),new LinearLayout.LayoutParams(-1,dp(53)));
    LinearLayout controls=(LinearLayout)getLayoutInflater().inflate(R.layout.widget_card_controls,mock,false);
    controls.setVisibility(View.VISIBLE);mock.addView(controls);
    TextView home=controls.findViewById(R.id.widget_card_home),previous=controls.findViewById(R.id.widget_card_prev),
     next=controls.findViewById(R.id.widget_card_next),letters=controls.findViewById(R.id.widget_card_picker);
    for(TextView button:new TextView[]{home,previous,next,letters}){button.setTextColor(accentColor());touchFeedback(button);}
    letters.setText(sample[0]==0?"Scrub ⌄":pages[sample[0]]+"  ·  1 app  ⌄");
    previous.setVisibility(!arrows[0]?View.GONE:sample[0]>0?View.VISIBLE:View.INVISIBLE);next.setVisibility(!arrows[0]?View.GONE:sample[0]<pages.length-1?View.VISIBLE:View.INVISIBLE);
    home.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]=0;run();}});
    previous.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]--;run();}});
    next.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]++;run();}});
    letters.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sample[0]=sample[0]%3+1;run();}});
    hint.setText("Tap the letter chip to scrub. "+(picker[0]?"Tap-only A–Z is also available inside the scrub panel. ":"")+"Home returns to Favorites.");
   }
  }};
  previewChoices(body,NavigationChoices.LABELS,NavigationChoices.row(mode[0])).setOnCheckedChangeListener(
   new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0){mode[0]=NavigationChoices.mode(id-1);sample[0]=0;redraw.run();}}});
  Switch opt0=previewToggle(body,"Show previous / next arrows","Keep one-tap previous and next controls",arrows[0]);
  layoutOptions[0]=(View)opt0.getParent();
  opt0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean value){arrows[0]=value;redraw.run();}
  });
  Switch opt1=previewToggle(body,"Offer the tap-only A–Z picker","Tap a letter instead of dragging the edge",picker[0]);
  layoutOptions[1]=(View)opt1.getParent();
  opt1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean value){picker[0]=value;redraw.run();}
  });
  Switch opt2=previewToggle(body,"Taller A–Z rows","Make alphabetical app rows easier to tap",roomy[0]);
  layoutOptions[2]=(View)opt2.getParent();
  opt2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean value){roomy[0]=value;redraw.run();}
  });
  Switch opt3=previewToggle(body,"Invisible scrub button","Tap the right edge below the header instead",quick[0]);
  layoutOptions[3]=(View)opt3.getParent();
  opt3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean value){quick[0]=value;redraw.run();}
  });
  Switch opt4=previewToggle(body,"Include Favorites in Scrub","Show pinned apps at the top of the browser",scrubPins[0]);
  layoutOptions[4]=(View)opt4.getParent();
  opt4.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean value){scrubPins[0]=value;redraw.run();}
  });
  Switch opt5=previewToggle(body,"Slower list flings","Fast swipes coast less",gentle[0]);
  layoutOptions[5]=(View)opt5.getParent();
  opt5.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton v,boolean value){gentle[0]=value;redraw.run();}
  });
  Switch jumpToggle=previewToggle(body,"A–Z shortcut","Jump to a letter directly from Continuous List",jump[0]);
  layoutOptions[6]=(View)jumpToggle.getParent();
  jumpToggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton button,boolean value){jump[0]=value;}});
  Switch leftToggle=previewToggle(body,"Left-hand scrub rail","Put the draggable letters on the left inside Scrub",left[0]);
  layoutOptions[7]=(View)leftToggle.getParent();
  leftToggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton button,boolean value){left[0]=value;}});
  body.addView(title("Quick tool",15,INK));
  body.addView(label("One optional button beside Search. Quick Switch appears after two Sliver launches.",12,DIM));
  previewChoices(body,new String[]{"None","Quick Switch","Shuffle Favorites"},tool[0])
   .setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup group,int id){if(id>0)tool[0]=CoverExtras.tool(id-1);}});
  redraw.run();
 }
 private void widgetNavigation(){
  final int[] mode={prefs.getBoolean("widget_single_cards",false)?1:0};
  LinearLayout body=customizePanel("Inner widget navigation","Sample only. This changes the home-screen widget, not Samsung’s cover widget.",new Runnable(){public void run(){
   prefs.edit().putBoolean("widget_single_cards",mode[0]==1).apply();
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  final LinearLayout mock=panel();mock.setPadding(dp(13),dp(8),dp(13),dp(8));body.addView(mock);
  final Runnable redraw=new Runnable(){public void run(){
   mock.removeAllViews();
   TextView section=title("A",11,accentColor());section.setLetterSpacing(.12f);mock.addView(section,new LinearLayout.LayoutParams(-1,dp(18)));
   mock.addView(label("◇   Apps in A",14,INK),new LinearLayout.LayoutParams(-1,dp(27)));
   if(mode[0]==0){
    TextView next=title("B",11,accentColor());next.setLetterSpacing(.12f);mock.addView(next,new LinearLayout.LayoutParams(-1,dp(18)));
    mock.addView(label("◇   Apps in B",14,INK),new LinearLayout.LayoutParams(-1,dp(27)));
   }else{
    TextView arrows=label("‹                 A                 ›",16,DIM);arrows.setGravity(Gravity.CENTER);
    mock.addView(arrows,new LinearLayout.LayoutParams(-1,dp(45)));
   }
  }};
  redraw.run();
  previewChoices(body,new String[]{"Continuous list","Single letter cards"},mode[0]).setOnCheckedChangeListener(
   new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup group,int id){mode[0]=id-1;redraw.run();}}
  );
 }
 private void widgetBattery(){
  final int[] mode={CoverWidget.batteryMode(this)};
  final boolean[] details={WidgetStatus.batteryDetails(this)},sample={true},inline={prefs.getBoolean("widget_battery_inline",true)};
  LinearLayout body=customizePanel("Cover battery","Choose how the battery appears and refreshes on your cover.",new Runnable(){public void run(){
   prefs.edit().putInt("widget_battery_mode",mode[0]).putBoolean("widget_battery_details",details[0]).putBoolean("widget_battery_inline",inline[0]).apply();
   CoverWidget.refreshAll(MainActivity.this);backFromCustomization();
  }});
  final SettingsPreview preview=new SettingsPreview(this);editorPreview(body,preview,compactSettings()?132:180,"Cover preview");
  settingsSection(body,"REFRESH");
  android.widget.RadioGroup choices=previewChoices(body,new String[]{"Automatic","On tap only","Hidden"},mode[0]);
  final TextView caption=label("",12,DIM);caption.setPadding(dp(2),dp(7),0,0);body.addView(caption);
  final Runnable redraw=new Runnable(){public void run(){
   preview.setBatteryPreview(inline[0],details[0]);
   BatteryDisplay power=sample[0]?new BatteryDisplay(68,BatteryDisplay.State.WIRELESS,32*60000L):WidgetStatus.battery(MainActivity.this);
   preview.setDirectCover(settingsPage!=SETTINGS_WIDGET);
   preview.show(SettingsPreview.COVER,prefs.getBoolean("widget_clock_enabled",true),prefs.getInt(CoverWidget.CLOCK_SKIN,0),
    prefs.getBoolean("direct_cover_favorite_names",prefs.getBoolean("drawer_labels",true)),prefs.getBoolean("compact_rows",false),savedCoverPins(),mode[0]==2?null:power,WidgetStatus.agendaEnabled(MainActivity.this),null);
   caption.setText(batteryCaption(mode[0]));
  }};
  choices.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup group,int id){
   mode[0]=id-1;redraw.run();
  }});
  LinearLayout presentation=editorSection(body,"Battery appearance","Clock placement and charging details",mode[0]!=2);
  previewToggle(presentation,"Battery in clock","Use the clock’s battery readout instead of the separate pill.",inline[0]).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.CompoundButton button,boolean enabled){inline[0]=enabled;redraw.run();}
  });
  previewToggle(presentation,"Detailed charging status","Show wireless charging and an estimated time in the battery pill",details[0]).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.CompoundButton button,boolean enabled){details[0]=enabled;redraw.run();}
  });
  previewToggle(body,"Preview sample charging","Show an example instead of your current battery status",sample[0]).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(android.widget.CompoundButton button,boolean enabled){sample[0]=enabled;redraw.run();}
  });
  redraw.run();
 }
 private String batteryCaption(int mode){
  return mode==2?"The battery indicator stays off.":mode==1?"Tap the battery indicator on the cover to refresh it.":"Updates when you open tools or apps from the cover and in the background. Tap the percentage to refresh now.";
 }
 private LinearLayout previewStrip(LinearLayout parent){
  LinearLayout strip=new LinearLayout(this);strip.setGravity(Gravity.CENTER_VERTICAL);strip.setPadding(dp(9),0,dp(7),0);
  strip.setBackground(shade(SliverTheme.card(themeSurface()),11));
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(34));params.bottomMargin=dp(6);
  parent.addView(strip,params);return strip;
 }
 private void showPreviewStrip(LinearLayout strip,String title,ArrayList<SettingsPreview.Item> items){
  strip.removeAllViews();
  TextView caption=label(title,11,DIM);caption.setSingleLine(true);caption.setEllipsize(TextUtils.TruncateAt.END);
  strip.addView(caption,new LinearLayout.LayoutParams(0,-1,1));
  int count=Math.min(4,items.size());
  for(int i=0;i<count;i++){
   SettingsPreview.Item item=items.get(i);
   ImageView icon=new ImageView(this);icon.setImageDrawable(item.icon);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setContentDescription(item.name);
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(19),dp(19));p.setMarginStart(dp(5));strip.addView(icon,p);
  }
  if(items.size()>count){TextView extra=label("+"+(items.size()-count),11,DIM);extra.setPadding(dp(5),0,0,0);strip.addView(extra);}
 }
 private ArrayList<String> selectedPinOrder(java.util.Set<String> selected){
  ArrayList<String> ordered=new ArrayList<>();
  for(String key:pins)if(selected.contains(key))ordered.add(key);
  for(String key:selected)if(!pins.contains(key))ordered.add(key);
  return ordered;
 }
 private void favoriteOrderSettings(){
  pickerReturnY=settingsScroll==null?0:settingsScroll.getScrollY();settingsScreen=2;
  final boolean gridOrder=prefs.getBoolean(CoverGridPolicy.ENABLED,false);
  final ArrayList<String> ordered=new ArrayList<>(gridOrder?
    CoverGridPolicy.orderedPins(new ArrayList<>(pins),prefs.getString(CoverGridPolicy.PIN_ORDER,"")):pins);
  final LinkedHashMap<String,App> installed=new LinkedHashMap<>();
  for(App app:apps)installed.put(app.key,app);
  LinearLayout root=settingsRoot("Apps & favorites",new Runnable(){public void run(){returnFromSettingsLeaf(pickerReturnY);}});
  TextView hero=title(gridOrder?"Grid favorite order":"A–Z favorite order",26,INK);hero.setPadding(dp(4),dp(4),0,dp(8));root.addView(hero);
  TextView help=label("Hold and drag the handle, or tap the arrows.",12,DIM);
  help.setPadding(dp(4),0,dp(4),dp(9));root.addView(help);
  final LinearLayout strip=previewStrip(root);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
  final LinearLayout rows=panel();scroll.addView(rows);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  showPreviewStrip(strip,"Cover order",previewPins(ordered));
  if(ordered.isEmpty()){
   TextView empty=label("Pin apps in Favorites before reordering.",14,DIM);
   empty.setPadding(dp(13),dp(10),dp(12),dp(10));rows.addView(empty);
  }
  final TextView save=SettingsSurface.footer(root,new PopupStyle(this),dp(4),
   "Cancel",()->returnFromSettingsLeaf(pickerReturnY),"Save order",()->{
   if(gridOrder)prefs.edit().putString(CoverGridPolicy.PIN_ORDER,TextUtils.join("\n",ordered)).apply();
   else{
    pins.clear();pins.addAll(ordered);prefs.edit().putString("pins",TextUtils.join("\n",pins)).apply();
    CoverWidget.refreshAll(MainActivity.this);
   }
   returnFromSettingsLeaf(pickerReturnY);
  });
  save.setEnabled(!ordered.isEmpty());save.setAlpha(ordered.isEmpty()?.45f:1f);
  if(!ordered.isEmpty())renderOrderRows(rows,ordered,installed,strip);
  setContentView(root);
 }
 private void renderOrderRows(final LinearLayout rows,final ArrayList<String> ordered,final LinkedHashMap<String,App> installed,final LinearLayout strip){
  rows.removeAllViews();
  showPreviewStrip(strip,"Cover order",previewPins(ordered));
  for(int i=0;i<ordered.size();i++){
   final String key=ordered.get(i);
   App app=installed.get(key);
   ComponentName component=ComponentName.unflattenFromString(key);
   final String name=app!=null?app.label:component!=null?component.getPackageName():"Unavailable app";
   final LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(48));
   row.setPadding(dp(4),0,dp(4),0);
   TextView handle=action("≡","Hold to drag "+name);
   handle.setTextSize(19);
   row.addView(handle,new LinearLayout.LayoutParams(dp(48),dp(48)));
   if(ordered.size()>1)handle.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){
    return v.startDragAndDrop(ClipData.newPlainText("Favorite",""),new View.DragShadowBuilder(row),key,0);
   }});
   else{handle.setAlpha(.3f);handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
   if(app!=null&&systemIcons!=null){
    ImageView icon=new ImageView(this);icon.setImageDrawable(systemIcons.drawable(component,app.info));
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(icon,new LinearLayout.LayoutParams(dp(23),dp(23)));
   }
   TextView nameView=title(name,14,INK);nameView.setSingleLine(true);nameView.setEllipsize(TextUtils.TruncateAt.END);
   nameView.setPadding(dp(8),0,dp(3),0);row.addView(nameView,new LinearLayout.LayoutParams(0,dp(46),1));
   for(final int step:new int[]{-1,1}){
    TextView arrow=action(step<0?"↑":"↓","Move "+name+(step<0?" up":" down"));
    arrow.setTextSize(19);
    boolean enabled=i+step>=0&&i+step<ordered.size();
    arrow.setAlpha(enabled?1f:.25f);
    arrow.setEnabled(enabled);arrow.setFocusable(enabled);
    if(!enabled)arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    else arrow.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
     int from=ordered.indexOf(key),to=from+step;
     if(from<0||to<0||to>=ordered.size())return;
     ordered.remove(from);ordered.add(to,key);
     renderOrderRows(rows,ordered,installed,strip);
     LinearLayout newRow=(LinearLayout)rows.getChildAt(to*2);
     if(newRow!=null)newRow.announceForAccessibility(name+" moved to position "+(to+1));
    }});
    row.addView(arrow,new LinearLayout.LayoutParams(dp(48),dp(48)));
   }
   row.setOnDragListener(new View.OnDragListener(){public boolean onDrag(View v,DragEvent e){
    Object source=e.getLocalState();
    if(!(source instanceof String)||!ordered.contains(source))return false;
    switch(e.getAction()){
     case DragEvent.ACTION_DRAG_STARTED:return true;
     case DragEvent.ACTION_DRAG_ENTERED:row.setBackgroundColor(SliverTheme.mix(SliverTheme.card(themeSurface()),accentColor(),18));return true;
     case DragEvent.ACTION_DRAG_EXITED:
     case DragEvent.ACTION_DRAG_ENDED:row.setBackgroundColor(android.graphics.Color.TRANSPARENT);return true;
     case DragEvent.ACTION_DROP:
      row.setBackgroundColor(android.graphics.Color.TRANSPARENT);
      int from=ordered.indexOf(source),target=ordered.indexOf(key);
      if(from!=target&&target>=0){
       ordered.remove(from);ordered.add(target,(String)source);
       rows.post(new Runnable(){public void run(){renderOrderRows(rows,ordered,installed,strip);}});
      }
      return true;
     default:return true;
    }
   }});
   if(i>0)rule(rows);
   rows.addView(row,new LinearLayout.LayoutParams(-1,-2));
  }
 }
 private java.util.List<String> missingFavorites(){
  java.util.HashSet<String> available=new java.util.HashSet<>();
  for(App a:apps)if(a.info.activityInfo.enabled&&a.info.activityInfo.exported)available.add(a.key);
  return FavoriteRecovery.missing(pins,available);
 }
 private String missingFavoriteName(String key){
  String pkg=FavoriteRecovery.packageName(key);
  if(pkg.isEmpty())return "Unavailable app";
  try{
   android.content.pm.PackageManager pm=getPackageManager();return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
  }catch(android.content.pm.PackageManager.NameNotFoundException ignored){return pkg;}
 }
 private void missingFavoritesSettings(){
  scan();settingsScreen=2;
  LinearLayout root=settingsRoot("Missing Favorites",new Runnable(){public void run(){openSettings(pickerReturnY);}});
  TextView help=label("Unavailable apps keep their place and stay hidden on the cover. Reinstall an app to get its spot back, or replace or remove it here.",14,DIM);
  help.setPadding(dp(4),dp(4),dp(4),dp(12));root.addView(help);
  ScrollView scroll=new ScrollView(this);final LinearLayout rows=panel();scroll.addView(rows);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  java.util.List<String> missing=missingFavorites();
  if(missing.isEmpty()){
   TextView empty=label("All your Favorites are available.",14,INK);empty.setPadding(dp(13),dp(12),dp(13),dp(12));rows.addView(empty);
  }
  for(int i=0;i<missing.size();i++){
   final String key=missing.get(i), name=missingFavoriteName(key);
   if(i>0)rule(rows);
   settingsLink(rows,"☆",name,"Saved spot "+(pins.indexOf(key)+1)+" · tap to manage",new Runnable(){public void run(){
    SliverPanel.show(MainActivity.this,name,"Replace this Favorite in the same spot, or remove it from your saved list.",true,
     new SliverPanel.Action("Replace",true,new Runnable(){public void run(){replaceMissingFavorite(key);}}),
     new SliverPanel.Action("Remove",false,new Runnable(){public void run(){
      if(pins.remove(key))saveRecoveredFavorites();missingFavoritesSettings();
     }}),new SliverPanel.Action("Cancel",false,null));
   }});
  }
  setContentView(root);
 }
 private void replaceMissingFavorite(final String key){
  scan();settingsScreen=2;
  LinearLayout root=settingsRoot("Replace Favorite",new Runnable(){public void run(){missingFavoritesSettings();}});
  final EditText query=new EditText(this);query.setSingleLine(true);query.setTextSize(15);query.setTextColor(INK);query.setHintTextColor(DIM);
  query.setHint("Search unpinned apps");query.setContentDescription("Search unpinned apps");
  query.setBackground(shade(SliverTheme.card(themeSurface()),13));query.setPadding(dp(12),0,dp(12),0);
  root.addView(query,new LinearLayout.LayoutParams(-1,dp(44)));
  final ListView list=new ListView(this);list.setDividerHeight(dp(1));
  root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  TextView empty=label("No unpinned apps match.",14,DIM);empty.setPadding(dp(4),dp(12),0,0);root.addView(empty);
  list.setEmptyView(empty);
  java.util.HashSet<String> pinnedPackages=new java.util.HashSet<>();
  for(String pin:pins)if(!key.equals(pin))pinnedPackages.add(FavoriteRecovery.packageName(pin));
  final ArrayList<App> visible=new ArrayList<>();
  Runnable search=new Runnable(){public void run(){
   visible.clear();ArrayList<String> names=new ArrayList<>();String q=normalize(query.getText().toString());
   for(App a:apps)if(a.info.activityInfo.enabled&&a.info.activityInfo.exported&&!a.key.equals(key)
      &&!pinnedPackages.contains(a.info.activityInfo.packageName)&&(q.isEmpty()||normalize(a.label).contains(q))){
    visible.add(a);names.add(a.label);
   }
   list.setAdapter(new ArrayAdapter<String>(MainActivity.this,android.R.layout.simple_list_item_1,names));
  }};
  redrawWhenTyped(query,search);search.run();
  list.setOnItemClickListener(new AdapterView.OnItemClickListener(){public void onItemClick(AdapterView<?> parent,View row,int index,long id){
   if(index<0||index>=visible.size())return;
   if(!missingFavorites().contains(key)||!FavoriteRecovery.replace(pins,key,visible.get(index).key)){missingFavoritesSettings();return;}
   saveRecoveredFavorites();
   InputMethodManager ime=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
   if(ime!=null)ime.hideSoftInputFromWindow(query.getWindowToken(),0);
   missingFavoritesSettings();
  }});
  root.setFocusableInTouchMode(true);setContentView(root);root.requestFocus();
 }
 private void saveRecoveredFavorites(){
  prefs.edit().putString("pins",TextUtils.join("\n",pins)).apply();CoverWidget.refreshAll(this);
 }
 private void favoritesSettings(){widgetAppPicker(false,false);}
 private String pickerKey(App app,boolean byPackage){return byPackage?app.info.activityInfo.packageName:app.key;}
 private void widgetAppPicker(final boolean hide,final boolean coverOnly){
  pickerReturnY=settingsScroll==null?0:settingsScroll.getScrollY();settingsScreen=2;
  final boolean byPackage=hide||coverOnly;
  final boolean[] enabled={prefs.getBoolean(CoverAllowlist.ENABLED,false)};
  final ArrayList<App> choices=new ArrayList<>(apps), visible=new ArrayList<>();
  final java.util.LinkedHashSet<String> selected=new java.util.LinkedHashSet<>(coverOnly?savedCoverAllowlist():hide
   ?prefs.getStringSet("hidden_cover_packages",java.util.Collections.<String>emptySet()):pins);
  final java.util.HashSet<String> installed=new java.util.HashSet<>();
  if(coverOnly)for(App app:choices)if(app.info.activityInfo.exported&&app.info.activityInfo.enabled)installed.add(app.info.activityInfo.packageName);
  if(coverOnly)selected.retainAll(installed);
  LinearLayout root=settingsRoot("Apps & favorites",new Runnable(){public void run(){returnFromSettingsLeaf(pickerReturnY);}});
  settingsHeading(root,coverOnly?"Cover app filter":hide?"Hidden apps":"Choose favorites",
   coverOnly?"Select apps you’ve confirmed open on the cover.":hide?"Hide checked apps from the cover list unless pinned.":"Pin the apps you reach for most.",
   compactSettings());
  final Switch gate=coverOnly?previewToggle(root,"Only show checked apps","Doesn’t change Niagara or remove your pins",enabled[0]):null;
  final LinearLayout strip=previewStrip(root);
  final LinearLayout drawerStrip=coverOnly?previewStrip(root):null;
  if(drawerStrip!=null&&compactSettings())drawerStrip.setVisibility(View.GONE);
  final EditText filter=themeInput("Search installed apps","",96);
  filter.setMinHeight(dp(SettingsRhythm.TARGET));filter.setPaddingRelative(dp(12),dp(8),dp(12),dp(8));
  LinearLayout.LayoutParams filterSpace=new LinearLayout.LayoutParams(-1,-2);filterSpace.topMargin=dp(6);filterSpace.bottomMargin=dp(8);
  root.addView(filter,filterSpace);
  final ListView list=new ListView(this);list.setChoiceMode(AbsListView.CHOICE_MODE_MULTIPLE);list.setFastScrollEnabled(false);list.setDivider(new ColorDrawable(SliverTheme.rule(themeSurface())));list.setDividerHeight(dp(1));root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  final TextView empty=label("",14,DIM);empty.setGravity(Gravity.CENTER);empty.setPadding(dp(12),dp(12),dp(12),dp(12));
  empty.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));list.setEmptyView(empty);
  final TextView save=SettingsSurface.footer(root,new PopupStyle(this),dp(4),"Cancel",
   ()->returnFromSettingsLeaf(pickerReturnY),"Save",()->{});
  final Runnable updateCount=new Runnable(){public void run(){
   save.setText("Save   ·   "+selected.size()+(hide?" hidden":coverOnly?" checked":" selected"));
   if(coverOnly){
    ArrayList<SettingsPreview.Item> shown=previewPins(coverPins(enabled[0],selected));
    showPreviewStrip(strip,shown.isEmpty()?"No favorites in preview":"Favorites preview",shown);
    showPreviewStrip(drawerStrip,enabled[0]&&selected.isEmpty()?"Check apps to preview":"A–Z and Search sample",coverDrawerPreview(enabled[0],selected));
   }else showPreviewStrip(strip,hide?"Visible app sample":"Cover order",hide?drawerSample(selected):previewPins(selectedPinOrder(selected)));
  }};
  if(gate!=null)gate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
   public void onCheckedChanged(CompoundButton view,boolean checked){enabled[0]=checked;updateCount.run();}
  });
  final Runnable rebuild=new Runnable(){public void run(){
   visible.clear();ArrayList<String> labels=new ArrayList<>();String q=normalize(filter.getText().toString());
   for(App app:choices)if((!coverOnly||installed.contains(app.info.activityInfo.packageName))&&(q.isEmpty()||normalize(app.label).contains(q))){visible.add(app);labels.add(app.label);}
   empty.setText(q.isEmpty()?"No apps are available to choose.":"No apps match your search.");
   list.clearChoices();list.setAdapter(new ArrayAdapter<String>(MainActivity.this,android.R.layout.simple_list_item_multiple_choice,labels){
    @Override public View getView(int position,View convert,android.view.ViewGroup parent){
     View row=super.getView(position,convert,parent);
     row.setMinimumHeight(dp(48));row.setPaddingRelative(dp(12),dp(5),dp(10),dp(5));
     if(row instanceof android.widget.CheckedTextView){
      android.widget.CheckedTextView label=(android.widget.CheckedTextView)row;
      label.setTextColor(INK);label.setTextSize(14);SliverFonts.apply(label,400);
      label.setCheckMarkTintList(android.content.res.ColorStateList.valueOf(accentColor()));
     }
     return row;
    }
   });
   for(int n=0;n<visible.size();n++)list.setItemChecked(n,selected.contains(pickerKey(visible.get(n),byPackage)));
   updateCount.run();
  }};
  filter.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int ct,int af){}public void onTextChanged(CharSequence s,int st,int before,int count){rebuild.run();}public void afterTextChanged(Editable e){}});
  list.setOnItemClickListener(new AdapterView.OnItemClickListener(){public void onItemClick(AdapterView<?> parent,View v,int position,long id){
   if(position<0||position>=visible.size())return;String key=pickerKey(visible.get(position),byPackage);
   if(list.isItemChecked(position))selected.add(key);else selected.remove(key);updateCount.run();
  }});
  save.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   if(coverOnly){
    if(enabled[0]&&selected.isEmpty()){SliverPanel.banner(MainActivity.this,"Check at least one app, or turn the filter off.");return;}
    prefs.edit().putBoolean(CoverAllowlist.ENABLED,enabled[0]).putStringSet(CoverAllowlist.PACKAGES,new java.util.HashSet<>(selected)).apply();
   }else if(hide)prefs.edit().putStringSet("hidden_cover_packages",new java.util.HashSet<>(selected)).apply();
   else{
    ArrayList<String> ordered=selectedPinOrder(selected);pins.clear();pins.addAll(ordered);
    prefs.edit().putString("pins",TextUtils.join("\n",pins)).apply();
   }
   CoverWidget.refreshAll(MainActivity.this);
   InputMethodManager ime=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(ime!=null)ime.hideSoftInputFromWindow(filter.getWindowToken(),0);returnFromSettingsLeaf(pickerReturnY);
  }});
  root.setFocusableInTouchMode(true);setContentView(root);root.requestFocus();rebuild.run();
 }
 private int wallpaperKind(){return Math.max(0,Math.min(4,prefs.getInt("wallpaper",4)));}
 private void wallpaperMenu(){stagedWallpaper=null;wallpaperChoiceGeneration++;openWallpaperPreview(wallpaperKind());}
 private void openWallpaperPreview(int selected){
  final int[] kind={selected};
  final Bitmap savedPhoto=wall!=null&&wall.photo!=null?wall.photo:BitmapFactory.decodeFile(new File(getFilesDir(),"wall.jpg").getAbsolutePath());
  LinearLayout body=customizePanel("Sliver app wallpaper","Changes the full Sliver app only. The Samsung cover widget keeps your cover wallpaper.",new Runnable(){public void run(){
   if(savingWallpaper)return;
   if(kind[0]!=3||stagedWallpaper==null){
    if(kind[0]==3&&savedPhoto==null){SliverPanel.banner(MainActivity.this,"Choose a photo first.");return;}
    applyWallpaperChoice(kind[0]);return;
   }
   saveWallpaperPhoto(stagedWallpaper);
  }});
  final SettingsPreview preview=new SettingsPreview(this);body.addView(preview,new LinearLayout.LayoutParams(-1,dp(175)));
  final TextView caption=label("",11,DIM);caption.setPadding(dp(2),dp(6),0,dp(4));body.addView(caption);
  final Runnable redraw=new Runnable(){public void run(){
   Bitmap photo=stagedWallpaper==null?savedPhoto:stagedWallpaper;
   String description=kind[0]==4?"Sample background · Android doesn’t provide your exact system wallpaper here"
     :kind[0]==3&&photo==null?"Sample background · choose a photo to preview it":"Sliver app preview · "+WALL_NAMES[kind[0]];
   caption.setText(description);
   View background=new Wall(kind[0]==4||(kind[0]==3&&photo==null)?0:kind[0],photo);
   preview.show(SettingsPreview.WALLPAPER,true,0,false,false,previewPins(pins),null,false,background);
  }};
  redraw.run();
  android.widget.RadioGroup options=previewChoices(body,WALL_NAMES,selected);
  options.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup g,int id){
   kind[0]=id-1;redraw.run();
  }});
  settingsLink(body,"+","Choose a photo","Preview it here before applying",new Runnable(){public void run(){
   Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
   try{startActivityForResult(pick,PICK_WALLPAPER);}catch(RuntimeException ex){SliverPanel.banner(MainActivity.this,"Open Sliver unfolded to select a photo.");}
  }});
 }
 private void applyWallpaperChoice(int kind){
  prefs.edit().putInt("wallpaper",kind).apply();
  if(wall!=null)wall.load();applyWallpaperMode();backFromCustomization();
 }
 private void saveWallpaperPhoto(final Bitmap photo){
  savingWallpaper=true;
  final int generation=wallpaperChoiceGeneration;
  new Thread(new Runnable(){public void run(){
   final File next=new File(getFilesDir(),"wall.next"), file=new File(getFilesDir(),"wall.jpg");
   boolean ok=false;
   try{
    boolean encoded;
    try(FileOutputStream stream=new FileOutputStream(next)){encoded=photo.compress(Bitmap.CompressFormat.JPEG,88,stream);}
    if(encoded){android.system.Os.rename(next.getAbsolutePath(),file.getAbsolutePath());ok=true;}
   }catch(Exception ignored){}
   if(!ok)next.delete();
   if(ok)prefs.edit().putInt("wallpaper",3).apply();
   final boolean saved=ok;runOnUiThread(new Runnable(){public void run(){
    savingWallpaper=false;
    if(isFinishing()||isDestroyed())return;
    if(saved){
     if(wall!=null)wall.load();applyWallpaperMode();
     if(generation==wallpaperChoiceGeneration&&settingsScreen==3)backFromCustomization();else refreshSettings();
    }else SliverPanel.banner(MainActivity.this,"Couldn’t save that photo.");
   }});
  }}).start();
 }
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  if(code==BACKUP_EXPORT||code==BACKUP_IMPORT){backupResult(code,data.getData());return;}
  if(code==PICK_COVER_PHOTO){
   final CoverPhotoResult callback=coverPhotoResult;final android.net.Uri uri=data.getData();
   if(callback==null)return;
   new Thread(new Runnable(){public void run(){
    Bitmap image=null;
    try{image=WidgetWallpaper.decode(MainActivity.this,uri);}catch(Exception ignored){}
    final Bitmap selected=image;runOnUiThread(new Runnable(){public void run(){
     if(coverPhotoResult!=callback||isFinishing()||isDestroyed())return;
     if(selected==null)SliverPanel.banner(MainActivity.this,"Couldn’t preview that photo.");
     else callback.accept(selected);
    }});
   }},"Sliver cover photo").start();return;
  }
  if(code!=PICK_WALLPAPER)return;
  if(settingsScreen!=3){customizationReturnY=0;settingsScreen=3;}
  final int generation=++wallpaperChoiceGeneration;
  final android.net.Uri selected=data.getData();
  new Thread(new Runnable(){public void run(){
   Bitmap decoded=null;
   try{
    ImageDecoder.Source source=ImageDecoder.createSource(getContentResolver(),selected);
    decoded=ImageDecoder.decodeBitmap(source,new ImageDecoder.OnHeaderDecodedListener(){public void onHeaderDecoded(ImageDecoder decoder,ImageDecoder.ImageInfo info,ImageDecoder.Source src){
     android.util.Size size=info.getSize();float scale=Math.min(1f,1200f/Math.max(size.getWidth(),size.getHeight()));
     decoder.setTargetSize(Math.max(1,Math.round(size.getWidth()*scale)),Math.max(1,Math.round(size.getHeight()*scale)));
     decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
    }});
   }catch(Exception ignored){}
   final Bitmap candidate=decoded;runOnUiThread(new Runnable(){public void run(){
    if(generation!=wallpaperChoiceGeneration||settingsScreen!=3||isFinishing()||isDestroyed())return;
    if(candidate==null){SliverPanel.banner(MainActivity.this,"Couldn’t preview that image.");return;}
    stagedWallpaper=candidate;openWallpaperPreview(3);
   }});
  }}).start();
 }
 private void applyWallpaperMode(){
  boolean system=settingsScreen==0&&prefs.getInt("wallpaper",4)==4;
  if(system)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
  else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
  getWindow().setBackgroundDrawable(new ColorDrawable(system?Color.TRANSPARENT:BG));
  getWindow().setFormat(system?android.graphics.PixelFormat.TRANSLUCENT:android.graphics.PixelFormat.OPAQUE);
  if(frame!=null)frame.setBackgroundColor(system?Color.TRANSPARENT:BG);
 }
 private void home(){
  int h=getResources().getConfiguration().screenHeightDp;boolean compact=h<340;
  LinearLayout clock=new LinearLayout(this);clock.setOrientation(LinearLayout.VERTICAL);clock.setGravity(Gravity.START);
  clock.setPadding(dp(10),0,0,dp(compact?4:13));
  TextClock time=new TextClock(this);time.setTextSize(compact?43:56);time.setTextColor(prefs.getBoolean(SliverTheme.TINT_KEY,false)?accentColor():INK);time.setFontFeatureSettings("tnum");time.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));time.setLetterSpacing(-.055f);time.setIncludeFontPadding(false);time.setFormat12Hour("EEE");time.setFormat24Hour("EEE");time.setAllCaps(true);time.setLetterSpacing(.06f);
  time.setShadowLayer(dp(4),0,dp(2),0x66000000);clock.addView(time);
  TextClock date=new TextClock(this);date.setTextSize(11);date.setLetterSpacing(.095f);date.setTypeface(Typeface.DEFAULT,Typeface.BOLD);date.setTextColor(accentColor());date.setFormat12Hour("h:mm   MMM d");date.setFormat24Hour("HH:mm   MMM d");date.setAllCaps(true);date.setPadding(dp(2),dp(4),0,0);clock.addView(date);
  content.addView(clock,new LinearLayout.LayoutParams(-1,-2));
  for(String key:pins)for(App a:apps)if(a.key.equals(key)){row(a,true,false);break;}
 }
 private final class Wall extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  Bitmap photo;
  int kind;
  Wall(){super(MainActivity.this);load();}
  Wall(int kind,Bitmap photo){super(MainActivity.this);this.kind=kind;this.photo=photo;}
  void load(){kind=prefs.getInt("wallpaper",4);photo=kind==3?BitmapFactory.decodeFile(new File(getFilesDir(),"wall.jpg").getAbsolutePath()):null;invalidate();}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
   if(kind==3&&photo!=null){
    float scale=Math.max(w/photo.getWidth(),h/photo.getHeight()),cw=photo.getWidth()*scale,ch=photo.getHeight()*scale;
    c.drawBitmap(photo,null,new android.graphics.RectF((w-cw)/2,(h-ch)/2,(w+cw)/2,(h+ch)/2),p);
    c.drawColor(0x85000000);return;
   }
   if(kind==4){c.drawColor(0x30000000);return;}
   if(kind==2){c.drawColor(Color.BLACK);return;}
   c.drawColor(kind==1?0xff191d25:BG);
   p.setShader(new RadialGradient(w*.88f,h*.22f,Math.max(w,h)*.79f,new int[]{kind==1?0xff545e70:0xff26374d,kind==1?0xff282f3b:0xff131923,kind==1?0xff15191f:BG},new float[]{0,.44f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);
   p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(kind==1?0x425a718d:0x55567091);
   float cx=w*.99f,cy=h*.41f,rx=w*.48f,ry=w*.35f;
   c.save();c.rotate(-28,cx,cy);c.drawOval(cx-rx,cy-ry,cx+rx,cy+ry,p);p.setColor(0x335d7693);c.drawOval(cx-rx*1.13f,cy-ry*1.17f,cx+rx*1.13f,cy+ry*1.17f,p);c.restore();p.setStyle(Paint.Style.FILL);
  }
 }
 private void section(String s,int color){TextView title=label(s,11,color);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);SliverFonts.apply(title,600);title.setLetterSpacing(.12f);title.setPadding(dp(10),0,0,0);content.addView(title,new LinearLayout.LayoutParams(-1,dp(26)));}
 private void render(boolean top){
  if(content==null)return;
  int y=top?0:scroll.getScrollY();
  content.removeAllViews();letterRows.clear();
  String q=normalize(search.getText().toString());boolean filtered=search.getVisibility()==View.VISIBLE;
  if(!filtered)home();
  boolean names=prefs.getBoolean("drawer_labels",true);
  String last="";int shown=0;
  for(App a:apps){
   if(filtered&&!normalize(a.label).contains(q))continue;
   if(!a.bucket.equals(last)){section(a.bucket,DIM);letterRows.put(a.bucket,content.getChildAt(content.getChildCount()-1));last=a.bucket;}
   row(a,false,filtered||names);shown++;
  }
  if(shown==0&&filtered)section("NO MATCHES",DIM);
  if(!filtered){
   TextView gear=label("⚙   Sliver settings",14,accentColor());gear.setPadding(dp(10),0,0,0);touchFeedback(gear);
   gear.setOnClickListener(new View.OnClickListener(){public void onClick(View v){options();}});
   content.addView(gear,new LinearLayout.LayoutParams(-1,dp(46)));letterRows.put("⚙",gear);
  }

  final int restore=y;scroll.post(new Runnable(){@Override public void run(){scroll.scrollTo(0,restore);}});
 }
 private void row(final App a,boolean pinned,boolean names){
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(10),0,dp(5),0);touchFeedback(r);
  r.setContentDescription(a.label);
  ImageView icon=new ImageView(this);
  android.graphics.drawable.Drawable styled=systemIcons==null?a.info.loadIcon(getPackageManager()):systemIcons.drawable(ComponentName.unflattenFromString(a.key),a.info);
  icon.setImageDrawable(styled);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  int iconSize=AppIconSize.view(prefs,28);r.addView(icon,new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
  if(names){
   TextView name=label(a.label,15,INK);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);name.setPadding(dp(13),0,0,0);r.addView(name,new LinearLayout.LayoutParams(0,-1,1));
  }
  r.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){launch(a);}});
  r.setOnLongClickListener(new View.OnLongClickListener(){@Override public boolean onLongClick(View v){pinMenu(a);return true;}});
  content.addView(r,new LinearLayout.LayoutParams(-1,dp(AppIconSize.row(prefs.getBoolean("compact_rows",false)?38:45,iconSize))));
 }
 private void pinMenu(final App a){
  if(pins.contains(a.key)){
   SliverPanel.show(this,a.label,null,true,
    new SliverPanel.Action("Move to top",true,new Runnable(){public void run(){changePin(a,true);}}),
    new SliverPanel.Action("Unpin",false,new Runnable(){public void run(){changePin(a,false);}}),
    new SliverPanel.Action("Cancel",false,null));
  }else SliverPanel.show(this,a.label,null,true,
   new SliverPanel.Action("Pin to top",true,new Runnable(){public void run(){changePin(a,true);}}),
   new SliverPanel.Action("Cancel",false,null));
 }
 private void changePin(App app,boolean moveToTop){
  pins.remove(app.key);if(moveToTop)pins.add(0,app.key);
  prefs.edit().putString("pins",TextUtils.join("\n",pins)).apply();CoverWidget.refreshAll(this);render(true);
 }
 private void launch(App a){
  try{
   Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(ComponentName.unflattenFromString(a.key)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
   Display current=getWindow().getDecorView().getDisplay();int display=current==null?Display.DEFAULT_DISPLAY:current.getDisplayId();
   if(display==Display.DEFAULT_DISPLAY){startActivity(i);return;}
   if(android.os.Build.VERSION.SDK_INT<29||!getSystemService(ActivityManager.class).isActivityStartAllowedOnDisplay(this,display,i)){unavailable(a);return;}
   ActivityOptions op=ActivityOptions.makeBasic();op.setLaunchDisplayId(display);startActivity(i,op.toBundle());
  } catch(RuntimeException e){unavailable(a);}
 }
 private void unavailable(App a){SliverPanel.banner(this,a.label+" can’t open on this display. Try adding it directly in MultiStar.");}
}
