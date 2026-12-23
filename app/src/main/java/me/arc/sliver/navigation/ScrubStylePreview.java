package me.arc.sliver.navigation;

import me.arc.sliver.appearance.ScrubPalette;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** Interactive, sample-only scrub rail using the same curve falloff as the cover panel. */
public final class ScrubStylePreview extends View {
 private static final String DESCRIPTION="Scrub style preview. Drag the letter rail to try a section.";
 private static final String[] LETTERS={"A","D","G","J","M","P","S","V","Y"};
 private static final String[][] APP_NAMES={{"Audio","Albums"},{"Drive","Docs"},{"Gallery","Games"},{"Journal","Jobs"},
  {"Maps","Messages"},{"Photos","Podcasts"},{"Settings","Store"},{"Video","Voice"},{"YouTube","Your notes"}};
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final ScrubPalette palette;
 private final Typeface normal=Typeface.create("sans-serif",Typeface.NORMAL);
 private final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
 private final float density,scaledDensity;
 private int curve=ScrubPreferences.DEFAULT_CURVE,selected=4;
 private float focus=4;
 private boolean haptics=true,emphasis=true,dragging,left;

 public ScrubStylePreview(Context context,ScrubPalette palette){
  super(context);this.palette=palette;
  density=getResources().getDisplayMetrics().density;
  scaledDensity=getResources().getDisplayMetrics().scaledDensity;
  setContentDescription(DESCRIPTION);
  setFocusable(true);setClickable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  announcePosition();
 }

 public void setOptions(int curve,boolean haptics,boolean emphasis){
  this.curve=ScrubPreferences.clampCurve(curve);
  this.haptics=haptics;this.emphasis=emphasis;invalidate();
 }
 public void setLeft(boolean left){this.left=left;invalidate();}
 private float dp(float n){return n*density;}
 private float sp(float n){return n*scaledDensity;}
 private float railTop(){return dp(18);}
 private float railStep(){return Math.max(dp(1),(getHeight()-2*railTop())/(LETTERS.length-1));}
 private void announcePosition(){
  String state="Sample letter "+LETTERS[selected];
  if(android.os.Build.VERSION.SDK_INT>=30)setStateDescription(state);
  else setContentDescription(DESCRIPTION+" "+state+".");
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);
  float w=getWidth(),h=getHeight();
  paint.setColor(palette.base);c.drawRoundRect(0,0,w,h,dp(16),dp(16),paint);
  paint.setTextAlign(left?Paint.Align.RIGHT:Paint.Align.LEFT);paint.setTypeface(medium);paint.setColor(palette.dim);paint.setTextSize(sp(11));
  float listX=left?w-dp(15):dp(15);
  c.drawText("SCRUB PREVIEW",listX,dp(25),paint);
  paint.setColor(palette.accent);paint.setTextSize(sp(24));
  c.drawText(LETTERS[selected],listX,dp(62),paint);
  paint.setTypeface(normal);paint.setTextSize(sp(14));paint.setColor(palette.ink);
  c.drawText(APP_NAMES[selected][0],listX,dp(89),paint);
  c.drawText(APP_NAMES[selected][1],listX,dp(113),paint);
  paint.setColor(palette.dim);paint.setTextSize(sp(10));c.drawText("Drag the letters to try it",listX,h-dp(15),paint);

  float peak=ThumbArc.reach(w,density,curve),radius=ThumbArc.badgeRadius(w,density)*.8f;
  paint.setTextAlign(Paint.Align.CENTER);
  for(int i=0;i<LETTERS.length;i++){
   boolean active=i==selected;
   float weight=ThumbArc.falloff(i-focus,LETTERS.length,curve);
   float x=ThumbArc.position(left,w,dp(16),peak*weight),y=railTop()+i*railStep();
   paint.setTextSize(sp(active&&emphasis?12f:11f));paint.setTypeface(active&&emphasis?medium:normal);
   paint.setColor(palette.railColor(active,weight));
   c.drawText(LETTERS[i],x,y-(paint.ascent()+paint.descent())*.5f,paint);
   if(active&&emphasis){
    float chip=x+(left?1:-1)*(radius+dp(9));
    paint.setColor(palette.ink);c.drawCircle(chip,y,radius,paint);
    paint.setColor(palette.base);paint.setTextSize(radius*1.12f);
    c.drawText(LETTERS[i],chip,y-(paint.ascent()+paint.descent())*.5f,paint);
   }
  }
 }
 private void choose(float position,boolean announce){
  focus=Math.max(0,Math.min(LETTERS.length-1,position));
  int next=Math.round(focus);
  if(next!=selected){
   selected=next;
   if(haptics)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
  }
  if(announce)announcePosition();
  invalidate();
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    if(left?e.getX()>dp(98):e.getX()<getWidth()-dp(98))return false;
    dragging=true;getParent().requestDisallowInterceptTouchEvent(true);
    choose((e.getY()-railTop())/railStep(),false);return true;
   case MotionEvent.ACTION_MOVE:
    if(!dragging)return false;
    choose((e.getY()-railTop())/railStep(),false);return true;
   case MotionEvent.ACTION_UP:
    if(!dragging)return false;
    choose(Math.round((e.getY()-railTop())/railStep()),true);
    dragging=false;getParent().requestDisallowInterceptTouchEvent(false);
    performClick();return true;
   case MotionEvent.ACTION_CANCEL:
    if(!dragging)return false;
    choose(selected,true);
    dragging=false;getParent().requestDisallowInterceptTouchEvent(false);return true;
   default:return dragging;
  }
 }
 @Override public boolean performClick(){super.performClick();return true;}
 @Override public boolean onKeyDown(int code,KeyEvent event){
  if(code==KeyEvent.KEYCODE_DPAD_UP&&selected>0){choose(selected-1,true);return true;}
  if(code==KeyEvent.KEYCODE_DPAD_DOWN&&selected<LETTERS.length-1){choose(selected+1,true);return true;}
  return super.onKeyDown(code,event);
 }
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
  super.onInitializeAccessibilityNodeInfo(info);info.setScrollable(true);
  if(selected<LETTERS.length-1)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
  if(selected>0)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
 }
 @Override public boolean performAccessibilityAction(int action,Bundle args){
  if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD&&selected<LETTERS.length-1){choose(selected+1,true);return true;}
  if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD&&selected>0){choose(selected-1,true);return true;}
  return super.performAccessibilityAction(action,args);
 }
}
