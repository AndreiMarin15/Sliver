package me.arc.sliver.appearance;
public final class FrostBlurTest {
 public static void main(String[] args){
  int[] solid={0xff334455,0xff334455,0xff334455,0xff334455};FrostBlur.soften(solid,2,2);
  for(int pixel:solid)if(pixel!=0xff334455)throw new AssertionError("Solid color is retained");
  int[] contrast={0xff000000,0xffffffff,0xff000000};FrostBlur.soften(contrast,3,1);
  if(contrast[1]==0xffffffff||contrast[0]==0xff000000||contrast[0]!=contrast[2])throw new AssertionError("Frost diffuses sharp symmetric detail");
  if(CoverPanelOpacity.DEFAULT<=0)throw new AssertionError("Frost defaults on");
  System.out.println("Static wallpaper frost preserves solid colors and diffuses sharp details.");
 }
}
