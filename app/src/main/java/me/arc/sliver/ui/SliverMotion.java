package me.arc.sliver.ui;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

/** Short foreground transitions only: no tick, listener, or persistent rendering layer. */
public final class SliverMotion {
 private static final PathInterpolator EASE=new PathInterpolator(.20f,.70f,.22f,1f);
 private SliverMotion(){}
 public static boolean enabled(){return ValueAnimator.areAnimatorsEnabled();}
 public static void charge(View view){
  if(!enabled()||!view.isShown())return;
  view.animate().cancel();
  view.setScaleX(.96f);view.setScaleY(.96f);view.setAlpha(.78f);
  view.animate().scaleX(1f).scaleY(1f).alpha(1f).setInterpolator(EASE).setDuration(300).start();
 }
 public static void disclosure(View details,boolean show){
  details.animate().cancel();
  if(show){details.setVisibility(View.VISIBLE);content(details);}
  else if(!enabled()||!details.isShown()){
   details.setVisibility(View.GONE);details.setAlpha(1f);details.setTranslationY(0f);
  }else details.animate().alpha(0f).translationY(-3*details.getResources().getDisplayMetrics().density)
   .setDuration(116).setInterpolator(EASE).withEndAction(()->{
    details.setVisibility(View.GONE);details.setAlpha(1f);details.setTranslationY(0f);
   }).start();
 }
 public static void page(View view,boolean forward){enter(view,forward?8:-5,.87f,175);}
 public static void content(View view){enter(view,3,.86f,130);}
 public static void panel(View view){enter(view,7,.80f,160);}
 private static void enter(final View view,final float dy,final float alpha,final long duration){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  if(!view.isLaidOut()){
   ViewTreeObserver observer=view.getViewTreeObserver();
   if(observer.isAlive())observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
    public boolean onPreDraw(){
     ViewTreeObserver current=view.getViewTreeObserver();
     if(current.isAlive())current.removeOnPreDrawListener(this);
     play(view,dy,alpha,duration);return true;
    }
   });
   return;
  }
  play(view,dy,alpha,duration);
 }
 private static void play(View view,float dy,float alpha,long duration){
  view.animate().cancel();
  if(!ValueAnimator.areAnimatorsEnabled()||!view.isShown()){
   view.setAlpha(1f);view.setTranslationY(0f);return;
  }
  view.setAlpha(alpha);
  view.setTranslationY(dy*view.getResources().getDisplayMetrics().density);
  view.animate().alpha(1f).translationY(0f).setInterpolator(EASE).setDuration(duration).start();
 }
}
