package me.arc.sliver.ui;


import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.animation.ValueAnimator;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Native pressed states: never consumes touch, scroll, keyboard, or accessibility input. */
public final class SliverPress {
 private SliverPress(){}
 static void feedback(View control,boolean compact){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  StateListAnimator a=new StateListAnimator();
  a.addState(new int[]{android.R.attr.state_enabled,android.R.attr.state_pressed},scale(control,compact?.94f:.98f,70));
  a.addState(new int[0],scale(control,1f,145));
  control.setStateListAnimator(a);
 }
 private static ObjectAnimator scale(View view,float value,long duration){
  ObjectAnimator a=ObjectAnimator.ofPropertyValuesHolder(view,
   PropertyValuesHolder.ofFloat(View.SCALE_X,value),PropertyValuesHolder.ofFloat(View.SCALE_Y,value));
  a.setDuration(duration);a.setInterpolator(new DecelerateInterpolator(1.4f));return a;
 }
 public static View.OnClickListener guarded(final View.OnClickListener tap){
  final TapWindow gate=new TapWindow(280);
  return new View.OnClickListener(){public void onClick(View view){
   if(view.isEnabled()&&gate.take(SystemClock.uptimeMillis()))tap.onClick(view);
  }};
 }
 public static void control(View view,boolean compact,View.OnClickListener tap){
  feedback(view,compact);view.setOnClickListener(guarded(tap));
 }
 public static void confirmed(View view){
  if(view==null)return;
  view.performHapticFeedback(Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.VIRTUAL_KEY);
 }
}
