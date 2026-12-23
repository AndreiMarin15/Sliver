package me.arc.sliver.settings;

/** Keep the launcher guide consistent on both Settings routes. */
public final class CoverHomeSettingsCopy {
 public static String mode(boolean grid){return grid?"Grid Home":"A–Z Home";}
 static String gestures(boolean grid){
  return grid?"By default, swipe up for Apps. Swipe down for alerts. To leave All Apps, swipe down at the top or up at the bottom, or tap the heading. Hold a blank area on Home to edit apps and widgets.":
   "Swipe up for Search. Swipe down for alerts. Drag the A–Z rail to jump to a letter.";
 }
 private CoverHomeSettingsCopy(){}
}
