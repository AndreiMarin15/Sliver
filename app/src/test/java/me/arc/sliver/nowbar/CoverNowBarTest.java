package me.arc.sliver.nowbar;
public final class CoverNowBarTest {
 private static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  // Screenshot-scaled Flip: stock pill starts around x=33, its right edge near x=422.
  int width=CoverNowBar.width(948,33,28,389);
  check(width==389);
  check(CoverNowBar.cutoutBottom(1048,33,422,463,945,842,1048,7)==0);
  check(CoverNowBar.cutoutBottom(1048,33,422,410,945,842,1048,7)==213);
  check(CoverNowBar.cutoutBottom(1048,33,422,410,945,0,106,7)==0);
  check(CoverNowBar.width(640,33,24,389)==265);
  check(CoverNowBar.contentReserve(43,128,10,0)==181);
  check(CoverNowBar.contentReserve(43,128,10,210)==0);
  CoverNowBar.Dismissed dismissed=new CoverNowBar.Dismissed();
  dismissed.add("media:old-track");check(dismissed.has("media:old-track"));
  check(!dismissed.has("media:next-track")&&!dismissed.has("live:old-track"));
  for(int i=0;i<24;i++)dismissed.add("live:"+i);
  check(!dismissed.has("media:old-track")&&dismissed.has("live:23"));
 }
}
