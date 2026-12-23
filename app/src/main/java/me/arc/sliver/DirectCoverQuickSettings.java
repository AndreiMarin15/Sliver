package me.arc.sliver;

import me.arc.sliver.appearance.CoverFrost;
import me.arc.sliver.appearance.CoverGlassBlend;
import me.arc.sliver.appearance.CoverGlassContent;
import me.arc.sliver.appearance.CoverPopupEdge;
import me.arc.sliver.appearance.PhoneEditions;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.ui.SheetExitMotion;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPress;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.function.Consumer;

/** Focused cover controls. Does not navigate the phone away until a row is chosen. */
final class DirectCoverQuickSettings extends FrameLayout {
 private final ScrubPalette palette;
 private final LinearLayout surface,sections;
 private final boolean appSheet;
 private int appSheetLimit;
 private final int transparency,corner;
 private android.widget.EditText editor;
 private boolean leaving;
 DirectCoverQuickSettings(Context context,ScrubPalette palette,Runnable close){
  this(context,palette,"Cover controls",null,null,null,close);
 }
 DirectCoverQuickSettings(Context context,ScrubPalette palette,String name,android.graphics.drawable.Drawable icon,
                          Runnable edit,Runnable info,Runnable close){
  super(context);this.palette=palette;appSheet=info!=null&&(edit!=null||icon!=null);transparency=CoverPopupEdge.transparency(context);corner=dp(PhoneEditions.sheetRadius(context,23));
  setAccessibilityPaneTitle(name);setFocusableInTouchMode(true);
  // The root catches outside taps without drawing or animating a tint.
  setOnClickListener(v->close.run());
  surface=new LinearLayout(context){
   @Override protected void onMeasure(int w,int h){
    if(appSheet&&appSheetLimit>0)h=MeasureSpec.makeMeasureSpec(Math.min(MeasureSpec.getSize(h),appSheetLimit),MeasureSpec.AT_MOST);
    super.onMeasure(w,h);
   }
  };surface.setOrientation(LinearLayout.VERTICAL);
  surface.setPadding(dp(appSheet?12:9),dp(appSheet?12:6),dp(appSheet?12:9),dp(appSheet?12:7));surface.setBackground(CoverPopupEdge.panel(palette.base,palette.ink,corner,dp(1),transparency));
  surface.setElevation(dp(6));surface.setClickable(true);
  LayoutParams size=new LayoutParams(-1,-2,Gravity.BOTTOM);
  size.setMargins(0,0,0,dp(3));addView(surface,size);
  LinearLayout header=new LinearLayout(context);header.setGravity(Gravity.CENTER_VERTICAL);
  // Let the header float on the single sheet rather than boxing its contents.
  LinearLayout identityBar=header;
  if(icon!=null){
   android.widget.ImageView identity=new android.widget.ImageView(context);
   identity.setImageDrawable(icon);identity.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
   identity.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
   LinearLayout.LayoutParams iconSize=new LinearLayout.LayoutParams(dp(26),dp(26));iconSize.leftMargin=dp(9);
   identityBar.addView(identity,iconSize);
  }
  TextView title=text(name,18,palette.ink,620);title.setAccessibilityHeading(true);
  title.setPadding(dp(9),0,0,0);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  identityBar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  if(edit!=null){
   SliverGlyph pencil=new SliverGlyph(context,SliverGlyph.WRITE,palette.accent);pencil.action("Edit app name and icon",edit);
   identityBar.addView(pencil,new LinearLayout.LayoutParams(dp(48),dp(48)));
  }
  if(info!=null){
   SliverGlyph details=new SliverGlyph(context,SliverGlyph.INFO,palette.ink);
   details.circle(glass(CoverGlassContent.Role.CONTROL),CoverGlassBlend.argb(palette.ink,32));details.action("App info",info);
   header.addView(details,new LinearLayout.LayoutParams(dp(48),dp(48)));
  }else{
   TextView done=text("Done",13,palette.accent,600);done.setGravity(Gravity.CENTER);done.setContentDescription("Close controls");
   SliverPress.control(done,true,v->close.run());header.addView(done,new LinearLayout.LayoutParams(dp(58),dp(48)));
  }
  LinearLayout.LayoutParams headerSize=new LinearLayout.LayoutParams(-1,-2);
  headerSize.bottomMargin=dp(12);header.setMinimumHeight(dp(48));surface.addView(header,headerSize);
  ScrollView scroll=new ScrollView(context);scroll.setVerticalScrollBarEnabled(false);
  scroll.setFillViewport(false);sections=new LinearLayout(context);sections.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(sections,new ScrollView.LayoutParams(-1,-2));surface.addView(scroll,appSheet?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(-1,0,1));
 }
 LinearLayout group(String title){
  TextView caption=text(title,11,palette.dim,600);caption.setLetterSpacing(.10f);
  caption.setPaddingRelative(dp(7),dp(7),dp(7),dp(5));caption.setAccessibilityHeading(true);
  sections.addView(caption,new LinearLayout.LayoutParams(-1,-2));return group();
 }
 LinearLayout group(){
  LinearLayout group=new LinearLayout(getContext());group.setOrientation(LinearLayout.VERTICAL);
  group.setBackground(shape(glass(CoverGlassContent.Role.CARD),14));
  if(appSheet){if(sections.getChildCount()>0){
   View earlier=sections.getChildAt(sections.getChildCount()-1);
   ((LinearLayout.LayoutParams)earlier.getLayoutParams()).bottomMargin=dp(10);
  }group.setPaddingRelative(dp(4),dp(4),dp(4),dp(4));}
  LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);size.bottomMargin=appSheet?0:dp(8);
  sections.addView(group,size);return group;
 }
 void item(LinearLayout group,int glyph,String label,Runnable tap){
  LinearLayout row=baseRow(glyph);addLabel(row,label);
  SliverGlyph arrow=new SliverGlyph(getContext(),SliverGlyph.FORWARD,palette.dim);
  row.addView(arrow,new LinearLayout.LayoutParams(dp(29),dp(39)));
  row.setContentDescription(label);row.setFocusable(true);
  row.setForeground(new RippleDrawable(ColorStateList.valueOf((palette.ink&0xffffff)|0x18000000),null,shape(-1,12)));
  SliverPress.control(row,true,v->tap.run());group.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
 void disclosure(LinearLayout group,String label,View details){
  LinearLayout row=baseRow(SliverGlyph.MORE);addLabel(row,label);
  SliverGlyph chevron=new SliverGlyph(getContext(),SliverGlyph.FORWARD,palette.dim);chevron.setRotation(90f);
  row.addView(chevron,new LinearLayout.LayoutParams(dp(29),dp(39)));
  row.setFocusable(true);final boolean[] expanded={details.getVisibility()==VISIBLE};
  row.setContentDescription(label+(expanded[0]?", expanded":", collapsed"));
  chevron.setRotation(expanded[0]?-90f:90f);
  SliverPress.control(row,true,v->{
   boolean on=expanded[0]=!expanded[0];SliverMotion.disclosure(details,on);
   row.setContentDescription(label+(on?", expanded":", collapsed"));
   if(ValueAnimator.areAnimatorsEnabled())chevron.animate().rotation(on?-90f:90f).setDuration(140).start();
   else chevron.setRotation(on?-90f:90f);
  });
  group.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
 void editor(LinearLayout group,String hint,String value,int length,java.util.function.Function<String,Boolean> save){
  android.widget.EditText input=new android.widget.EditText(getContext());editor=input;
  input.setHint(hint);input.setText(value);input.setTextColor(palette.ink);input.setHintTextColor(palette.dim);
  input.setSingleLine(true);input.setTextSize(16);SliverFonts.apply(input,400);
  input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(length)});
  input.setBackground(shape(glass(CoverGlassContent.Role.FIELD),12));input.setPadding(dp(10),0,dp(10),0);
  LinearLayout.LayoutParams field=new LinearLayout.LayoutParams(-1,dp(47));field.setMargins(dp(8),dp(6),dp(8),dp(4));
  group.addView(input,field);input.setSelection(input.length());
  Runnable attempt=()->{if(!save.apply(input.getText().toString()))input.setError("Couldn’t save");};
  item(group,SliverGlyph.DONE,"Save",attempt);
  input.setOnEditorActionListener((v,id,event)->{if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE)return false;attempt.run();return true;});
  post(()->{
   if(editor!=input||!isAttachedToWindow()||leaving)return;
   input.requestFocus();
   android.view.inputmethod.InputMethodManager ime=getContext().getSystemService(android.view.inputmethod.InputMethodManager.class);
   if(ime!=null)ime.showSoftInput(input,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
  });
 }
 void toggle(LinearLayout group,int glyph,String label,boolean checked,Consumer<Boolean> change){
  LinearLayout row=baseRow(glyph);addLabel(row,label);
  Switch control=new Switch(getContext());control.setChecked(checked);control.setContentDescription(label);
  control.setThumbTintList(ColorStateList.valueOf(palette.ink));
  control.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},new int[]{}},
   new int[]{palette.accent,palette.dim}));
  control.setOnCheckedChangeListener((b,on)->change.accept(on));row.addView(control);
  row.setOnClickListener(v->control.toggle());group.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
 private LinearLayout baseRow(int glyph){
  LinearLayout row=new LinearLayout(getContext());row.setGravity(Gravity.CENTER_VERTICAL);
  row.setMinimumHeight(dp(48));row.setPaddingRelative(dp(5),dp(3),dp(appSheet?10:8),dp(3));
  SliverGlyph icon=new SliverGlyph(getContext(),glyph,palette.dim);icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  row.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(39)));return row;
 }
 private void addLabel(LinearLayout row,String label){
  TextView line=text(label,14,palette.ink,500);line.setPadding(dp(5),dp(3),dp(5),dp(3));line.setMaxLines(2);
  row.addView(line,new LinearLayout.LayoutParams(0,-2,1));
 }
 @Override protected void onMeasure(int width,int height){
  int available=MeasureSpec.getSize(height);
  LayoutParams lp=(LayoutParams)surface.getLayoutParams();
  int limit=Math.min(dp(365),Math.max(1,Math.round(available*(appSheet?.82f:.79f))));
  appSheetLimit=appSheet?limit:0;
  lp.height=appSheet?-2:limit;
  super.onMeasure(width,height);
 }
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  if(!ValueAnimator.areAnimatorsEnabled())return;
  surface.setTranslationY(dp(44));surface.setAlpha(.84f);
  surface.animate().translationY(0).alpha(1).setDuration(228)
   .setInterpolator(new PathInterpolator(.17f,.78f,.26f,1f)).start();
 }
 @Override protected void onDetachedFromWindow(){surface.animate().cancel();super.onDetachedFromWindow();}
 @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){return leaving||super.dispatchTouchEvent(e);}
 void dismiss(Runnable finished){
  if(leaving)return;
  leaving=true;
  if(editor!=null){
   android.view.inputmethod.InputMethodManager ime=getContext().getSystemService(android.view.inputmethod.InputMethodManager.class);
   if(ime!=null)ime.hideSoftInputFromWindow(editor.getWindowToken(),0);
  }
  SheetExitMotion.finish(surface,1,64,false,finished);
 }
 private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void useFrost(CoverFrost source){
  CoverFrost.bind(surface,source,palette.base,palette.ink,corner,dp(1));
 }
 private int glass(CoverGlassContent.Role role){return CoverGlassContent.tint(palette.base,palette.ink,role);}
 private GradientDrawable shape(int color,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
 }
 private TextView text(String value,int sp,int color,int weight){
  TextView t=new TextView(getContext());t.setText(value);t.setTextColor(color);t.setTextSize(sp);t.setGravity(Gravity.CENTER_VERTICAL);SliverFonts.apply(t,weight);return t;
 }
}
