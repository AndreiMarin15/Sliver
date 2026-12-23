package me.arc.sliver.navigation;

/** Visual-only rail geometry. Section hit testing remains vertical and camera safe. */
public final class ThumbArc {
 private ThumbArc(){}
 public static float reach(float width,float density,int curve){
  if(width<=0||density<=0)return 0;
  float t=ScrubPreferences.clampCurve(curve)/100f;
  return Math.min(116f*density,width*.355f*(.65f*t+.35f*(float)Math.sqrt(t)));
 }
 public static float falloff(float distance,int count,int curve){
  float spread=Math.max(1.08f,(count-1)*(.20f+.037f*ScrubPreferences.clampCurve(curve)/100f));
  float x=distance/spread;
  return (float)Math.exp(-.5f*x*x);
 }
 public static float badgeRadius(float width,float density){
  return Math.max(13f*density,Math.min(19f*density,width*.051f));
 }
 public static float position(boolean left,float localWidth,float inset,float bend){
  return left?inset+bend:localWidth-inset-bend;
 }
 public static int drawWidth(int viewport,int outerInset,float density){
  int required=(int)Math.ceil(reach(viewport,density,100)+2*badgeRadius(viewport,density)+22*density);
  return Math.min(Math.max(1,viewport),outerInset+required);
 }
}
