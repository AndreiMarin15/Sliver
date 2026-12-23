package me.arc.sliver.nowbar;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

/** Brief, directional view transitions. No continuous animation, layer, or timer. */
public final class GlancePanelMotion {
 private static final PathInterpolator EASE=new PathInterpolator(.20f,.72f,.20f,1f);
 private GlancePanelMotion(){}
 public static void carousel(View view,int direction){enter(view,direction*13,0,.84f,170);}
 public static void note(View view,boolean forward){enter(view,0,forward?7:-6,.88f,155);}
 public static void state(View view){enter(view,0,3,.93f,125);}
 private static void enter(final View view,float x,float y,float alpha,final long duration){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  float density=view.getResources().getDisplayMetrics().density;
  view.animate().cancel();
  view.setTranslationX(x*density);view.setTranslationY(y*density);view.setAlpha(alpha);
  final Runnable play=new Runnable(){public void run(){
   if(!view.isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled()){
    view.setTranslationX(0);view.setTranslationY(0);view.setAlpha(1);return;
   }
   view.animate().translationX(0f).translationY(0f).alpha(1f).setDuration(duration).setInterpolator(EASE).start();
  }};
  if(view.isLaidOut()){play.run();return;}
  ViewTreeObserver observer=view.getViewTreeObserver();
  if(observer.isAlive())observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
   public boolean onPreDraw(){
    ViewTreeObserver current=view.getViewTreeObserver();
    if(current.isAlive())current.removeOnPreDrawListener(this);
    play.run();return true;
   }
  });
 }
}
