package me.arc.sliver;

import me.arc.sliver.nowbar.CoverBottomSlot;
public final class CoverBottomSlotTest {
 private static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] a){
  check(CoverBottomSlot.mode(-1,true,true)==CoverBottomSlot.NOW);
  check(CoverBottomSlot.mode(-1,false,true)==CoverBottomSlot.SHORTCUTS);
  check(CoverBottomSlot.mode(-1,false,false)==CoverBottomSlot.NONE);
  check(CoverBottomSlot.mode(CoverBottomSlot.NONE,true,true)==CoverBottomSlot.NONE);
  check(CoverBottomSlot.mode(CoverBottomSlot.SHORTCUTS,true,true)==CoverBottomSlot.SHORTCUTS);
  check(CoverBottomSlot.step(0,-1,3)==2&&CoverBottomSlot.step(2,1,3)==0);
  check(CoverBottomSlot.step(0,1,0)==0);
  check(SliverLiveActivity.timedActivity("com.sec.android.app.clockpackage","timer running",true,true).equals("Timer running"));
  check(SliverLiveActivity.timedActivity("com.google.android.deskclock","stopwatch",true,true).equals("Stopwatch running"));
  check(SliverLiveActivity.timedActivity("com.google.android.deskclock","timer reminder",false,true).isEmpty());
  check(SliverLiveActivity.timedActivity("unrelated.app","timer running",true,true).isEmpty());
  check(SliverLiveActivity.timedActivity("com.sec.android.app.voicenote","recording",true,true).equals("Recording"));
  check(SliverLiveActivity.timedActivity("com.sec.android.app.shealth","workout paused",true,false).isEmpty());
 }
}
