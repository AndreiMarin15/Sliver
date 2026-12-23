package me.arc.sliver.ui;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.PathInterpolator;

/** Animate the surface only. Backdrop, touch blocking and privacy are owned by the host. */
public final class SheetExitMotion {
 public static void finish(View surface,int direction,float travel,boolean released,Runnable done) {
  surface.animate().cancel();
  if(!ValueAnimator.areAnimatorsEnabled()||!surface.isAttachedToWindow()){
   done.run();return;
  }
  float density=surface.getResources().getDisplayMetrics().density;
  float start=surface.getTranslationY()/density;
  surface.animate().translationY(SheetExitPolicy.target(start,direction,travel)*density).alpha(0f)
   .setDuration(SheetExitPolicy.duration(surface.getHeight()/density,released))
   .setInterpolator(released?new PathInterpolator(.19f,.48f,.68f,1f):new PathInterpolator(.28f,.12f,.72f,1f))
   .withEndAction(done).start();
 }
 public static void settle(View surface){
  surface.animate().cancel();
  if(!ValueAnimator.areAnimatorsEnabled()){
   surface.setTranslationY(0);surface.setAlpha(1);surface.setScaleX(1);surface.setScaleY(1);return;
  }
  surface.animate().translationY(0).alpha(1).scaleX(1).scaleY(1).setDuration(235)
   .setInterpolator(new PathInterpolator(.18f,.87f,.28f,1.04f)).start();
 }
 private SheetExitMotion(){}
}
