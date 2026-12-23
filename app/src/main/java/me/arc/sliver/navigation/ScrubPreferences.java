package me.arc.sliver.navigation;

/** Saved scrub style and a width-bounded curve shared with the live settings preview. */
public final class ScrubPreferences {
 public static final String CURVE="scrub_curve",HAPTICS="scrub_haptic_ticks",EMPHASIS="scrub_letter_emphasis";
 public static final int DEFAULT_CURVE=72;
 private ScrubPreferences(){}
 public static int clampCurve(int curve){return Math.max(0,Math.min(100,curve));}
 static float maxBend(float dpWidth,int curve){
  return Math.min(Math.max(0,dpWidth-24),clampCurve(curve)*.72f);
 }
}
