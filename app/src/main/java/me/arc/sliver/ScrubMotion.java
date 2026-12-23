package me.arc.sliver;

import android.animation.ValueAnimator;
import android.os.SystemClock;
import android.view.View;

/** Tracks the finger closely while applying a little easing to the visual emphasis. */
final class ScrubMotion {
 private long last;
 private float value=Float.NaN;
 void reset(){value=Float.NaN;last=0;}
 float focus(View rail,float finger,float settled){
  float target=finger>=0?finger:settled;
  long now=SystemClock.uptimeMillis();
  if(Float.isNaN(value)||!ValueAnimator.areAnimatorsEnabled()||!rail.isShown()){
   value=target;last=now;return value;
  }
  long elapsed=Math.max(8,Math.min(24,now-last));last=now;
  float difference=target-value;
  if(Math.abs(difference)<.028f){value=target;return value;}
  value+=difference*(1f-(float)Math.exp(-elapsed/(finger>=0?19.0:28.0)));
  rail.postInvalidateOnAnimation();
  return value;
 }
}
