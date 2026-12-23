package me.arc.sliver;

import me.arc.sliver.appearance.CoverFrost;
import me.arc.sliver.appearance.CoverPanelOpacity;
import me.arc.sliver.appearance.CoverPopupEdge;
import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.cover.DirectCoverReturn;
import me.arc.sliver.navigation.GridHomeGesture;
import me.arc.sliver.settings.SettingsRhythm;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPanel;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class DirectCoverSetup extends Activity {
 static final String EXTRA_SECTION="me.arc.sliver.COVER_SETUP_SECTION";
 static final String FROST="frost",GESTURES="gestures";
 private final Handler main=new Handler();
 private ScrollView current;
 @Override protected void onResume(){super.onResume();DirectCoverStartup.resumeUpgrade(this);render();}
 private void render(){
  if(isFinishing()||isDestroyed())return;
  PopupStyle ui=new PopupStyle(this);
  final boolean entering=current==null;
  final int y=entering?0:current.getScrollY();
  String section=getIntent().getStringExtra(EXTRA_SECTION);
  boolean frost=FROST.equals(section),gestures=GESTURES.equals(section);
  SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  SettingsSurface screen=new SettingsSurface(this,ui,
   frost?"Panel frost":gestures?"Grid Home gestures":"Direct Cover setup",
   frost?"Choose how much wallpaper shows through cover panels and popups.":
   gestures?"Choose what swipes do on Grid Home. This doesn’t change A–Z Scrub.":
   "Run Sliver on the closed cover, independently of your inner launcher.");
  ScrollView scroll=screen.scroll;LinearLayout col=screen.content;current=scroll;
  if(frost){addPanelOpacity(col,ui,prefs);finishLayout(col,scroll,entering,y);return;}
  if(gestures){gridGestures(screen,ui,prefs);finishLayout(col,scroll,entering,y);return;}

  LinearLayout launch=card(col,ui);
  boolean supported=DirectCoverDisplay.supported();
  boolean permitted=supported&&Settings.canDrawOverlays(this);
  boolean active=permitted&&DirectCoverService.active(),enabled=DirectCoverStartup.enabled(this);
  launch.addView(ui.eyebrow(!supported?"UNAVAILABLE":!permitted?"PERMISSION NEEDED":active?"ON":enabled?"PAUSED":"OFF"));
  if(!supported){
   add(launch,ui,"Direct Cover requires a compatible Galaxy Z Flip cover display.");
  }else if(!permitted){
   launch.addView(ui.title("Allow Appear on top",18));
   add(launch,ui,"Choose Sliver in Android settings, then return here to start Direct Cover.");
   launch.addView(ui.button("Open Android settings",true,()->{
    try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
    catch(RuntimeException e){SliverPanel.banner(this,"Open Settings → Apps → Special access → Appear on top.");}
   }));
  }else{
   launch.addView(ui.title(active?"Cover launcher is running":enabled?"Ready to restart":"Start your cover launcher",18));
   String summary=DirectCoverService.summary();
   if(summary.startsWith("Couldn’t"))add(launch,ui,"Sliver couldn’t start or attach the cover launcher. Try restarting.");
   launch.addView(ui.button(enabled?"Restart launcher":"Start Direct Cover",true,()->{
    boolean requested=enabled?DirectCoverStartup.restart(this):DirectCoverStartup.enable(this);
    if(requested&&enabled)SliverPanel.banner(this,"Restart requested. Return to the cover to use Sliver.");
    main.postDelayed(this::render,300);
   }));
   if(enabled){
    gap(launch,ui);
    launch.addView(ui.button("Stop Direct Cover",false,()->{
     DirectCoverStartup.disable(this);main.postDelayed(this::render,300);
    }));
   }
   add(launch,ui,enabled?"While enabled, Direct Cover appears under Active apps so it can show up when you unlock the cover. Stop returns to Samsung’s cover home without changing your settings.":
    "Start while unfolded, then fold and unlock the cover. Only Direct Cover needs to stay active; the widget and inner launcher don’t need this service.");
   launch.addView(ui.button("Connection details",false,()->SliverPanel.show(this,"Connection details",
    DirectCoverDiagnostics.details(this),false,new SliverPanel.Action("Done",true,null))));
  }

  if(permitted){
   LinearLayout extras=card(col,ui);
   extras.addView(ui.eyebrow("OPTIONAL PERMISSION"));
   extras.addView(ui.title("Samsung app handoff",18));
   boolean usage=DirectCoverReturn.granted(this);
   add(extras,ui,usage?"Usage Access is on. Sliver can get out of the way of Samsung-launched apps and return on cover Home.": "Allow Usage Access so Sliver can yield to the camera and apps opened by Samsung, and return on cover Home. Sliver doesn’t save or send app usage.");
   if(!usage)extras.addView(ui.button("Set up return from apps",false,()->{
    try{startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}
    catch(RuntimeException e){SliverPanel.banner(this,"Find Usage access in Android Settings → Special access.");}
   }));
  }
  finishLayout(col,scroll,entering,y);
 }
 private void finishLayout(LinearLayout col,ScrollView scroll,boolean entering,int y){
  if(entering)SliverMotion.page(col,true);
  else if(y>0)scroll.post(()->scroll.scrollTo(0,y));
 }
 @Override protected void onDestroy(){main.removeCallbacksAndMessages(null);super.onDestroy();}
 private void gridGestures(SettingsSurface screen,PopupStyle ui,SharedPreferences prefs){
  gestureChoices(screen,ui,prefs,"SWIPE UP",GridHomeGesture.UP,new String[]{"All apps","Search"},
    new int[]{GridHomeGesture.APPS,GridHomeGesture.SEARCH});
  gestureChoices(screen,ui,prefs,"SWIPE DOWN",GridHomeGesture.DOWN,new String[]{"Notifications","Search","Off"},
    new int[]{GridHomeGesture.ALERTS,GridHomeGesture.SEARCH,GridHomeGesture.NONE});
  add(screen.content,ui,"Hold an empty area to edit Home or add widgets. In All Apps, swipe down at the top or up at the bottom, or tap the heading.");
 }
 private void gestureChoices(SettingsSurface screen,PopupStyle ui,SharedPreferences prefs,String heading,String key,String[] options,int[] values){
  screen.section(screen.content,heading);
  android.widget.RadioGroup group=new android.widget.RadioGroup(this);
  group.setOrientation(LinearLayout.VERTICAL);group.setPaddingRelative(0,0,0,ui.dp(4));
  int selected=prefs.getInt(key,values[0]),selection=0;
  int[] ids=new int[options.length];
  for(int i=0;i<options.length;i++){
   android.widget.RadioButton row=screen.choice(options[i]);ids[i]=android.view.View.generateViewId();row.setId(ids[i]);
   group.addView(row,new android.widget.RadioGroup.LayoutParams(-1,-2));
   if(selected==values[i])selection=i;
  }
  group.check(ids[selection]);group.setOnCheckedChangeListener((view,id)->{
   for(int i=0;i<ids.length;i++)if(ids[i]==id){prefs.edit().putInt(key,values[i]).apply();break;}
  });
  screen.content.addView(group);
 }
 private LinearLayout addPanelOpacity(LinearLayout parent,PopupStyle ui,android.content.SharedPreferences prefs){
  LinearLayout area=new LinearLayout(this);area.setOrientation(LinearLayout.VERTICAL);
  area.setPadding(ui.dp(4),ui.dp(12),ui.dp(4),0);
  add(area,ui,"Changes apply as you slide. Move left for a more solid panel.");
  android.widget.FrameLayout preview=new android.widget.FrameLayout(this);
  preview.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
   new int[]{SliverTheme.mix(ui.accent,ui.base,18),ui.base,SliverTheme.mix(ui.accent,ui.base,43)}));
  ScrubPalette previewColors=DirectCoverWallpaper.palette(this);
  CoverFrost frost=new CoverFrost(preview);
  preview.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  TextView sample=ui.text("Cover controls",14,previewColors.ink);
  sample.setGravity(Gravity.CENTER);android.widget.FrameLayout.LayoutParams card=new android.widget.FrameLayout.LayoutParams(-1,ui.dp(46),Gravity.CENTER);
  card.leftMargin=card.rightMargin=ui.dp(16);preview.addView(sample,card);
  area.addView(preview,new LinearLayout.LayoutParams(-1,ui.dp(64)));
  TextView value=ui.text("",13,ui.muted);value.setGravity(Gravity.CENTER_VERTICAL);area.addView(value,new LinearLayout.LayoutParams(-1,ui.dp(27)));
  android.widget.SeekBar range=new android.widget.SeekBar(this);
  range.setMax(CoverPanelOpacity.MAX);range.setContentDescription("Panel frost transparency. Slide right for more wallpaper.");area.addView(range,new LinearLayout.LayoutParams(-1,ui.dp(SettingsRhythm.TARGET)));
  java.util.function.IntConsumer draw=n->{
   value.setText(n==0?"Solid":"Transparency · "+n+" of "+CoverPanelOpacity.MAX);
   sample.setBackground(CoverFrost.surface(sample,frost,previewColors.base,previewColors.ink,ui.dp(14),ui.dp(1),n));
  };
  int initial=CoverPopupEdge.transparency(this);range.setProgress(initial);draw.accept(initial);
  range.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(android.widget.SeekBar bar){}
   public void onStopTrackingTouch(android.widget.SeekBar bar){}
   public void onProgressChanged(android.widget.SeekBar bar,int n,boolean fromUser){
    draw.accept(n);if(fromUser)prefs.edit().putInt(CoverPanelOpacity.KEY,n).apply();
   }
  });
  parent.addView(area,new LinearLayout.LayoutParams(-1,-2));
  try{DirectCoverWallpaper.apply(this,preview,previewColors);}catch(RuntimeException unavailable){}
  return area;
 }
 private LinearLayout card(LinearLayout col,PopupStyle ui){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  box.setBackground(ui.fill(ui.raised,16));int p=ui.dp(13);box.setPadding(p,p,p,p);
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=ui.dp(11);
  col.addView(box,params);return box;
 }
 private void gap(LinearLayout col,PopupStyle ui){
  android.view.View space=new android.view.View(this);
  col.addView(space,new LinearLayout.LayoutParams(-1,ui.dp(6)));
 }
 private void add(LinearLayout col,PopupStyle ui,String s){
  TextView t=ui.text(s,13,ui.muted);t.setPadding(0,ui.dp(6),0,ui.dp(9));col.addView(t);
 }
}
