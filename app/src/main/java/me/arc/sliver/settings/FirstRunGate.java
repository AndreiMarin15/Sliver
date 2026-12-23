package me.arc.sliver.settings;

/** Never infer a fresh install from a missing new preference alone. */
public final class FirstRunGate {
 public static final String COMPLETE="widget_setup_complete";
 private FirstRunGate(){}
 public static boolean shouldOffer(boolean done,boolean existingChoices,long firstInstalled,long lastUpdated){
  return !done&&!existingChoices&&firstInstalled>0&&firstInstalled==lastUpdated;
 }
}
