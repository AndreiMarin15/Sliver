package me.arc.sliver.settings;

final class FirstRunGateTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  check(FirstRunGate.shouldOffer(false,false,100,100));
  check(!FirstRunGate.shouldOffer(false,false,100,200));
  check(!FirstRunGate.shouldOffer(true,false,100,100));
  check(!FirstRunGate.shouldOffer(false,true,100,100));
  check(!FirstRunGate.shouldOffer(false,false,0,0));
  check(!FirstRunGate.shouldOffer(false,false,200,100));
  System.out.println("Fresh install, upgrade, completion, and existing preference gates passed.");
 }
}
