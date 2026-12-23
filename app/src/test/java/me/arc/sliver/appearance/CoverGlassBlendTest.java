package me.arc.sliver.appearance;

final class CoverGlassBlendTest {
 public static void main(String[] args){
  check(CoverGlassBlend.veil(0)==255&&CoverGlassBlend.blur(0)==0);
  check(CoverGlassBlend.fallback(0)==255&&CoverGlassBlend.visibleBackdrop(0)==0);
  int normal=CoverPanelOpacity.DEFAULT;
  float middle=CoverGlassBlend.visibleBackdrop(normal);
  check(middle>.14f&&middle<.22f);
  for(int n=1;n<=65;n++){
   check(CoverGlassBlend.visibleBackdrop(n)>CoverGlassBlend.visibleBackdrop(n-1));
   check(CoverGlassBlend.fallback(n)<CoverGlassBlend.fallback(n-1));
  }
  check(CoverGlassBlend.visibleBackdrop(65)>CoverGlassBlend.visibleBackdrop(normal));
  check(CoverGlassBlend.fallback(normal)>180&&CoverGlassBlend.fallback(normal)<210);
  check(CoverGlassBlend.visibleBackdrop(65)>.38f);
  check(CoverGlassBlend.smoke(0xff101012,0xfff0f0f0)!=0xff101012);
  check((CoverGlassBlend.argb(0xff112233,119)>>>24)==119);
  check(CoverGlassBlend.veil(100)==CoverGlassBlend.veil(65));
  for(int id:new int[]{SliverTheme.CREAM_SURFACE,SliverTheme.STRAWBERRY_SURFACE,SliverTheme.ROSE_RIBBON_SURFACE,SliverTheme.PIXEL_SURFACE,SliverTheme.MAUVE_SURFACE,DesignEditions.ROSEWATER,DesignEditions.LILAC_KEEPSAKE,41}){
   ScrubPalette palette=ScrubPalette.resolve(id,SliverTheme.SILVER,2,100,true);
   check(palette.light&&CoverGlassBlend.light(palette.base));
   int smoke=CoverGlassBlend.smoke(palette.base,palette.ink);
   check(CoverGlassBlend.veil(65,palette.base,palette.ink)<245);
   check(CoverGlassBlend.veil(20,palette.base,palette.ink)>CoverGlassBlend.veil(60,palette.base,palette.ink));
   int fallback=SliverTheme.blendOver(CoverGlassBlend.argb(smoke,CoverGlassBlend.fallback(65,palette.base,palette.ink)),0xff000000);
   int softenedBlack=SliverTheme.blendOver(CoverGlassBlend.argb(0xff4a4a4a,CoverGlassBlend.blur(65)),0xff000000);
   int glass=SliverTheme.blendOver(CoverGlassBlend.argb(smoke,CoverGlassBlend.veil(65,palette.base,palette.ink)),softenedBlack);
   check(SliverTheme.contrast(palette.ink,fallback)>=4.5&&SliverTheme.contrast(palette.ink,glass)>=4.5);
  }
 }
 private static void check(boolean pass){if(!pass)throw new AssertionError("Glass alpha policy");}
}
