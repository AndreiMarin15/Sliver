package me.arc.sliver;

import me.arc.sliver.appearance.CoverGlassBlend;
import me.arc.sliver.appearance.CoverGlassContent;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.navigation.CoverDockPolicy;
import me.arc.sliver.nowbar.CoverBottomSlot;
import me.arc.sliver.nowbar.CoverIdleChoice;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.widget.WidgetStatus;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One shared, deterministic sample. Never reads calendar, notes, or media records. */
final class CoverSlotPreview {
 static int mode(SharedPreferences p){
  return CoverBottomSlot.mode(p.getInt(CoverBottomSlot.KEY,-1),p.getBoolean(SliverLab.WIDGET_MEDIA,false),
   p.getBoolean(CoverDockPolicy.KEY,CoverDockPolicy.DEFAULT));
 }
 static boolean movesCalendar(SharedPreferences p,boolean grid){
  return !grid&&mode(p)==CoverBottomSlot.NOW&&IdleStackSupport.active(p)==CoverIdleChoice.EVENT&&GlanceSlot.mode(p)==GlanceSlot.EVENT;
 }
 static String caption(SharedPreferences p){
  int mode=mode(p);
  return mode==CoverBottomSlot.NOW?"Now Bar · "+CoverIdleChoice.LABELS[IdleStackSupport.active(p)]:CoverBottomSlot.LABELS[mode];
 }
 static View build(Context c,SharedPreferences p,ScrubPalette palette,boolean showEvent,boolean grid,boolean indicateEmpty){
  int mode=mode(p),idle=IdleStackSupport.active(p);
  if(grid||mode==CoverBottomSlot.NONE)return indicateEmpty?line(c,"No bottom slot",11,palette.dim):null;
  if(mode==CoverBottomSlot.SHORTCUTS){
   LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);
   for(CoverDockPolicy.Shortcut slot:CoverDockPolicy.read(p.getString(CoverDockPolicy.SLOTS,null))){
    if(slot==CoverDockPolicy.Shortcut.NONE){
     View space=new View(c);row.addView(space,new LinearLayout.LayoutParams(dp(c,24),1));continue;
    }
    SliverGlyph item=new SliverGlyph(c,CoverShortcutsSettings.glyph(slot),palette.ink);
    item.circle(CoverGlassContent.tint(palette.base,palette.ink,CoverGlassContent.Role.CONTROL),0x28ffffff);
    item.setContentDescription(CoverShortcutsSettings.label(slot));
    LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(dp(c,26),dp(c,26));cell.setMarginEnd(dp(c,4));row.addView(item,cell);
   }
   return row;
  }
  if(idle==CoverIdleChoice.BLANK||idle==CoverIdleChoice.EVENT&&!showEvent)
   return indicateEmpty?line(c,idle==CoverIdleChoice.BLANK?"Empty until an activity starts":"No event · empty until an activity starts",11,palette.dim):null;
  LinearLayout pill=new LinearLayout(c);pill.setOrientation(LinearLayout.HORIZONTAL);pill.setGravity(Gravity.CENTER_VERTICAL);
  pill.setPadding(dp(c,7),0,dp(c,7),0);
  GradientDrawable glass=new GradientDrawable();
  glass.setCornerRadius(dp(c,16));glass.setColor(CoverGlassBlend.argb(palette.base,172));glass.setStroke(dp(c,1),CoverGlassBlend.argb(palette.ink,46));pill.setBackground(glass);
  LinearLayout lines=new LinearLayout(c);lines.setOrientation(LinearLayout.VERTICAL);
  String upper,lower;
  switch(idle){
   case CoverIdleChoice.PICK_UP_LATER:upper="Saved for later";lower="Pick Up Later";break;
   case CoverIdleChoice.POCKET:upper="Pick up groceries";lower="1/3 done";break;
   case CoverIdleChoice.BATTERY:upper="68% · Charging";lower="Cover battery";break;
   case CoverIdleChoice.PIXEL:
    pill.addView(new CoverPocketPixel(c,palette.ink,palette.accent),new LinearLayout.LayoutParams(dp(c,23),dp(c,25)));
    upper="Pocket Pixel";lower="Hi there";break;
   default:upper="Today · 10:30 AM";lower=WidgetStatus.agendaTitles(c)?"Sample calendar event":"Next event";
  }
  lines.addView(line(c,upper,10,palette.ink));lines.addView(line(c,lower,9,palette.dim));
  pill.addView(lines,new LinearLayout.LayoutParams(0,-2,1));return pill;
 }
 static void mount(FrameLayout frame,SharedPreferences p,ScrubPalette palette,boolean showEvent,boolean grid,boolean indicateEmpty){
  View sample=build(frame.getContext(),p,palette,showEvent,grid,indicateEmpty);
  if(sample==null)return;
  Context c=frame.getContext();sample.setTag("cover_bottom_sample");
  FrameLayout.LayoutParams size=new FrameLayout.LayoutParams(indicateEmpty?-1:dp(c,120),dp(c,33),Gravity.BOTTOM|Gravity.LEFT);
  size.leftMargin=dp(c,8);size.rightMargin=dp(c,6);size.bottomMargin=dp(c,5);frame.addView(sample,size);
 }
 private static TextView line(Context c,String value,int sp,int ink){
  TextView label=new TextView(c);label.setText(value);label.setTextColor(ink);label.setTextSize(sp);
  label.setSingleLine(true);label.setIncludeFontPadding(false);label.setEllipsize(TextUtils.TruncateAt.END);
  label.setGravity(Gravity.CENTER_VERTICAL);SliverFonts.apply(label,500);return label;
 }
 private static int dp(Context c,int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
 private CoverSlotPreview(){}
}
