package me.arc.sliver.icons;

public final class IconOpticsTest {
 private static void check(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] ignored){
  int[] hidden=new int[100];
  hidden[0]=0x17000000;
  check(IconOptics.bounds(hidden,10,10)==null);
  int[] outline=new int[100],tile=new int[100];
  for(int y=1;y<9;y++)for(int x=2;x<8;x++){
   tile[y*10+x]=-1;
   if(y==1||y==8||x==2||x==7)outline[y*10+x]=-1;
  }
  IconOptics.Bounds thin=IconOptics.bounds(outline,10,10),block=IconOptics.bounds(tile,10,10);
  check(thin.left==2&&thin.top==1&&thin.right==8&&thin.bottom==9&&thin.longest()==8);
  check(block.fill==1f&&thin.fill<block.fill&&IconOptics.span(thin,128)>IconOptics.span(block,128));
  int pixel=IconOptics.pixelSpan(thin,80);
  check(pixel%thin.longest()==0&&pixel<=78);
  IconOptics.Bounds nearlySquare=new IconOptics.Bounds(0,0,38,37,.5f);
  check(IconOptics.pixelSpan(nearlySquare,68)==38);
  System.out.println("Icon optics geometry passed: alpha bounds, outline vs tile, integer pixel scaling.");
 }
}
