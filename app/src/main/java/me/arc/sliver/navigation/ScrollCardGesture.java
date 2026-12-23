package me.arc.sliver.navigation;

/** A deliberate swipe changes exactly one card. No momentum or tap-to-jump. */
public final class ScrollCardGesture {
 private ScrollCardGesture(){}
 public static float preview(float primary,float other,float threshold){
  if(!Float.isFinite(primary)||!Float.isFinite(other)||threshold<=0||
     Math.abs(primary)<Math.max(threshold*.24f,Math.abs(other)*1.35f))return 0f;
  return Math.max(-1f,Math.min(1f,-primary/(threshold*2.2f)));
 }
 public static float position(int current,int count,float progress){
  if(count<=1)return 0f;
  if(!Float.isFinite(progress))progress=0f;
  float delta=Math.max(-1f,Math.min(1f,progress));
  return Math.max(0f,Math.min(1f,(current+delta)/(count-1f)));
 }
 public static int step(float primary,float other,float threshold){
  if(!Float.isFinite(primary)||!Float.isFinite(other)||Math.abs(primary)<threshold||
     Math.abs(primary)<Math.abs(other)*1.35f)return 0;
  return primary<0?1:-1;
 }
}
