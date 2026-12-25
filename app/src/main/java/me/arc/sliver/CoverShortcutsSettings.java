package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.calendar.CoverEventActions;
import me.arc.sliver.navigation.CoverDockPolicy;
import me.arc.sliver.nowbar.CoverBottomSlot;
import me.arc.sliver.nowbar.CoverIdleChoice;
import me.arc.sliver.nowbar.IdleStackPolicy;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import me.arc.sliver.navigation.CoverDockPolicy.Shortcut;

/** Three individually assigned slots without adding another toolbar to the cover. */
public final class CoverShortcutsSettings extends Activity {
 private InnerSurface.Profile innerProfile;
 @Override public android.content.SharedPreferences getSharedPreferences(String name,int mode){
  if(!"sliver".equals(name)||!InnerSurface.requested(this))return super.getSharedPreferences(name,mode);
  if(innerProfile==null)innerProfile=new InnerSurface.Profile(super.getSharedPreferences(name,mode));
  return innerProfile;
 }

 private int slot;
 private PopupStyle ui;
 private SharedPreferences prefs;
 private LinearLayout tabs,choices;
 private android.widget.RadioGroup modeButtons;
 private SettingsSurface screen;
 private View hint,resetView;
 private android.widget.FrameLayout preview;
 private LinearLayout nowOptions,idleList;
 private TextView modeSummary;
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  slot=state==null?0:Math.max(0,Math.min(2,state.getInt("slot")));
  prefs=getSharedPreferences("sliver",MODE_PRIVATE);ui=new PopupStyle(this);
  screen=new SettingsSurface(this,ui,"Now Bar & bottom slot","Choose one use for the camera-safe area at the bottom of Cover Home.");
  LinearLayout content=screen.content;
  modeButtons=new android.widget.RadioGroup(this);modeButtons.setOrientation(LinearLayout.VERTICAL);
  content.addView(modeButtons);
  modeSummary=ui.text("",13,ui.ink);
  modeSummary.setPadding(0,ui.dp(9),0,ui.dp(2));
  modeSummary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  content.addView(modeSummary);
  preview=new android.widget.FrameLayout(this);preview.setClipToOutline(true);
  preview.setOutlineProvider(new android.view.ViewOutlineProvider(){
   @Override public void getOutline(View view,android.graphics.Outline outline){outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),ui.dp(16));}
  });
  LinearLayout.LayoutParams previewSize=new LinearLayout.LayoutParams(-1,ui.dp(70));previewSize.topMargin=ui.dp(11);previewSize.bottomMargin=ui.dp(8);
  content.addView(preview,previewSize);
  nowOptions=column();content.addView(nowOptions);
  tabs=new LinearLayout(this);tabs.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);content.addView(tabs);
  TextView hint=ui.text("Tap a slot, then choose its action. Choosing an action already in use swaps the two slots.",12,ui.muted);
  hint.setPadding(0,ui.dp(8),0,ui.dp(8));content.addView(hint);this.hint=hint;
  choices=column();choices.setBackground(ui.fill(ui.raised,14));content.addView(choices);
  TextView reset=ui.button("Restore default buttons",false,()->{prefs.edit().remove(CoverDockPolicy.SLOTS).apply();refresh();});
  LinearLayout.LayoutParams resetSize=new LinearLayout.LayoutParams(-1,-2);resetSize.topMargin=ui.dp(12);
  content.addView(reset,resetSize);resetView=reset;refresh();
 }
 @Override protected void onSaveInstanceState(Bundle out){out.putInt("slot",slot);super.onSaveInstanceState(out);}
 private void refresh(){
  int mode=CoverBottomSlot.mode(prefs.getInt(CoverBottomSlot.KEY,-1),
    prefs.getBoolean(SliverLab.WIDGET_MEDIA,false),prefs.getBoolean(CoverDockPolicy.KEY,CoverDockPolicy.DEFAULT));
  modeButtons.setOnCheckedChangeListener(null);modeButtons.removeAllViews();preview.removeAllViews();
  modeSummary.setText(mode==CoverBottomSlot.NOW?"Shows activities in Grid and A–Z Home. Stays hidden in the app list and while scrubbing.":
   mode==CoverBottomSlot.SHORTCUTS?"Three quick actions on A–Z Home. Grid Home leaves this slot empty.":"Leaves the bottom of your cover Home clear.");
  preview.setVisibility(mode==CoverBottomSlot.NONE?View.GONE:View.VISIBLE);
  preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  ScrubPalette palette=DirectCoverWallpaper.palette(this);
  if(mode!=CoverBottomSlot.NONE)DirectCoverWallpaper.apply(this,preview,palette);
  TextView sampleTag=ui.text("Preview",10,palette.dim);
  android.widget.FrameLayout.LayoutParams tag=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);
  tag.setMargins(ui.dp(8),ui.dp(7),ui.dp(10),0);preview.addView(sampleTag,tag);
  if(mode!=CoverBottomSlot.NONE){
   CoverSlotPreview.mount(preview,prefs,palette,true,false,true);
   SliverMotion.content(preview);
  }
  for(int i=0;i<CoverBottomSlot.LABELS.length;i++){
   android.widget.RadioButton row=screen.choice(IdleStackSupport.modeLabel(CoverBottomSlot.LABELS[i],i,mode));row.setId(i+1);
   modeButtons.addView(row,new android.widget.RadioGroup.LayoutParams(-1,-2));
  }
  modeButtons.check(mode+1);
  modeButtons.setOnCheckedChangeListener((group,id)->{
   if(id<1||id>CoverBottomSlot.LABELS.length)return;
   int setting=id-1;
   SharedPreferences.Editor edit=prefs.edit().putInt(CoverBottomSlot.KEY,setting);
   edit.putBoolean(CoverDockPolicy.KEY,setting==CoverBottomSlot.SHORTCUTS);
   if(setting==CoverBottomSlot.NOW)edit.putBoolean(SmartGlance.LIVE,true);
   edit.apply();refresh();modeButtons.getChildAt(setting).requestFocus();
  });
  nowOptions.removeAllViews();nowOptions.setVisibility(mode==CoverBottomSlot.NOW?View.VISIBLE:View.GONE);
  if(mode==CoverBottomSlot.NOW){
   android.widget.Switch playback=new android.widget.Switch(this);
   playback.setText("Show music and video");playback.setTextColor(ui.ink);playback.setMinHeight(ui.dp(48));
   playback.setChecked(prefs.getBoolean(CoverBottomSlot.PLAYBACK,true));
   playback.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(CoverBottomSlot.PLAYBACK,on).apply());
   if(mode==CoverBottomSlot.NOW)nowOptions.addView(playback);
   if(mode==CoverBottomSlot.NOW&&!LabNotifications.granted(this))nowOptions.addView(ui.button("Allow Notification Access",false,()->{
    try{startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(RuntimeException unavailable){SliverPanel.banner(this,"Open Android Settings and look for Notification Access.");}
   }));
   screen.section(nowOptions,"IDLE CARDS · SWIPE UP / DOWN");
   int selected=CoverIdleChoice.current(prefs);
   String[] summaries=PickUpLaterBridge.idleSummaries();
   int[] icons=PickUpLaterBridge.idleIcons();
   LinearLayout idleRows=column();
   nowOptions.addView(idleRows);idleList=idleRows;
   for(int i=0;i<CoverIdleChoice.LABELS.length;i++){
    if(i==IdleStackPolicy.BLANK)continue;
    final int choice=i;boolean active=IdleStackSupport.selected(prefs,choice);
    LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(ui.dp(6),ui.dp(4),ui.dp(7),ui.dp(4));row.setMinimumHeight(ui.dp(48));
    row.setBackground(ui.ripple(active?SliverTheme.mix(ui.base,ui.accent,12):ui.base,12));
    SliverGlyph icon=new SliverGlyph(this,icons[i],active?ui.accent:ui.muted);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(icon,new LinearLayout.LayoutParams(ui.dp(29),ui.dp(33)));
    LinearLayout copy=column();copy.setPadding(ui.dp(4),0,ui.dp(3),0);
    copy.addView(ui.text(IdleStackSupport.checkedLabel(CoverIdleChoice.LABELS[i],active),14,ui.ink));copy.addView(ui.text(summaries[i],12,ui.muted));
    row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
    if(active){SliverGlyph check=new SliverGlyph(this,SliverGlyph.DONE,ui.accent);row.addView(check,new LinearLayout.LayoutParams(ui.dp(23),ui.dp(30)));}
    row.setFocusable(true);row.setSelected(active);row.setContentDescription(CoverIdleChoice.LABELS[i]+". "+summaries[i]);
    SliverPress.control(row,true,v->{
     IdleStackSupport.toggle(prefs,choice);refresh();
     if(idleList!=null){View focused=idleList.getChildAt(IdleStackPolicy.visibleIndex(choice));if(focused!=null)focused.requestFocus();}
    });
    idleRows.addView(row,new LinearLayout.LayoutParams(-1,-2));
   }
   if(selected==CoverIdleChoice.POCKET)nowOptions.addView(ui.text(
    "Tap Pocket List to expand actions, even with no pinned note. Choose or edit a note, or finish the next checklist item.",12,ui.muted));
   android.widget.Switch actions=new android.widget.Switch(this);
   actions.setText("Meeting and directions buttons");actions.setTextColor(ui.ink);actions.setMinHeight(ui.dp(48));
   actions.setChecked(prefs.getBoolean(CoverEventActions.PREF,true));
   actions.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(CoverEventActions.PREF,on).apply());
   if(mode==CoverBottomSlot.NOW&&selected==CoverIdleChoice.EVENT)nowOptions.addView(actions,new LinearLayout.LayoutParams(-1,-2));
   if(selected==CoverIdleChoice.EVENT)nowOptions.addView(ui.text("Uses your existing Next event and Calendar settings.",12,ui.muted));
  }
  int visible=mode==CoverBottomSlot.SHORTCUTS?View.VISIBLE:View.GONE;
  tabs.setVisibility(visible);choices.setVisibility(visible);hint.setVisibility(visible);resetView.setVisibility(visible);
  if(visible!=View.VISIBLE)return;
  Shortcut[] values=CoverDockPolicy.read(prefs.getString(CoverDockPolicy.SLOTS,null));
  tabs.removeAllViews();
  for(int i=0;i<values.length;i++){
   final int position=i;boolean active=slot==i;
   String side=i==0?"Left":i==1?"Middle":"Right";
   TextView tab=ui.text(side+"\n"+label(values[i]),12,active?ui.onAccent:ui.ink);
   tab.setGravity(Gravity.CENTER);tab.setMaxLines(3);tab.setPadding(ui.dp(4),0,ui.dp(4),0);
   tab.setBackground(ui.ripple(active?ui.accent:ui.raised,12));tab.setSelected(active);
   tab.setContentDescription(side+" slot: "+label(values[i]));tab.setFocusable(true);
   tab.setOnClickListener(v->{slot=position;refresh();tabs.getChildAt(position).requestFocus();});
   LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,ui.dp(56),1);if(i>0)size.leftMargin=ui.dp(5);
   tabs.addView(tab,size);
  }
  choices.removeAllViews();
  for(Shortcut candidate:Shortcut.values()){
   boolean selected=values[slot]==candidate;
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
   row.setMinimumHeight(ui.dp(48));row.setPadding(ui.dp(8),0,ui.dp(8),0);
   row.setBackground(ui.ripple(ui.raised,12));row.setFocusable(true);row.setSelected(selected);
   row.setContentDescription(label(candidate)+(selected?", selected":""));
   SliverGlyph icon=new SliverGlyph(this,glyph(candidate),selected?ui.accent:ui.muted);
   icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   row.addView(icon,new LinearLayout.LayoutParams(ui.dp(32),ui.dp(40)));
   TextView name=ui.text(label(candidate),14,selected?ui.accent:ui.ink);
   name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   if(selected){
    SliverGlyph check=new SliverGlyph(this,SliverGlyph.DONE,ui.accent);
    check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.addView(check,new LinearLayout.LayoutParams(ui.dp(38),ui.dp(41)));
   }
   row.setOnClickListener(v->{
    CoverDockPolicy.assign(values,slot,candidate);
    prefs.edit().putString(CoverDockPolicy.SLOTS,CoverDockPolicy.encode(values)).apply();
    refresh();choices.getChildAt(candidate.ordinal()).requestFocus();
   });
   choices.addView(row,new LinearLayout.LayoutParams(-1,-2));
  }
 }
 private LinearLayout column(){LinearLayout view=new LinearLayout(this);view.setOrientation(1);return view;}
 static String label(Shortcut item){
  switch(item){
   case SEARCH:return "Search apps";case NOTIFICATIONS:return "Notifications";
   case APPS:return "All apps";case FAVORITES:return "Favorites";case AGENDA:return "Agenda";case NOTE:return "Quick Capture";
   case WALLPAPER:return "Wallpaper";case SETTINGS:return "Sliver Settings";default:return "Empty";
  }
 }
 static int glyph(Shortcut item){
  switch(item){
   case SEARCH:return SliverGlyph.SEARCH;case NOTIFICATIONS:return SliverGlyph.BELL;
   case APPS:return SliverGlyph.APPS;case FAVORITES:return SliverGlyph.STAR;case AGENDA:return SliverGlyph.CALENDAR;
   case NOTE:return SliverGlyph.WRITE;case WALLPAPER:return SliverGlyph.WALLPAPER;case SETTINGS:return SliverGlyph.SETTINGS;
   default:return SliverGlyph.CLOSE;
  }
 }
}
