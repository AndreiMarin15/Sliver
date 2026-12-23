package me.arc.sliver.cover;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
/** Animate the first drawn cover frame, never the window or input handoff. */
public final class CoverEntranceMotion implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {
 private final View root,content;
 private boolean pending=true;
 private CoverEntranceMotion(View root,View content){this.root=root;this.content=content;}
 public static void start(View root,View list,View grid,boolean inner){
  if(inner || !ValueAnimator.areAnimatorsEnabled())return;
  View content=grid!=null&&grid.getVisibility()==View.VISIBLE?grid:list;
  if(content==null||content.getVisibility()!=View.VISIBLE)return;
  ViewTreeObserver observer=root.getViewTreeObserver();
  if(!observer.isAlive())return;
  CoverEntranceMotion motion=new CoverEntranceMotion(root,content);
  root.addOnAttachStateChangeListener(motion);observer.addOnPreDrawListener(motion);
 }
 private void removePreDraw(){if(pending){pending=false;ViewTreeObserver observer=root.getViewTreeObserver();if(observer.isAlive())observer.removeOnPreDrawListener(this);}}
 public boolean onPreDraw(){
  removePreDraw();
  if(!root.isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled()){reset();return true;}
  root.animate().cancel();content.animate().cancel();
  root.setScaleX(1.055f);root.setScaleY(1.055f);content.setAlpha(.60f);
  PathInterpolator ease=new PathInterpolator(.12f,.75f,.24f,1f);
  content.animate().alpha(1f).setStartDelay(0).setDuration(105).setInterpolator(ease).start();
  root.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(150).setInterpolator(ease).withEndAction(()->{
   root.setScaleX(1f);root.setScaleY(1f);content.setAlpha(1f);root.removeOnAttachStateChangeListener(this);
  }).start();
  return true;
 }
 private void reset(){removePreDraw();root.animate().cancel();content.animate().cancel();root.setScaleX(1f);root.setScaleY(1f);content.setAlpha(1f);root.removeOnAttachStateChangeListener(this);}
 public void onViewAttachedToWindow(View v){}
 public void onViewDetachedFromWindow(View v){reset();}
}
