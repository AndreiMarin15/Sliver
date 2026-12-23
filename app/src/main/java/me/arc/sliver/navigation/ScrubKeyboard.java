package me.arc.sliver.navigation;

/** Keyboard and accessibility browse the same section order without modifying touch scrubbing. */
public final class ScrubKeyboard {
 public static int destination(int count,int current,int direction){
  if(count<=0||(direction!=-1&&direction!=1))return -1;
  if(current<0||current>=count)return direction==1?0:count-1;
  int next=current+direction;
  return next>=0&&next<count?next:-1;
 }
 private ScrubKeyboard(){}
}
