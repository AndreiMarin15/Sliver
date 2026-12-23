package me.arc.sliver.navigation;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/** Hand off horizontal swipes to the cards, but leave vertical app-list scrolling and taps alone. */
public final class ScrollCardSurface extends LinearLayout {
 public interface Step {void move(int amount);void preview(float progress);}
 private final Step action;
 private final float threshold;
 private int pointer=-1;
 private float x,y;
 private boolean intercepted,rejected;
 public ScrollCardSurface(Context c,Step action){
  super(c);this.action=action;
  threshold=Math.max(ViewConfiguration.get(c).getScaledTouchSlop()*1.6f,18*c.getResources().getDisplayMetrics().density);
 }
 private void reset(){pointer=-1;intercepted=false;rejected=false;action.preview(0f);}
 @Override public boolean onInterceptTouchEvent(MotionEvent event){
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    reset();pointer=event.getPointerId(0);x=event.getX();y=event.getY();return false;
   case MotionEvent.ACTION_POINTER_DOWN:
    if(!intercepted)rejected=true;return intercepted;
   case MotionEvent.ACTION_MOVE:
    int p=event.findPointerIndex(pointer);
    if(rejected||p<0)return false;
    float dx=event.getX(p)-x,dy=event.getY(p)-y;
    if(ScrollCardGesture.step(dy,dx,threshold)!=0){rejected=true;return false;}
    if(ScrollCardGesture.step(dx,dy,threshold)!=0){
     intercepted=true;
     action.preview(ScrollCardGesture.preview(dx,dy,threshold));
     getParent().requestDisallowInterceptTouchEvent(true);return true;
    }
    return false;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:reset();return false;
   default:return intercepted;
  }
 }
 @Override public boolean onTouchEvent(MotionEvent event){
  if(event.getActionMasked()==MotionEvent.ACTION_DOWN){
   // The card may have empty space with no child handling taps.
   reset();pointer=event.getPointerId(0);x=event.getX();y=event.getY();return true;
  }
  if(pointer<0)return true;
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_POINTER_DOWN:
   case MotionEvent.ACTION_CANCEL:reset();return true;
   case MotionEvent.ACTION_MOVE:
    int move=event.findPointerIndex(pointer);
    if(!rejected&&move>=0)action.preview(ScrollCardGesture.preview(event.getX(move)-x,event.getY(move)-y,threshold));
    return true;
   case MotionEvent.ACTION_UP:
    int p=event.findPointerIndex(pointer);
    int step=rejected||p<0?0:ScrollCardGesture.step(event.getX(p)-x,event.getY(p)-y,threshold);
    reset();if(step!=0)action.move(step);return true;
   default:return true;
  }
 }
}
