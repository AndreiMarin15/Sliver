package me.arc.sliver.navigation;

import me.arc.sliver.cover.DirectOverlayPolicy;

final class ThumbArcTest {
 public static void main(String[] args){
  float density=2.4f,width=948,peak=ThumbArc.reach(width,density,ScrubPreferences.DEFAULT_CURVE);
  check(peak>=235&&peak<=265); // Physical proportions, independent of letter count.
  check(ThumbArc.reach(width,density,0)==0);
  check(ThumbArc.reach(680,density,100)<ThumbArc.reach(width,density,100));
  check(ThumbArc.falloff(0,21,72)==1f);
  check(ThumbArc.falloff(5,21,72)>.48f&&ThumbArc.falloff(10,21,72)<.16f);
  check(ThumbArc.falloff(5,21,72)==ThumbArc.falloff(-5,21,72));
  check(ThumbArc.falloff(2,9,72)>.5f); // A similar physical arc with sparse alphabets.
  float left=ThumbArc.position(true,500,75,peak),right=ThumbArc.position(false,500,75,peak);
  check(Math.abs(left+right-500)<.001f);
  int w=ThumbArc.drawWidth((int)width,73,density);
  check(w>73+peak+2*ThumbArc.badgeRadius(width,density)&&w<=width);
  check(DirectOverlayPolicy.letterAt(110,420,21)==5); // Appearance never remaps y.
 }
 private static void check(boolean value){if(!value)throw new AssertionError("thumb geometry");}
}
