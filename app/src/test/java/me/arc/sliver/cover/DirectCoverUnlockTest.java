package me.arc.sliver.cover;
public final class DirectCoverUnlockTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args) {
  DirectCoverUnlock guard=new DirectCoverUnlock();
  check(guard.ready(10,1000)==0&&guard.takeProbe()<0);
  guard.locked();
  check(guard.ready(200,5000)==100);
  guard.present(250);
  check(guard.ready(250,5050)==50); // Broadcast after readiness must not extend the delay.
  check(guard.ready(400,5200)==0&&guard.takeProbe()==4680);
  check(guard.ready(401,5201)==0&&guard.takeProbe()<0);
  guard.present(1000);
  check(guard.ready(3400,10000)==0&&guard.takeProbe()<0);
  guard.present(4000);
  check(guard.ready(4001,11001)==100);
  guard.clear();
  check(guard.ready(4100,11100)==0&&guard.takeProbe()<0);
 }
}
