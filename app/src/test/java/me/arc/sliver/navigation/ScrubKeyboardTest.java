package me.arc.sliver.navigation;

public final class ScrubKeyboardTest {
 public static void main(String[] args){
  eq(-1,ScrubKeyboard.destination(0,-1,1));
  eq(0,ScrubKeyboard.destination(4,-1,1));
  eq(3,ScrubKeyboard.destination(4,-1,-1));
  eq(-1,ScrubKeyboard.destination(4,0,-1));
  eq(-1,ScrubKeyboard.destination(4,3,1));
  eq(1,ScrubKeyboard.destination(4,0,1));
  eq(2,ScrubKeyboard.destination(4,3,-1));
 }
 private static void eq(int wanted,int actual){if(actual!=wanted)throw new AssertionError(actual+" != "+wanted);}
}
