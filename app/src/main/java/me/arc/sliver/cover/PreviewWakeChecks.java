package me.arc.sliver.cover;

/** A short wake-only retry window, not a background poll. */
public final class PreviewWakeChecks implements Runnable {
 public interface Scheduler {
  void post(Runnable check,long delay);
  void remove(Runnable check);
 }
 public interface Refresh { void afterWake(boolean resync); }
 private static final int[] RETRY={150,500,1100,2400,5000};
 private final Scheduler scheduler;
 private final Refresh refresh;
 private int next;
 private boolean armed,resync;

 public PreviewWakeChecks(Scheduler scheduler,Refresh refresh){this.scheduler=scheduler;this.refresh=refresh;}
 public void start(boolean userPresent){
  cancel();
  armed=true;resync=userPresent;
  scheduler.post(this,RETRY[0]);
 }
 public void cancel(){
  armed=false;scheduler.remove(this);next=0;resync=false;
 }
 @Override public void run(){
  if(!armed)return;
  refresh.afterWake(resync&&next==1);
  if(!armed)return;
  int current=next++;
  if(next>=RETRY.length){armed=false;return;}
  scheduler.post(this,RETRY[next]-RETRY[current]);
 }
}
