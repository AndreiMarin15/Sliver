package me.arc.sliver.cover;
public final class CoverSuspendGapTest {
 public static void main(String[] args){
  check(!CoverSuspendGap.confirmed(-1,-1,20,20));
  check(!CoverSuspendGap.confirmed(100,100,200,200));
  check(!CoverSuspendGap.confirmed(100,100,200,649));
  check(CoverSuspendGap.confirmed(100,100,200,650));
  check(CoverSuspendGap.confirmed(100,1000,140,10000));
  check(!CoverSuspendGap.confirmed(100,1000,99,10000));
 }
 private static void check(boolean value){if(!value)throw new AssertionError();}
}
