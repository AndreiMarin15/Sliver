package me.arc.sliver.cover;
public final class DirectCoverWakeTest {
 private static void check(boolean b,String name){if(!b)throw new AssertionError(name);}
 public static void main(String[] args){
  DirectCoverWake wake=new DirectCoverWake();
  check(!wake.pending()&&wake.nextDelay()==-1,"no idle polling");
  wake.begin();
  check(wake.nextDelay()==90,"first recheck follows display settle");
  wake.begin();
  check(wake.nextDelay()==150,"display callbacks cannot reset a running burst");
  long sum=240;int remaining=0;
  for(long delay;(delay=wake.nextDelay())>=0;){sum+=delay;remaining++;}
  check(remaining==5&&sum>=3500&&sum<5000,"late unlock covered; finite retries");
  check(!wake.pending()&&wake.nextDelay()==-1,"locked cover stops polling");
  wake.begin();check(wake.nextDelay()==90,"new wake after exhausted burst");
  check(!wake.confirmedGap(449)&&wake.confirmedGap(450),"brief invalid display preserves app handoff");
  wake.finish();check(wake.nextDelay()==-1,"successful attach cancels remaining checks");
  check(!DirectCoverHomePolicy.show(true,false,true,false),"never cover an active app merely because timing changed");
  check(!DirectCoverHomePolicy.show(false,false,false,false),"never attach on an ineligible display");
  wake.begin();
  for(int i=0;i<6;i++)wake.nextDelay();
  wake.restart();
  check(wake.nextDelay()==90,"real screen-on is not using up the screen-off retry budget");
  for(int i=0;i<6;i++)wake.nextDelay();
  check(wake.coverReady(),"a late unlock still leaves time to attach and lay out");
  check(wake.nextDelay()==90&&!wake.coverReady()&&wake.nextDelay()==150,
   "a transient cover state change cannot reset the attach budget again");
  int attachChecks=2;
  while(wake.nextDelay()>=0)attachChecks++;
  check(attachChecks==7&&!wake.coverReady(),"an unusable window cannot cause endless polling");
  check(!DirectCoverWake.windowReady(true,0,310)&&!DirectCoverWake.windowReady(true,301,0),
   "attached but not laid out is not success");
  check(!DirectCoverWake.windowReady(false,301,310)&&DirectCoverWake.windowReady(true,301,310),
   "only an attached, laid-out window counts as success");
  wake.screenOff(1_000);
  wake.finish();
  wake.restart();
  check(wake.takeSleepGap(1_500),"first eligible wake keeps proof of sleep");
  check(!wake.takeSleepGap(1_600),"only the first wake callback consumes the gap");
  wake.screenOff(2_000);
  check(!wake.takeSleepGap(2_200),"short display transitions are not sleep");
  wake.screenOff(3_000);
  wake.clearScreenOff();
  check(!wake.takeSleepGap(4_000),"manual restart cannot reuse a gap");
  // Simulate a phone that suspended shortly after launching an app. Elapsed
  // realtime sees the sleep, but uptime still makes the old launch look recent.
  wake.screenOff(5_000);
  check(!wake.hasSleepGap(5_250),"speculative screen-off refresh does not consume the timestamp");
  check(wake.shouldRestoreAfterGap(wake.takeSleepGap(25_000),false,true,true),
   "deep sleep drops a stale handoff even inside uptime launch grace");
  check(!wake.shouldRestoreAfterGap(false,true,true,true),
   "display-only churn during a live launch must not take over");
  check(wake.shouldRestoreAfterGap(false,true,true,false),
   "confirmed display gap still recovers an older handoff");
  check(!wake.shouldRestoreAfterGap(true,true,false,true),
   "no handoff is cleared for a normal wake");
  check(wake.lateUnlockDelay(30_000)==-1,"no extended check unless a locked cover is visible");
  wake.observeLockedCover(30_000);
  check(wake.lateUnlockDelay(35_000)==900,"rechecks beyond the short display retry window");
  wake.observeLockedCover(49_000);
  check(wake.lateUnlockDelay(54_750)==250&&wake.lateUnlockDelay(55_000)==-1,
   "repeated display callbacks do not extend the timeout");
  wake.clearedKeyguard();
  check(wake.lateUnlockDelay(55_001)==-1,"successful unlock stops the wait");
  wake.observeLockedCover(56_000);
  wake.screenOff(57_000);
  check(wake.lateUnlockDelay(57_001)==-1,"screen-off stops locked-cover retries");
  System.out.println("Direct Cover wake timing and safety checks passed");
 }
}
