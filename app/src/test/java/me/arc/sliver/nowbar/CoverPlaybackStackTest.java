package me.arc.sliver.nowbar;
public final class CoverPlaybackStackTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  int video=CoverPlaybackStack.rank(false,true,true,true,false,true);
  int spotify=CoverPlaybackStack.rank(true,false,false,true,true,true);
  check(spotify==2&&video==1);
  check(CoverPlaybackStack.rank(false,true,true,false,true,true)==1);
  check(CoverPlaybackStack.rank(false,true,true,false,false,true)==0);
  check(CoverPlaybackStack.rank(false,true,false,true,true,true)==0);
  check(CoverPlaybackStack.rank(false,false,true,true,true,true)==0);
  check(CoverPlaybackStack.rank(false,true,true,true,true,false)==0);
  check(CoverBottomSlot.step(0,1,2)==1&&CoverBottomSlot.step(1,-1,2)==0);
  check(CoverNowBar.BOTTOM_DP==12);
 }
}
