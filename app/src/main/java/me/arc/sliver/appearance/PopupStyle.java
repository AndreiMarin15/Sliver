package me.arc.sliver.appearance;

import me.arc.sliver.R;
import me.arc.sliver.notifications.PopupSizing;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverPress;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shared skin and positioning for every Sliver-owned dialog, including cover sheets. */
public final class PopupStyle {
 final Activity host;
 public final int accent,ink,muted,base,raised,onAccent;
 final int phoneEdition;
 public final boolean compact,pastel,coverDisplay;
 public PopupStyle(Activity host){
  this.host=host;
  android.content.SharedPreferences p=host.getSharedPreferences("sliver",Activity.MODE_PRIVATE);
  int surface=SliverTheme.surface(p.getInt(SliverTheme.SURFACE_KEY,0));phoneEdition=PhoneEditions.surface(surface);
  int color=SliverTheme.readable(p.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER));
  android.view.Display display=Build.VERSION.SDK_INT>=30?host.getDisplay():host.getWindowManager().getDefaultDisplay();
  coverDisplay=display!=null&&display.getDisplayId()==1;
  compact=(display!=null&&display.getDisplayId()!=android.view.Display.DEFAULT_DISPLAY)||height()<=540;
  pastel=SliverTheme.pastelSurface(surface);
  if(pastel){
   ink=SliverTheme.coverInk(surface);
   accent=DesignEditions.paper(surface)?SliverTheme.coverAccent(color,surface,2,100):surface==SliverTheme.CREAM_SURFACE?SliverTheme.CREAM_BERRY:surface==SliverTheme.MAUVE_SURFACE?SliverTheme.MAUVE_BERRY:
    surface==SliverTheme.PIXEL_SURFACE?SliverTheme.BERRY_CLOCK:SliverTheme.ROSE_LINK;
   int wash=DesignEditions.paper(surface)?DesignEditions.paperColor(surface):surface==SliverTheme.CREAM_SURFACE?0xffffeee7:surface==SliverTheme.MAUVE_SURFACE?0xfff3e4ee:
    surface==SliverTheme.PIXEL_SURFACE?0xfff2eeff:0xffffedf5;
   base=wash;raised=SliverTheme.mix(base,accent,8);muted=SliverTheme.mix(ink,base,32);onAccent=0xffffffff;
  }else{
   ink=0xfff5f6fa;accent=color;
   base=SliverTheme.mix(SliverTheme.background(surface),SliverTheme.card(surface),52);
   raised=SliverTheme.mix(base,ink,9);muted=SliverTheme.mix(ink,base,29);onAccent=0xff141821;
  }
 }
 public int dp(float n){return Math.round(host.getResources().getDisplayMetrics().density*n);}
 public int width(){return PopupSizing.width(host.getResources().getConfiguration().screenWidthDp,compact);}
 public int height(){return host.getResources().getConfiguration().screenHeightDp;}
 public GradientDrawable fill(int value,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(value);d.setCornerRadius(dp(radius));return d;
 }
 public int panelContent(int regular,CoverGlassContent.Role role){
  return coverDisplay?CoverGlassContent.tint(base,ink,role):regular;
 }
 public GradientDrawable shell(){
  int tint=SliverTheme.mix(base,accent,pastel?3:5);
  if(coverDisplay)return CoverPopupEdge.panel(tint,ink,dp(PhoneEditions.sheetRadius(phoneEdition,22)),dp(1),CoverPopupEdge.transparency(host));
  GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{tint,base});
  int radius=PhoneEditions.sheetRadius(phoneEdition,compact?22:28);
  d.setCornerRadius(dp(radius));return d;
 }
 public RippleDrawable ripple(int value,int radius){
  GradientDrawable focused=fill(value,radius);
  focused.setStroke(dp(2),SliverTheme.contrast(ink,value)>=3.0?ink:onAccent);
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  states.addState(new int[]{android.R.attr.state_focused},focused);
  states.addState(new int[]{},fill(value,radius));
  return new RippleDrawable(ColorStateList.valueOf((accent&0xffffff)|0x28000000),states,fill(Color.WHITE,radius));
 }
 public LinearLayout frame(String label){
  return frame(label,new LinearLayout(host));
 }
 public LinearLayout frame(String label,LinearLayout box){
  box.setOrientation(LinearLayout.VERTICAL);
  int padding=dp(compact?13:18);box.setPadding(padding,dp(compact?4:10),padding,padding);
  box.setBackground(shell());box.setAccessibilityPaneTitle(label);box.setFocusableInTouchMode(true);
  return box;
 }
 public TextView text(CharSequence value,int sp,int color){
  TextView v=new TextView(host);v.setText(value);v.setTextSize(sp);v.setTextColor(color);
  if(phoneEdition>=0)SliverFonts.apply(v,400);
  return v;
 }
 private void controlFace(TextView view,int weight){
  view.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  if(phoneEdition>=0)SliverFonts.apply(view,weight);
 }
 public TextView eyebrow(String value){
  TextView v=text(value,11,accent);controlFace(v,600);
  v.setLetterSpacing(.09f);v.setPadding(0,0,0,dp(4));return v;
 }
 public TextView title(String value,int sp){
  TextView v=text(value,sp,ink);controlFace(v,650);
  v.setAccessibilityHeading(true);v.setMaxLines(3);v.setEllipsize(android.text.TextUtils.TruncateAt.END);return v;
 }
 public TextView button(String label,boolean primary,final Runnable run){
  TextView v=new TextView(host){
   @Override public CharSequence getAccessibilityClassName(){return android.widget.Button.class.getName();}
  };
  v.setText(label);v.setTextColor(primary&&SliverTheme.contrast(ink,accent)<4.5?onAccent:ink);v.setTextSize(13);
  controlFace(v,600);v.setGravity(Gravity.CENTER);
  v.setPadding(dp(10),dp(8),dp(10),dp(8));v.setMinHeight(dp(48));
  v.setBackground(ripple(primary?accent:panelContent(raised,CoverGlassContent.Role.CONTROL),13));v.setFocusable(true);
  SliverPress.control(v,false,new View.OnClickListener(){public void onClick(View view){run.run();}});
  return v;
 }
 public SliverGlyph close(final Runnable dismiss){
  SliverGlyph v=new SliverGlyph(host,SliverGlyph.CLOSE,muted);v.circle(panelContent(raised,CoverGlassContent.Role.CONTROL),CoverGlassBlend.argb(ink,27));
  v.action("Close",dismiss);return v;
 }
 public View grip(final LinearLayout panel,final Runnable dismiss){
  if(!compact)return null;
  FrameLayout handle=new FrameLayout(host);
  View stripe=new View(host);stripe.setBackground(fill(SliverTheme.mix(base,muted,48),4));
  handle.addView(stripe,new FrameLayout.LayoutParams(dp(32),dp(3),Gravity.CENTER));
  handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  panel.addView(handle,new LinearLayout.LayoutParams(-1,dp(24)));
  handle.setOnTouchListener(new View.OnTouchListener(){
   float sy,sx;boolean dragging;
   public boolean onTouch(View v,MotionEvent event){
    switch(event.getActionMasked()){
     case MotionEvent.ACTION_DOWN:
      if(event.getPointerCount()!=1)return false;
      panel.animate().cancel();panel.setAlpha(1);panel.setTranslationY(0);sy=event.getRawY();sx=event.getRawX();dragging=false;return true;
     case MotionEvent.ACTION_POINTER_DOWN:dragging=false;settle(panel);return false;
     case MotionEvent.ACTION_MOVE:
      float delta=event.getRawY()-sy,dx=Math.abs(event.getRawX()-sx);
      if(!dragging&&delta>ViewConfiguration.get(host).getScaledTouchSlop()&&delta>dx)dragging=true;
      if(dragging&&ValueAnimator.areAnimatorsEnabled()){
       float offset=Math.max(0,Math.min(dp(82),delta*.66f));
       panel.setTranslationY(offset);panel.setAlpha(1f-.13f*Math.min(1,offset/dp(82)));
      }
      return true;
     case MotionEvent.ACTION_UP:
      if(dragging&&event.getRawY()-sy>dp(48)){dismiss.run();return true;}
     case MotionEvent.ACTION_CANCEL:
      settle(panel);return true;
     default:return true;
    }
   }
  });
  return handle;
 }
 private static void settle(View panel){
  panel.animate().cancel();
  if(!ValueAnimator.areAnimatorsEnabled()){panel.setAlpha(1);panel.setTranslationY(0);return;}
  panel.animate().translationY(0).alpha(1).setDuration(154)
   .setInterpolator(new android.view.animation.DecelerateInterpolator(1.65f)).start();
 }
 public ScrollView scroll(final int reserved){
  ScrollView v=new ScrollView(host){
   @Override protected void onMeasure(int width,int heightSpec){
    int limit=dp(PopupSizing.body(height(),reserved,false));
    if(View.MeasureSpec.getMode(heightSpec)!=View.MeasureSpec.UNSPECIFIED)limit=Math.min(limit,View.MeasureSpec.getSize(heightSpec));
    super.onMeasure(width,View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST));
   }
  };
  v.setFillViewport(false);v.setVerticalScrollBarEnabled(true);v.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  return v;
 }
 public void prepare(Dialog dialog,boolean secure,boolean bottom,boolean dim){
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setCanceledOnTouchOutside(true);
  Window w=dialog.getWindow();if(w==null)return;
  w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  w.setWindowAnimations(!ValueAnimator.areAnimatorsEnabled()?0:bottom&&compact?R.style.SliverPanelAnimation:R.style.SliverCenteredPanelAnimation);
  if(secure)w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  if(dim&&!coverDisplay){w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(compact?.26f:.34f);}
  else w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
  w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  anchor(w,bottom);
 }
 public void anchor(Window window,boolean bottom){
  boolean dock=bottom&&compact;
  window.setGravity(dock?Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL:Gravity.CENTER);
  WindowManager.LayoutParams bounds=window.getAttributes();bounds.y=dock?dp(14):0;window.setAttributes(bounds);
 }
 public static void dismissImmediately(Dialog dialog){
  Window w=dialog.getWindow();
  if(w!=null){w.setWindowAnimations(0);w.getDecorView().setVisibility(View.INVISIBLE);}
  dialog.dismiss();
 }
 public void present(Dialog dialog,View content,boolean bottom){
  dialog.setContentView(content);dialog.show();
  Window w=dialog.getWindow();if(w!=null)w.setLayout(dp(width()),WindowManager.LayoutParams.WRAP_CONTENT);
  // Window animations cover hardware Back, outside taps and programmatic close once,
  // without retaining a view/Activity callback during dismissal.
 }
}
