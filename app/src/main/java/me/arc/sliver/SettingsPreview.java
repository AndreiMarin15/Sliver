package me.arc.sliver;

import me.arc.sliver.appearance.DesignEditions;
import me.arc.sliver.appearance.DirectCoverWallpapers;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.appearance.WallpaperHalo;
import me.arc.sliver.appearance.WidgetWallpaper;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.CoverGridWidgets;
import me.arc.sliver.widget.WidgetStatus;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import java.util.List;

/** In-process visual preview: never binds a real widget, opens an app or changes a preference. */
final class SettingsPreview extends FrameLayout {
 static final int COVER=0, DRAWER=1, WALLPAPER=2, FAVORITES=3;
 private boolean directCover,clockOnly,studioWallpaper;
 void setDirectCover(boolean direct){directCover=direct;}
 void setClockOnly(boolean only){clockOnly=only;}
 void setStudioWallpaper(boolean enabled){studioWallpaper=enabled;}
 private Integer overrideAccent;
 private Boolean overrideBatteryInline,overrideBatteryDetails,overrideAgendaTitles;
 private boolean overrideTint;
 private int overrideSurface,overrideFinish,overrideOpacity;
 private Bitmap overridePhoto;
 private Boolean overrideDynamicDetails,overrideSolarDots;private int overrideDayPhase=-1,overrideSolarDockSize=-1;
 void setSolarSplitSizePreview(int value){overrideSolarDockSize=value;}
 void setDynamicPreview(Boolean dynamic,int phase,Boolean solarDots){overrideDynamicDetails=dynamic;overrideDayPhase=phase;overrideSolarDots=solarDots;}
 private ImageView livePhoto,liveOrbit,liveHalo;
 private Boolean overrideHaloEnabled;
 private int overrideHaloIntensity,haloDesign;
 private Integer overrideHaloDesign;
 void setHaloDesign(int design){
  overrideHaloDesign=WallpaperHalo.design(design);haloDesign=overrideHaloDesign;
  if(overrideHaloEnabled!=null)renderHalo(overrideHaloEnabled,overrideHaloIntensity);
 }
 private boolean haloLight;
 void setHaloPreview(boolean enabled,int intensity){
  overrideHaloEnabled=enabled;overrideHaloIntensity=intensity;renderHalo(enabled,intensity);
 }
 private void renderHalo(boolean enabled,int intensity){
  if(liveHalo==null)return;
  int alpha=WallpaperHalo.alpha(intensity);
  liveHalo.setVisibility(enabled&&alpha>0?VISIBLE:GONE);
  if(enabled&&alpha>0){liveHalo.setImageResource(WallpaperHalo.art(haloLight,haloDesign));liveHalo.setImageAlpha(alpha);}
 }
 private static java.lang.ref.WeakReference<Bitmap> orbitSample=new java.lang.ref.WeakReference<>(null);
 private Bitmap orbitPreview(){
  Bitmap b=orbitSample.get();
  if(b==null){
   android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
   options.inSampleSize=2;
   b=android.graphics.BitmapFactory.decodeResource(getResources(),R.drawable.silver_orbit_preview,options);
   orbitSample=new java.lang.ref.WeakReference<>(b);
  }
  return b;
 }
 private int liveSurface,liveAccent,liveFinish;
 private static final int INK=0xffeef3fa, DIM=0xffaebbd1;
 static final class Item {
  final String name;
  final Drawable icon;
  Item(String name,Drawable icon){this.name=name;this.icon=icon;}
 }
 SettingsPreview(Context c){super(c);setClipToOutline(true);setBackground(tile(new int[]{0xff25344a,0xff131c2b,0xff0e131c}));}
 void setTheme(int raw,boolean tint,int surface,int finish,int opacity,Bitmap photo){
  overrideAccent=raw;overrideTint=tint;overrideSurface=surface;overrideFinish=finish;overrideOpacity=opacity;overridePhoto=photo;
 }
 void updateOpacity(int value){
  if(overrideAccent!=null)overrideOpacity=value;
  int wash=SliverTheme.backdrop(liveSurface,liveAccent,liveFinish,value);
  if(SliverTheme.orbitGlow(liveSurface,liveFinish)){
   setBackground(tile(new int[]{0xff292b2e,0xff25272a,0xff202124}));
   if(liveOrbit!=null)liveOrbit.setImageAlpha(SliverTheme.orbitAlpha(value));
  }else if(liveSurface==SliverTheme.CREAM_SURFACE&&liveFinish!=SliverTheme.PHOTO){
   int strength=SliverTheme.wallpaperBlend(liveSurface,liveFinish)?100:SliverTheme.creamGradientAlpha(liveFinish,value)*100/255;
   GradientDrawable sample=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{
    SliverTheme.mix(0xffecc2d2,SliverTheme.CREAM_PINK,strength),
    SliverTheme.mix(0xfff4dce0,SliverTheme.CREAM_MID,strength),
    SliverTheme.mix(0xffffecda,SliverTheme.CREAM_END,strength)});
   sample.setCornerRadius(dp(15));setBackground(sample);
  }else if(SliverTheme.wallpaperBlend(liveSurface,liveFinish)){
   GradientDrawable sample=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
    new int[]{SliverTheme.MAUVE_WALLPAPER_FLOOR,0xffa48da1,0xffada4a9});
   sample.setCornerRadius(dp(15));setBackground(sample);
  }
  else if(SliverTheme.charcoalWallpaperSurface(liveSurface))
   setBackground(tile(new int[]{SliverTheme.blendOver(wash,0xff232425),SliverTheme.blendOver(wash,0xff282a2c),SliverTheme.blendOver(wash,0xff212122)}));
  else setBackground(tile(new int[]{SliverTheme.blendOver(wash,0xff263549),SliverTheme.blendOver(wash,0xff141d2c),SliverTheme.blendOver(wash,0xff0e131c)}));
  if(livePhoto!=null)livePhoto.setImageAlpha(WidgetWallpaper.alphaForPercent(value));
 }
 void setBatteryPreview(boolean inline,boolean details){overrideBatteryInline=inline;overrideBatteryDetails=details;}
 void setAgendaTitles(boolean enabled){overrideAgendaTitles=enabled;}
 private int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
 private GradientDrawable tile(int[] colors){
  GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TR_BL,colors);
  d.setCornerRadius(dp(15));return d;
 }
 private TextView text(String s,int size,int color){
  TextView v=new TextView(getContext());v.setText(s);v.setTextSize(size);v.setTextColor(color);
  v.setIncludeFontPadding(false);v.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
  v.setSingleLine(true);v.setEllipsize(TextUtils.TruncateAt.END);return v;
 }
 private TextClock clock(String a,String b,int size){
  TextClock t=new TextClock(getContext());t.setFormat12Hour(a);t.setFormat24Hour(b);t.setTextSize(size);
  t.setSingleLine(true);t.setTextColor(INK);t.setIncludeFontPadding(false);return t;
 }
 void show(int mode,boolean clockVisible,int style,boolean labels,boolean dense,List<Item> items,BatteryDisplay battery,
           boolean agenda,View wallpaper){
  android.content.SharedPreferences pref=getContext().getSharedPreferences("sliver",Context.MODE_PRIVATE);
  int raw=overrideAccent==null?pref.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER):overrideAccent;
  boolean tint=overrideAccent==null?pref.getBoolean(SliverTheme.TINT_KEY,false):overrideTint;
  int surface=overrideAccent==null?pref.getInt(SliverTheme.SURFACE_KEY,0):overrideSurface;
  int finish=SliverTheme.finish(overrideAccent==null?pref.getInt(SliverTheme.COVER_KEY,0):overrideFinish);
  int opacity=overrideAccent==null?pref.getInt(SliverTheme.OPACITY_KEY,100):overrideOpacity;
  boolean blush=mode==COVER&&SliverTheme.lightCover(surface,finish,opacity);
  int accent=mode==COVER?SliverTheme.coverAccent(raw,surface,finish,opacity):SliverTheme.readable(raw);
  int foreground=blush?SliverTheme.coverInk(surface):INK;
  removeAllViews();livePhoto=null;liveOrbit=null;liveHalo=null;
  if(mode==COVER){
   liveSurface=surface;liveAccent=raw;
   liveFinish=finish;
   if(liveFinish==SliverTheme.PHOTO){
    Bitmap photo=overridePhoto==null?WidgetWallpaper.load(getContext()):overridePhoto;
    if(photo!=null){
     livePhoto=new ImageView(getContext());livePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
     livePhoto.setImageBitmap(photo);addView(livePhoto,new FrameLayout.LayoutParams(-1,-1));
    }
   }
   if(SliverTheme.orbitGlow(surface,finish)){
    liveOrbit=new ImageView(getContext());
    liveOrbit.setScaleType(ImageView.ScaleType.FIT_XY);
    liveOrbit.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    liveOrbit.setImageResource(R.drawable.widget_orbit_soft);
    addView(liveOrbit,new FrameLayout.LayoutParams(-1,-1));
   }
   updateOpacity(opacity);
   if(surface==SliverTheme.ORBIT_SURFACE&&finish==0&&wallpaper==null){
    ImageView arc=new ImageView(getContext());
    arc.setScaleType(ImageView.ScaleType.CENTER_CROP);
    arc.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    arc.setImageBitmap(orbitPreview());
    addView(arc,new FrameLayout.LayoutParams(-1,-1));
   }
   int art=DesignEditions.artwork(surface,finish,opacity);
   if(art!=0){
    ImageView design=new ImageView(getContext());design.setImageResource(art);design.setImageAlpha(255*SliverTheme.opacity(opacity)/100);
    design.setScaleType(ImageView.ScaleType.FIT_XY);design.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    addView(design,new FrameLayout.LayoutParams(-1,-1));
   }
   if(SliverTheme.pixelArt(surface,finish,opacity)){
    ImageView stars=new ImageView(getContext());stars.setImageResource(surface==SliverTheme.CREAM_SURFACE?R.drawable.widget_cream_sky:surface==SliverTheme.MAUVE_SURFACE?R.drawable.widget_mauve_sky:surface==SliverTheme.STRAWBERRY_SURFACE?R.drawable.widget_strawberry_sky:R.drawable.widget_pixel_sky);
    stars.setScaleType(ImageView.ScaleType.FIT_XY);stars.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    addView(stars,new FrameLayout.LayoutParams(-1,-1));
   }
  }else setBackground(tile(new int[]{SliverTheme.mix(SliverTheme.card(surface),accent,12),SliverTheme.card(surface),SliverTheme.background(surface)}));
  if(wallpaper!=null)addView(wallpaper,new FrameLayout.LayoutParams(-1,-1));
  boolean grid=directCover&&mode==COVER&&pref.getBoolean(CoverGridPolicy.ENABLED,false);
  boolean fullDirect=directCover&&mode==COVER&&!clockOnly;
  ScrubPalette samplePalette=ScrubPalette.resolve(surface,raw,finish,opacity,true);
  // Keep deliberate theme/halo draft imagery. In ordinary cover settings use the actual wallpaper source.
  int studioArt=studioWallpaper?DirectCoverWallpapers.studioArt(surface):DirectCoverWallpapers.THEME;
  if(fullDirect&&DirectCoverWallpapers.art(studioArt)&&overrideAccent!=null&&wallpaper==null){
   setBackground(DirectCoverWallpapers.drawable(studioArt,samplePalette.light));
   for(int i=0;i<getChildCount();i++)getChildAt(i).setVisibility(GONE);
  }
  if(fullDirect&&overrideAccent==null&&wallpaper==null){
   DirectCoverWallpaper.apply(getContext(),this,samplePalette);
   for(int i=0;i<getChildCount();i++)getChildAt(i).setVisibility(GONE);
  }
  LinearLayout scene=new LinearLayout(getContext());scene.setOrientation(LinearLayout.VERTICAL);
  scene.setPadding(dp(6),dp(3),dp(7),dp(5));addView(scene,new FrameLayout.LayoutParams(-1,-1));
  if(mode==COVER){
   View widget=LayoutInflater.from(getContext()).inflate(CoverClockStyle.layout(style),scene,false);
   LinearLayout coverContent=widget.findViewById(R.id.widget_cover_content);
   View header=coverContent.getChildAt(0);coverContent.removeViewAt(0);
   liveHalo=header.findViewById(R.id.widget_wallpaper_halo);haloLight=blush;
   haloDesign=overrideHaloDesign==null?WallpaperHalo.design(pref.getInt(WallpaperHalo.STYLE,0)):overrideHaloDesign;
   renderHalo(overrideHaloEnabled==null?pref.getBoolean(WallpaperHalo.ENABLED,false):overrideHaloEnabled,
    overrideHaloEnabled==null?pref.getInt(WallpaperHalo.INTENSITY,WallpaperHalo.DEFAULT):overrideHaloIntensity);
   LinearLayout.LayoutParams headerParams=new LinearLayout.LayoutParams(-1,-2);
   headerParams.setMarginStart(dp(6));scene.addView(header,headerParams);
   header.findViewById(R.id.widget_clock_block).setVisibility(clockVisible?VISIBLE:GONE);
   header.findViewById(R.id.widget_favorites_fallback).setVisibility(clockVisible?GONE:VISIBLE);
   boolean neutralClock=SliverTheme.whiteClock(surface);
   TextView date=header.findViewById(R.id.widget_date);date.setTextColor(neutralClock?0xffffffff:accent);
   DynamicClockDetails.preview(getContext(),header,style,clockVisible,accent,blush,overrideDynamicDetails,overrideDayPhase,overrideSolarDots,overrideSolarDockSize);
   ((ImageView)header.findViewById(R.id.widget_search)).setColorFilter(accent);
   ((TextView)header.findViewById(R.id.widget_favorites_fallback)).setTextColor(accent);
   if(neutralClock||blush||tint){
    ((TextView)header.findViewById(R.id.widget_clock)).setTextColor(SliverTheme.clockAccent(accent,surface,finish,opacity));
    for(int id:CoverClockStyle.tintExtras(style))((TextView)header.findViewById(id)).setTextColor(neutralClock?0xffffffff:accent);
   }
   TextView power=header.findViewById(R.id.widget_battery);
   boolean inline=clockVisible&&(overrideBatteryInline==null?pref.getBoolean("widget_battery_inline",true):overrideBatteryInline);
   boolean details=overrideBatteryDetails==null?WidgetStatus.batteryDetails(getContext()):overrideBatteryDetails;
   power.setTextColor(accent);power.setText(battery==null||inline?null:battery.text(details));power.setVisibility(battery==null||inline?GONE:VISIBLE);
   TextView batteryInline=header.findViewById(R.id.widget_battery_inline);
   if(batteryInline!=null){
    batteryInline.setTextColor(accent);batteryInline.setText(battery==null||!inline?null:battery.inlineText());
    batteryInline.setVisibility(battery!=null&&inline?VISIBLE:GONE);
    View splitGap=header.findViewById(R.id.widget_split_battery_gap);
    if(splitGap!=null)splitGap.setVisibility(batteryInline.getVisibility());
   }
   View event=header.findViewById(R.id.widget_agenda);
   event.setVisibility(!clockOnly&&agenda&&!(fullDirect&&CoverSlotPreview.movesCalendar(pref,grid))?VISIBLE:GONE);
   if(fullDirect||clockOnly)for(int id:new int[]{R.id.widget_search,R.id.widget_list_scrub,R.id.widget_quick_tool,R.id.widget_quick_capture,R.id.widget_favorites_fallback}){
    View control=header.findViewById(id);if(control!=null)control.setVisibility(GONE);
   }
   TextView eventTitle=event.findViewById(R.id.widget_agenda_title),eventTime=event.findViewById(R.id.widget_agenda_time);
   boolean showTitles=overrideAgendaTitles==null?WidgetStatus.agendaTitles(getContext()):overrideAgendaTitles;
   eventTitle.setTextColor(accent);eventTime.setTextColor(accent);
   eventTitle.setText(showTitles?"Sample calendar event":"Next");eventTime.setText("· Sat 9:00");
   int width=getResources().getConfiguration().screenWidthDp;
   if(style==CoverClockStyle.CLASSIC&&width>0&&width<320)((TextClock)header.findViewById(R.id.widget_clock)).setTextSize(42);
  }else if(mode==DRAWER||mode==FAVORITES){
   TextView group=text(mode==DRAWER?"APP LIST SAMPLE":"FAVORITES SAMPLE",10,accent);group.setPadding(dp(7),0,0,0);
   group.setLetterSpacing(.13f);scene.addView(group,new LinearLayout.LayoutParams(-1,dp(21)));
  }else{
   scene.setPadding(dp(13),dp(12),dp(12),dp(4));
   TextClock day=clock("EEE","EEE",41);day.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
   if(tint)day.setTextColor(accent);day.setAllCaps(true);scene.addView(day,new LinearLayout.LayoutParams(-1,dp(48)));
   TextClock date=clock("h:mm   MMM d","HH:mm   MMM d",12);date.setTextColor(accent);date.setAllCaps(true);
   scene.addView(date,new LinearLayout.LayoutParams(-1,dp(17)));
  }
  if(clockOnly)return;
  View slot=fullDirect?CoverSlotPreview.build(getContext(),pref,samplePalette,agenda,grid,false):null;
  if(slot!=null)scene.setPadding(scene.getPaddingLeft(),scene.getPaddingTop(),scene.getPaddingRight(),dp(39));
  if(grid){
   List<Integer> widgets=CoverGridWidgets.ids(getContext());
   if(!widgets.isEmpty()){
    String widget=CoverGridPolicy.nativeId(widgets.get(0))?GridNativeWidget.name(widgets.get(0)):"Android widget";
    TextView tile=text(widget+" · sample",11,foreground);tile.setGravity(Gravity.CENTER);
    GradientDrawable glass=new GradientDrawable();glass.setColor(samplePalette.field);glass.setCornerRadius(dp(10));tile.setBackground(glass);
    LinearLayout.LayoutParams widgetLayout=new LinearLayout.LayoutParams(-1,dp(28));widgetLayout.topMargin=dp(3);
    scene.addView(tile,widgetLayout);
   }
   LinearLayout tiles=new LinearLayout(getContext());tiles.setGravity(Gravity.CENTER_VERTICAL);
   for(int i=0;i<Math.min(4,items.size());i++){
    Item item=items.get(i);
    LinearLayout cell=new LinearLayout(getContext());cell.setOrientation(LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER);
    if(item.icon!=null){
     ImageView icon=new ImageView(getContext());
     Drawable.ConstantState constant=item.icon.getConstantState();
     icon.setImageDrawable(constant==null?item.icon:constant.newDrawable(getResources()).mutate());
     icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
     if(!labels)icon.setContentDescription(item.name);
     cell.addView(icon,new LinearLayout.LayoutParams(dp(23),dp(23)));
    }else{
     TextView icon=text("◇",16,foreground);icon.setGravity(Gravity.CENTER);cell.addView(icon,new LinearLayout.LayoutParams(dp(23),dp(23)));
    }
    if(labels){TextView name=text(item.name,9,foreground);name.setGravity(Gravity.CENTER);cell.addView(name,new LinearLayout.LayoutParams(-1,dp(15)));}
    tiles.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
   }
   tiles.setPadding(dp(3),dp(5),dp(3),dp(3));scene.addView(tiles);
   if(items.isEmpty())scene.addView(text("Grid Home · no sample apps",11,foreground));
   addBottomSlot(slot);
   return;
  }
  int count=Math.min(mode==DRAWER?3:mode==FAVORITES||fullDirect&&slot!=null?2:4,items.size());
  if(count==0){
   TextView hint=text("No favorites selected",11,blush?accent:DIM);hint.setPadding(dp(7),0,0,0);
   scene.addView(hint,new LinearLayout.LayoutParams(-1,dp(26)));
  }
  for(int i=0;i<count;i++){
   Item item=items.get(i);LinearLayout row=new LinearLayout(getContext());row.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
   row.setPadding(dp(7),0,0,0);int rowDp=mode==DRAWER?(dense?27:34):(dense?21:25);
   int iconDp=AppIconSize.active(pref)?Math.round(AppIconSize.view(pref,28)*.68f):mode==DRAWER?19:mode==COVER
    ?Math.round(AppIconSize.favorite(pref)*.68f):17;
   if(mode==COVER)rowDp=Math.max(rowDp,iconDp+4);
   if(item.icon!=null){
    ImageView icon=new ImageView(getContext());icon.setImageDrawable(item.icon);icon.setContentDescription(labels?null:item.name);
    icon.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(icon,new LinearLayout.LayoutParams(dp(iconDp),dp(iconDp)));
   }else{
    TextView placeholder=text("◇",14,blush?accent:DIM);placeholder.setContentDescription(labels?null:item.name);
    row.addView(placeholder,new LinearLayout.LayoutParams(dp(19),dp(19)));
   }
   if(labels){TextView label=text(item.name,12,foreground);SliverFonts.apply(label,400);label.setPadding(dp(9),0,0,0);row.addView(label,new LinearLayout.LayoutParams(0,-1,1));}
   scene.addView(row,new LinearLayout.LayoutParams(-1,dp(rowDp)));
  }
  if(mode==COVER&&items.size()>count&&slot==null){
   TextView more=text("+"+(items.size()-count)+" more",10,blush?accent:DIM);more.setPadding(dp(7),0,0,0);
   scene.addView(more,new LinearLayout.LayoutParams(-1,dp(18)));
  }
  addBottomSlot(slot);
 }
 private void addBottomSlot(View slot){
  if(slot==null)return;
  FrameLayout.LayoutParams overlay=new FrameLayout.LayoutParams(dp(120),dp(33),Gravity.BOTTOM|Gravity.LEFT);
  overlay.leftMargin=dp(8);overlay.bottomMargin=dp(5);addView(slot,overlay);
 }
}
