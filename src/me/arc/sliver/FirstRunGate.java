package me.arc.sliver;

/** Never infer a fresh install from a missing new preference alone. */
final class FirstRunGate {
 static final String COMPLETE="widget_setup_complete";
 private FirstRunGate(){}
 static boolean shouldOffer(boolean done,boolean existingChoices,long firstInstalled,long lastUpdated){
  return !done&&!existingChoices&&firstInstalled>0&&firstInstalled==lastUpdated;
 }
}
