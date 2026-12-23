package me.arc.sliver.navigation;

/** Smooth, symmetric falloff around the eased rail focus. */
public final class ScrubArc {
 private static final float FADE=.44f;
 private ScrubArc(){}
 // On release, the letters return to a straight rail before it fades out.
 public static float visibility(float exposure){return Math.max(0f,Math.min(1f,exposure/FADE));}
 public static float curve(float exposure){return Math.max(0f,Math.min(1f,(exposure-FADE)/(1f-FADE)));}
 static float weight(float distance){
  float t=Math.min(1f,Math.abs(distance)/3.25f);
  return 1f-t*t*(3f-2f*t);
 }
 static float spread(float distance,int curve){
  return distance/(1f+.62f*ScrubPreferences.clampCurve(curve)/100f);
 }
 static float offset(float distance,boolean motion,int curve){
  return offset(spread(distance,curve),motion);
 }
 static float offset(float distance,boolean motion){
  if(!motion)return 0f;
  float emphasis=weight(distance);
  return emphasis*emphasis;
 }
}
