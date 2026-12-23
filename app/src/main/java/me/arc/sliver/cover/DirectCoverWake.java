package me.arc.sliver.cover;

/** A bounded display-settle window. Repeated callbacks share one burst, not one timer each. */
public final class DirectCoverWake {
 private static final long[] RECHECK={90,150,270,470,780,1250,1550};
 private static final long EXTRA_UNLOCK_WAIT_MS=25_000,LOCKED_RECHECK_MS=900;
 private long lockedAt=-1;
 private int step=-1;
 private boolean attachBudget;
 private long screenOffAt=-1;
 // These timestamps use elapsed realtime so a suspended device still counts as asleep.
 public void screenOff(long now){if(screenOffAt<0)screenOffAt=now;lockedAt=-1;}
 public boolean takeSleepGap(long now){
  boolean slept=hasSleepGap(now);
  clearScreenOff();
  return slept;
 }
 public boolean hasSleepGap(long now){return screenOffAt>=0&&confirmedGap(now-screenOffAt);}
 public void clearScreenOff(){screenOffAt=-1;}
 public boolean pending(){return step>=0;}
 public void begin(){if(!pending())step=0;}
 // Screen-on and unlock are real lifecycle boundaries. A speculative check
 // after screen-off may already have spent nearly the whole old burst.
 public void restart(){finish();lockedAt=-1;begin();}
 // One fresh, short attach budget after the display actually becomes usable.
 // Display flapping cannot repeatedly extend the same burst.
 public boolean coverReady(){
  if(!pending()||attachBudget)return false;
  attachBudget=true;step=0;return true;
 }
 public static boolean windowReady(boolean attached,int width,int height){
  return attached&&width>0&&height>0;
 }
 public long nextDelay(){
  if(!pending())return -1;
  if(step==RECHECK.length){finish();return -1;}
  return RECHECK[step++];
 }
 // Only an illuminated, locked cover gets this tail. No polling in standby,
 // on the inner display, or indefinitely if Samsung never sends USER_PRESENT.
 public void observeLockedCover(long now){if(lockedAt<0)lockedAt=now;}
 public void clearedKeyguard(){lockedAt=-1;}
 public long lateUnlockDelay(long now){
  if(lockedAt<0)return -1;
  long remaining=EXTRA_UNLOCK_WAIT_MS-(now-lockedAt);
  return remaining>0?Math.min(LOCKED_RECHECK_MS,remaining):-1;
 }
 public boolean confirmedGap(long millis){return millis>=450;}
 public boolean shouldRestoreAfterGap(boolean slept,boolean displayGap,boolean handoff,boolean launchSettling){
  // Launch grace protects brief display churn, not a previous session after sleep.
  return handoff&&(slept||displayGap&&!launchSettling);
 }
 public void finish(){step=-1;attachBudget=false;}
}
