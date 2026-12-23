package me.arc.sliver.cover;

public final class PreviewWakeChecksTest {
 private static final class Simulation implements PreviewWakeChecks.Scheduler,PreviewWakeChecks.Refresh {
  Runnable job; long time,due;
  int calls,redraws;
  boolean unlocked,visible;
  final PreviewWakeChecks checks=new PreviewWakeChecks(this,this);
  public void post(Runnable r,long delay){if(job!=null)throw new AssertionError("duplicate job");job=r;due=time+delay;}
  public void remove(Runnable r){if(job==r)job=null;}
  public void afterWake(boolean resync){
   calls++;
   if(visible!=unlocked||(unlocked&&resync)){visible=unlocked;redraws++;}
  }
  void until(long now){while(job!=null&&due<=now){time=due;Runnable r=job;job=null;r.run();}time=now;}
 }
 private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args){
  Simulation s=new Simulation();
  s.checks.start(false);s.until(499);
  check(!s.visible&&s.redraws==0,"waking while locked cannot show private text");
  s.unlocked=true;s.until(500);
  check(s.visible&&s.redraws==1,"late unlock shows existing preview");
  s.until(6000);check(s.calls==5&&s.job==null&&s.redraws==1,"finite retry, no duplicate widget draws");

  s=new Simulation();s.checks.start(false);s.until(120);
  s.unlocked=true;s.checks.start(true);s.until(620);
  check(s.visible&&s.redraws==2,"user-present resync publishes once after the first draw");
  s.checks.cancel();s.unlocked=false;s.until(9000);
  check(s.calls==2&&s.job==null,"screen-off cancels future checks");

  s=new Simulation();s.checks.start(true);s.until(6000);
  check(!s.visible&&s.redraws==0,"even user-present does not override a live lock");
  System.out.println("Preview wake checks passed");
 }
}
