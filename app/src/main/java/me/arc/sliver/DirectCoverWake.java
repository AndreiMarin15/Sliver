package me.arc.sliver;

/** A bounded display-settle window. Repeated callbacks share one burst, not one timer each. */
final class DirectCoverWake {
 private static final long[] RECHECK={90,150,270,470,780,1250,1550};
 private static final long EXTRA_UNLOCK_WAIT_MS=25_000,LOCKED_RECHECK_MS=900;
 private long lockedAt=-1;
 private int step=-1;
 private boolean attachBudget;
 private long screenOffAt=-1;
 // These timestamps use elapsed realtime so a suspended device still counts as asleep.
 void screenOff(long now){if(screenOffAt<0)screenOffAt=now;lockedAt=-1;}
 boolean takeSleepGap(long now){
  boolean slept=hasSleepGap(now);
  clearScreenOff();
  return slept;
 }
 boolean hasSleepGap(long now){return screenOffAt>=0&&confirmedGap(now-screenOffAt);}
 void clearScreenOff(){screenOffAt=-1;}
 boolean pending(){return step>=0;}
 void begin(){if(!pending())step=0;}
 // Screen-on and unlock are real lifecycle boundaries. A speculative check
 // after screen-off may already have spent nearly the whole old burst.
 void restart(){finish();lockedAt=-1;begin();}
 // One fresh, short attach budget after the display actually becomes usable.
 // Display flapping cannot repeatedly extend the same burst.
 boolean coverReady(){
  if(!pending()||attachBudget)return false;
  attachBudget=true;step=0;return true;
 }
 static boolean windowReady(boolean attached,int width,int height){
  return attached&&width>0&&height>0;
 }
 long nextDelay(){
  if(!pending())return -1;
  if(step==RECHECK.length){finish();return -1;}
  return RECHECK[step++];
 }
 // Only an illuminated, locked cover gets this tail. No polling in standby,
 // on the inner display, or indefinitely if Samsung never sends USER_PRESENT.
 void observeLockedCover(long now){if(lockedAt<0)lockedAt=now;}
 void clearedKeyguard(){lockedAt=-1;}
 long lateUnlockDelay(long now){
  if(lockedAt<0)return -1;
  long remaining=EXTRA_UNLOCK_WAIT_MS-(now-lockedAt);
  return remaining>0?Math.min(LOCKED_RECHECK_MS,remaining):-1;
 }
 boolean confirmedGap(long millis){return millis>=450;}
 boolean shouldRestoreAfterGap(boolean slept,boolean displayGap,boolean handoff,boolean launchSettling){
  // Launch grace protects brief display churn, not a previous session after sleep.
  return handoff&&(slept||displayGap&&!launchSettling);
 }
 void finish(){step=-1;attachBudget=false;}
}
