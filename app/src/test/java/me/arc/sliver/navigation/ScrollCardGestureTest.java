package me.arc.sliver.navigation;
final class ScrollCardGestureTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(ScrollCardGesture.step(0,0,18)==0);
  check(ScrollCardGesture.step(17,0,18)==0);
  check(ScrollCardGesture.step(-40,8,18)==1);
  check(ScrollCardGesture.step(40,8,18)==-1);
  check(ScrollCardGesture.step(30,28,18)==0);
  check(ScrollCardGesture.step(-5000,0,18)==1);
  check(ScrollCardGesture.step(Float.NaN,0,18)==0);
  check(ScrollCardGesture.preview(-24,2,18)>0);
  check(ScrollCardGesture.preview(24,2,18)<0);
  check(ScrollCardGesture.preview(24,26,18)==0);
  check(ScrollCardGesture.position(3,5,.5f)==.875f);
  check(ScrollCardGesture.position(0,5,-1f)==0f);
  check(ScrollCardGesture.position(4,5,1f)==1f);
  check(ScrollCardGesture.position(0,1,1f)==0f);
 }
}
