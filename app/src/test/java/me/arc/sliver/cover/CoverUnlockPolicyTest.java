package me.arc.sliver.cover;

final class CoverUnlockPolicyTest {
 static void check(boolean actual,boolean expected){if(actual!=expected)throw new AssertionError();}
 public static void main(String[] args){
  CoverUnlockPolicy p=new CoverUnlockPolicy();
  check(p.screenOff(100),true);
  check(p.screenOff(150),false);
  check(p.userPresent(5000),false); // Off-screen reset already submitted.
  check(p.wakeUnlocked(5100),false);
  check(p.screenOff(5200),true); // Fast, distinct second lock cycle.
  check(p.wakeUnlocked(5500),false);
  check(p.userPresent(5600),false);
  p.clear();
  check(p.userPresent(50000),true); // Process missed lock.
  check(p.wakeUnlocked(50100),false);
  p.clear();
  check(p.fallback(60000),true); // Cover host rebound in a fresh process.
  check(p.userPresent(60100),false);
  p.clear();
  check(p.screenOff(70000),true);
  check(p.screenOff(72000),true); // Wake event missing; don't suppress the next cycle.
  check(p.userPresent(73000),false);
 }
}
