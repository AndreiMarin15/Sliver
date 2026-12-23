package me.arc.sliver;

import me.arc.sliver.appearance.DesignEditions;
import me.arc.sliver.appearance.DirectCoverWallpapers;
import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.favorites.CoverFavoriteActions;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.settings.SettingsRhythm;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPress;
import me.arc.sliver.widget.WidgetStatus;

import android.app.Activity;
import android.content.Intent;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.HorizontalScrollView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** User-selected photos only via Android's document picker; no storage grant. */
public final class DirectCoverWallpaperSettings extends Activity {
 private InnerSurface.Profile innerProfile;
 @Override public android.content.SharedPreferences getSharedPreferences(String name,int mode){
  if(!"sliver".equals(name)||!InnerSurface.requested(this))return super.getSharedPreferences(name,mode);
  if(innerProfile==null)innerProfile=new InnerSurface.Profile(super.getSharedPreferences(name,mode));
  return innerProfile;
 }

 private static final int PICK=6431;
 private FrameLayout preview;
 private TextView levelLabel,feedback,apply,theme,photo,myPhoto,wallpaperName;
 private final TextView[] artwork=new TextView[DirectCoverWallpapers.LAST+1];
 private SeekBar slider;
 private Switch dimToggle;
 private Bitmap draft;
 private ScrubPalette palette;
 private int strength,savedStrength,selection,savedSelection;
 private boolean savedDim,hasSavedPhoto;
 private boolean dirty,busy,dim,saving;

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  strength=savedStrength=DirectCoverWallpaper.strength(this);
  dim=savedDim=DirectCoverWallpaper.dimEnabled(this);
  palette=DirectCoverWallpaper.palette(this);
  selection=savedSelection=DirectCoverWallpaper.selected(this);
  hasSavedPhoto=DirectCoverWallpaper.exists(this);
  PopupStyle ui=new PopupStyle(this);
  SettingsSurface screen=new SettingsSurface(this,ui,"Cover wallpaper",
   "Preview how it looks behind your apps. Samsung’s wallpaper stays as it is.",this::onBackPressed);
  LinearLayout column=screen.content;
  screen.section(column,"LIVE PREVIEW");
  wallpaperName=ui.text("",12,ui.muted);wallpaperName.setGravity(Gravity.CENTER);
  wallpaperName.setMinHeight(ui.dp(25));column.addView(wallpaperName,new LinearLayout.LayoutParams(-1,-2));
  preview=new FrameLayout(this);int size=ui.dp(Math.max(144,Math.min(ui.compact?195:272,ui.height()/3)));
  LinearLayout.LayoutParams frame=new LinearLayout.LayoutParams(size,Math.round(size*1.08f));frame.gravity=Gravity.CENTER_HORIZONTAL;
  frame.bottomMargin=ui.dp(ui.compact?12:20);column.addView(preview,frame);
  int radius=ui.dp(26);
  preview.setOutlineProvider(new ViewOutlineProvider(){
   @Override public void getOutline(View view,android.graphics.Outline outline){
    outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),radius);
   }
  });
  preview.setClipToOutline(true);preview.setAccessibilityPaneTitle("Cover wallpaper preview");
  buildSample(ui);

  addGallery(column,ui);
  TextView sourceLabel=ui.title("Background source",14);
  sourceLabel.setPadding(0,ui.dp(12),0,0);column.addView(sourceLabel);
  LinearLayout source=vertical();source.setBackground(ui.fill(ui.raised,17));source.setPadding(ui.dp(6),ui.dp(4),ui.dp(6),ui.dp(4));
  LinearLayout.LayoutParams group=new LinearLayout.LayoutParams(-1,-2);group.topMargin=ui.dp(7);column.addView(source,group);
  myPhoto=sourceButton(ui,source,"My photo",this::selectPhoto);
  photo=sourceButton(ui,source,"Choose photo…",this::pick);
  theme=sourceButton(ui,source,"Use theme background",()->{
   if(busy)return;
   selection=DirectCoverWallpapers.THEME;feedback.setText("");refresh();
  });
  dimToggle=new Switch(this);dimToggle.setText("Dim photo");dimToggle.setTextColor(ui.ink);
  dimToggle.setShowText(false);dimToggle.setMinHeight(ui.dp(48));dimToggle.setChecked(dim);
  dimToggle.setPadding(ui.dp(12),0,ui.dp(12),0);source.addView(dimToggle);
  levelLabel=ui.text("",12,ui.muted);levelLabel.setPadding(ui.dp(12),ui.dp(4),0,0);source.addView(levelLabel);
  slider=new SeekBar(this);slider.setContentDescription("Dimming amount");slider.setMax(100);slider.setProgress(100-strength);
  source.addView(slider,new LinearLayout.LayoutParams(-1,ui.dp(48)));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){}
   public void onProgressChanged(SeekBar b,int n,boolean changed){strength=100-n;refresh();}
  });
  dimToggle.setOnCheckedChangeListener((button,checked)->{dim=checked;refresh();});
  TextView note=ui.text("Applies to Direct Cover only. The optional Samsung widget is unchanged.",12,ui.muted);
  note.setPadding(ui.dp(2),ui.dp(9),ui.dp(2),0);column.addView(note);
  feedback=ui.text("",13,ui.muted);feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);column.addView(feedback);

  apply=SettingsSurface.footer(screen.root,ui,ui.dp(SettingsRhythm.pageInset(ui.compact)),"Cancel",this::onBackPressed,"Apply wallpaper",this::save);
  if(state==null)SliverMotion.page(column,true);
  if(selection==DirectCoverWallpapers.PHOTO)selectPhoto();
  else refresh();
 }
 private void selectPhoto(){
  if(busy)return;
  if(draft!=null){selection=DirectCoverWallpapers.PHOTO;feedback.setText("");refresh();return;}
  if(!hasSavedPhoto)return;
  busy=true;refresh();
  new Thread(()->{
   Bitmap saved=DirectCoverWallpaper.load(getApplicationContext());
   runOnUiThread(()->{
    if(!live())return;
    busy=false;draft=saved;
    if(saved==null)feedback.setText("Couldn’t read the saved photo. You can choose a replacement.");
    else{selection=DirectCoverWallpapers.PHOTO;feedback.setText("");}
    refresh();
   });
  },"Sliver saved wallpaper preview").start();
 }
 private LinearLayout vertical(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);return box;
 }
 private int contentWidth(PopupStyle ui){
  int width=getResources().getConfiguration().screenWidthDp;
  return width>440?ui.dp(440):-1;
 }
 private LinearLayout centered(LinearLayout shell,PopupStyle ui,int height){
  LinearLayout box=new LinearLayout(this);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(contentWidth(ui),ui.dp(height));lp.gravity=Gravity.CENTER_HORIZONTAL;
  shell.addView(box,lp);return box;
 }
 private TextView sourceButton(PopupStyle ui,LinearLayout group,String label,Runnable action){
  TextView v=ui.button(label,false,action);v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  v.setBackground(ui.ripple(ui.raised,12));group.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;
 }
 private void addGallery(LinearLayout column,PopupStyle ui){
  column.addView(ui.title("Wallpapers",14));
  HorizontalScrollView gallery=new HorizontalScrollView(this);
  gallery.setHorizontalScrollBarEnabled(false);gallery.setClipToPadding(false);
  LinearLayout track=new LinearLayout(this);
  track.setPadding(0,ui.dp(8),0,ui.dp(2));gallery.addView(track);
  for(int index=DirectCoverWallpapers.FIRST;index<=DirectCoverWallpapers.LAST;index++){
   final int id=index;
   String name=DirectCoverWallpapers.name(id);
   LinearLayout card=vertical();card.setPadding(ui.dp(4),ui.dp(4),ui.dp(4),ui.dp(4));
   card.setBackground(ui.ripple(ui.raised,13));
   View swatch=new View(this);swatch.setBackground(DirectCoverWallpapers.drawable(id,palette.light));
   swatch.setOutlineProvider(new ViewOutlineProvider(){
    @Override public void getOutline(View v,android.graphics.Outline outline){
     outline.setRoundRect(0,0,v.getWidth(),v.getHeight(),ui.dp(9));
    }
   });
   swatch.setClipToOutline(true);card.addView(swatch,new LinearLayout.LayoutParams(-1,ui.dp(ui.compact?51:62)));
   TextView label=ui.text(name,11,ui.ink);
   label.setGravity(Gravity.CENTER);label.setMaxLines(2);
   label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   card.addView(label,new LinearLayout.LayoutParams(-1,ui.dp(29)));
   artwork[id]=label;
   card.setContentDescription(name);card.setFocusable(true);
   SliverPress.control(card,false,v->{if(!busy){selection=id;feedback.setText("");refresh();}});
   LinearLayout.LayoutParams tile=new LinearLayout.LayoutParams(ui.dp(ui.compact?83:91),-2);tile.rightMargin=ui.dp(8);
   track.addView(card,tile);
  }
  column.addView(gallery,new LinearLayout.LayoutParams(-1,-2));
 }
 private void buildSample(PopupStyle ui){
  LinearLayout sample=vertical();
  int pad=ui.dp(ui.compact?12:17);sample.setPadding(pad,pad,pad,pad);
  preview.addView(sample,new FrameLayout.LayoutParams(-1,-1));
  SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  if(prefs.getBoolean("widget_clock_enabled",true)){
   View clock=sampleClock(prefs);
   if(clock!=null)sample.addView(clock,new LinearLayout.LayoutParams(-1,-2));
   else{
    android.widget.TextClock time=new android.widget.TextClock(this);
    time.setTextColor(palette.clock);time.setTextSize(30);SliverFonts.apply(time,500);sample.addView(time);
   }
  }
  CoverSlotPreview.mount(preview,prefs,palette,WidgetStatus.agendaEnabled(this),prefs.getBoolean(CoverGridPolicy.ENABLED,false),false);
  boolean names=prefs.getBoolean("direct_cover_favorite_names",prefs.getBoolean("drawer_labels",true));
  PackageManager pm=getPackageManager();int shown=0;
  final SystemIcons icons=new SystemIcons(this);
  if(palette.light&&DesignEditions.paper(prefs.getInt(SliverTheme.SURFACE_KEY,0)))icons.setCoverOutlineInk(palette.ink);
  int iconDp=Math.min(24,AppIconSize.favorite(prefs));
  for(String key:CoverFavoriteActions.read(prefs.getString("pins",""))){
   if(shown>=(ui.compact?2:3))break;
   ComponentName component=ComponentName.unflattenFromString(key);
   if(component==null)continue;
   try{
    ActivityInfo app=pm.getActivityInfo(component,0);
    LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
    ImageView icon=new ImageView(this);
    ResolveInfo info=new ResolveInfo();info.activityInfo=app;
    android.graphics.drawable.Drawable iconArt=icons.coverRowDrawable(component,info,iconDp);
    icon.setImageDrawable(iconArt==null?app.loadIcon(pm):iconArt);
    CharSequence label=app.loadLabel(pm);icon.setContentDescription(names?null:label);
    row.addView(icon,new LinearLayout.LayoutParams(ui.dp(iconDp),ui.dp(iconDp)));
    if(names){
     TextView name=ui.text(label,12,palette.ink);name.setPadding(ui.dp(8),0,0,0);
     name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
     row.addView(name,new LinearLayout.LayoutParams(0,-2,1));SliverFonts.apply(name,400);
    }
    sample.addView(row,new LinearLayout.LayoutParams(-1,ui.dp(28)));shown++;
   }catch(PackageManager.NameNotFoundException|RuntimeException missing){}
  }
 }
 private View sampleClock(SharedPreferences prefs){
  try{
   int style=CoverClockStyle.valid(prefs.getInt(CoverWidget.CLOCK_SKIN,0));
   View root=LayoutInflater.from(this).inflate(CoverClockStyle.layout(style),null);
   LinearLayout content=root.findViewById(R.id.widget_cover_content);
   View header=content.getChildAt(0);content.removeView(header);
   for(int id:new int[]{R.id.widget_search,R.id.widget_list_scrub,R.id.widget_agenda,R.id.widget_battery,
     R.id.widget_battery_inline,R.id.widget_quick_capture,R.id.widget_quick_tool,R.id.widget_split_battery_gap}){
    View v=header.findViewById(id);if(v!=null)v.setVisibility(View.GONE);
   }
   TextView date=header.findViewById(R.id.widget_date);if(date!=null)date.setTextColor(palette.accent);
   TextView time=header.findViewById(R.id.widget_clock);if(time!=null)time.setTextColor(palette.clock);
   for(int id:CoverClockStyle.tintExtras(style)){
    View v=header.findViewById(id);if(v instanceof TextView)((TextView)v).setTextColor(palette.clock);
   }
   DynamicClockDetails.preview(this,header,style,true,palette.accent,palette.light,null,-1);
   return header;
  }catch(RuntimeException unavailable){return null;}
 }
 private boolean hasChanges(){
  return selection!=savedSelection||(selection==DirectCoverWallpapers.PHOTO&&(dirty||dim!=savedDim||strength!=savedStrength));
 }

 @Override public void onBackPressed(){if(!saving)super.onBackPressed();}
 private boolean live(){return !isFinishing()&&!isDestroyed();}
 private void refresh(){
  DirectCoverWallpaper.preview(this,preview,palette,selection,draft,dim?100-strength:0);
  wallpaperName.setText(DirectCoverWallpapers.name(selection)+"  ·  Direct Cover preview");
  for(int id=DirectCoverWallpapers.FIRST;id<artwork.length;id++){
   TextView label=artwork[id];View card=(View)label.getParent();
   boolean chosen=selection==id;card.setSelected(chosen);card.setEnabled(!busy);
   label.setText((chosen?"✓ ":"")+DirectCoverWallpapers.name(id));
  }
  boolean photoSelected=selection==DirectCoverWallpapers.PHOTO;
  boolean themeSelected=selection==DirectCoverWallpapers.THEME;
  boolean showDim=photoSelected&&draft!=null;
  levelLabel.setText("Dimming  ·  "+(100-strength)+"%");
  myPhoto.setVisibility(hasSavedPhoto||draft!=null?View.VISIBLE:View.GONE);
  myPhoto.setEnabled(!busy&&!photoSelected);myPhoto.setText(photoSelected?"✓   My photo":"My photo");
  photo.setEnabled(!busy);photo.setAlpha(busy?.5f:1f);photo.setText(hasSavedPhoto||draft!=null?"Change photo…":"Choose photo…");
  theme.setEnabled(!busy&&!themeSelected);theme.setAlpha(busy?.53f:1f);
  theme.setText(themeSelected?"✓   Theme background":"Use theme background");
  dimToggle.setVisibility(showDim?View.VISIBLE:View.GONE);dimToggle.setEnabled(!busy);
  apply.setEnabled(!busy&&hasChanges());apply.setAlpha(apply.isEnabled()?1f:.42f);
  int visibility=dim&&showDim?View.VISIBLE:View.GONE;
  levelLabel.setVisibility(visibility);
  slider.setVisibility(visibility);
  slider.setEnabled(!busy);
 }
 private void pick(){
  if(busy)return;
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
   .setType("image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  try{startActivityForResult(i,PICK);}
  catch(RuntimeException e){feedback.setText("Open Sliver unfolded to choose a photo.");}
 }
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;
  final android.net.Uri uri=data.getData();busy=true;feedback.setText("Preparing preview…");refresh();
  new Thread(()->{
   Bitmap image=null;
   try{image=DirectCoverWallpaper.decode(getApplicationContext(),uri);}catch(Exception unavailable){}
   final Bitmap loaded=image;
   runOnUiThread(()->{
    if(!live())return;
    busy=false;
    if(loaded==null){feedback.setText("Couldn’t read that photo. Try another image.");refresh();return;}
    draft=loaded;dirty=true;selection=DirectCoverWallpapers.PHOTO;feedback.setText("");refresh();
   });
  },"Sliver selected wallpaper preview").start();
 }
 private void save(){
  if(busy||!hasChanges())return;
  busy=saving=true;refresh();
  final Bitmap image=draft;
  final int source=selection, visibility=strength;
  final boolean photoSelected=source==DirectCoverWallpapers.PHOTO,edited=dirty,dimEnabled=dim;
  new Thread(()->{
   boolean done=!photoSelected||!edited||DirectCoverWallpaper.save(getApplicationContext(),image);
   if(done){
    SharedPreferences.Editor write=getSharedPreferences("sliver",MODE_PRIVATE).edit().putInt(DirectCoverWallpaper.SELECTED,source);
    if(photoSelected)write.putInt(DirectCoverWallpaper.STRENGTH,visibility).putBoolean(DirectCoverWallpaper.DIM_ENABLED,dimEnabled);
    done=write.commit();
   }
   final boolean saved=done;
   runOnUiThread(()->{
    if(saved)DirectCoverService.wallpaperChanged();
    if(!live())return;
    if(saved){setResult(RESULT_OK);finish();}
    else{busy=saving=false;feedback.setText("Couldn’t save your wallpaper.");refresh();}
   });
  },"Sliver apply Direct Cover wallpaper").start();
 }
}
