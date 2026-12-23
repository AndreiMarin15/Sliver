package me.arc.sliver.settings;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/** Swaps only the scrolling page. The settings toolbar stays in place. */
public final class SettingsPageMotion extends FrameLayout {
 private static final PathInterpolator EASE=new PathInterpolator(.2f,0f,0f,1f);
 private View page;
 public SettingsPageMotion(Context context){super(context);setClipChildren(true);}
 public void show(View next,int direction){
  View previous=page;
  // Release any stale outgoing view before a rapid second navigation.
  for(int index=getChildCount()-1;index>=0;index--){
   View child=getChildAt(index);child.animate().cancel();if(child!=previous)removeViewAt(index);
  }
  page=next;
  addView(next,new FrameLayout.LayoutParams(-1,-1));
  next.setAlpha(1f);next.setTranslationX(0f);
  if(previous==null)return;
  if(direction==0||!ValueAnimator.areAnimatorsEnabled()||!isLaidOut()){
   removeView(previous);return;
  }
  float sign=(direction>0?1f:-1f)*(getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?-1f:1f);
  float unit=getResources().getDisplayMetrics().density;
  // Keep the incoming hit area full-width throughout the transition.
  next.setAlpha(.78f);
  if(previous instanceof android.view.ViewGroup)
   ((android.view.ViewGroup)previous).setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
  previous.cancelPendingInputEvents();previous.clearFocus();
  previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  previous.animate().alpha(0f).translationX(-sign*unit*13).setDuration(145)
   .setInterpolator(EASE).withEndAction(()->{if(page!=previous)removeView(previous);}).start();
  next.animate().translationX(0f).alpha(1f).setDuration(210).setInterpolator(EASE).start();
 }
}
