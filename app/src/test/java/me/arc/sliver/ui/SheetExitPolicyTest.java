package me.arc.sliver.ui;

final class SheetExitPolicyTest {
 public static void main(String[] args){
  check(SheetExitPolicy.target(-34,-1,54)==-88);
  check(SheetExitPolicy.target(34,1,28)==62);
  check(SheetExitPolicy.target(-12,1,64)==64);
  check(SheetExitPolicy.target(10,-1,54)==-54);
  check(SheetExitPolicy.duration(240,true)<SheetExitPolicy.duration(240,false));
  check(SheetExitPolicy.duration(10_000,false)==235);
 }
 private static void check(boolean pass){if(!pass)throw new AssertionError("Sheet exit direction or pacing");}
}
