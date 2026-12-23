package me.arc.sliver.appearance;

/** A continuous source-over mix, with a legibility floor for light themes on dark photos. */
public final class CoverGlassBlend {
 private CoverGlassBlend(){}
 static int veil(int strength){return scaled(strength,79);}
 static int veil(int strength,int base,int ink){
  if(!light(base))return veil(strength);
  int softenedBlack=SliverTheme.blendOver(argb(0xff4a4a4a,blur(CoverPanelOpacity.MAX)),0xff000000);
  return scaled(strength,readableFloor(smoke(base,ink),ink,softenedBlack,150));
 }
 static int blur(int strength){
  int frost=CoverPanelOpacity.clamp(strength);
  return frost==0?0:123-Math.round(21f*frost/CoverPanelOpacity.MAX);
 }
 static int fallback(int strength){return scaled(strength,97);}
 static int fallback(int strength,int base,int ink){
  return light(base)?scaled(strength,readableFloor(smoke(base,ink),ink,0xff000000,168)):fallback(strength);
 }
 private static int scaled(int strength,int atMax){
  return 255-Math.round((255-atMax)*(float)CoverPanelOpacity.clamp(strength)/CoverPanelOpacity.MAX);
 }
 private static int readableFloor(int smoke,int ink,int behind,int floor){
  int low=floor,high=255;
  while(low<high){
   int middle=(low+high)>>>1;
   if(SliverTheme.contrast(ink,SliverTheme.blendOver(argb(smoke,middle),behind))>=4.6)high=middle;
   else low=middle+1;
  }
  return low;
 }
 static boolean light(int base){return (base>>16&255)+(base>>8&255)+(base&255)>390;}
 static int smoke(int base,int ink){return SliverTheme.mix(base,ink,light(base)?4:10);}
 public static int argb(int color,int alpha){return (color&0xffffff)|(alpha<<24);}
 static float visibleBackdrop(int strength){return (255-veil(strength))*(255-blur(strength))/(255f*255f);}
}
