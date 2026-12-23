package me.arc.sliver.appearance;

final class ScrubPaletteTest {
 private static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  for(int i=0;i<SliverTheme.THEMES.length;i++){
   int raw=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[i]], surface=SliverTheme.THEME_SURFACE[i];
   for(int finish:new int[]{0,1,2,3})for(boolean quick:new boolean[]{false,true}){
    ScrubPalette p=ScrubPalette.resolve(surface,raw,finish,88,quick);
    check(p.light==(SliverTheme.pastelSurface(surface)&&finish==2||SliverTheme.wallpaperBlend(surface,finish)||SliverTheme.creamGradient(surface,finish)));
    check(SliverTheme.contrast(p.ink,p.field)>=4.5);
    if(surface==SliverTheme.ORBIT_SURFACE){
     check(p.orbit&&p.railColor(true,1)==0xffedf6ff);
     check(SliverTheme.contrast(p.ink,0xff223043)>8);
     check(SliverTheme.contrast(p.railColor(false,0),0xff223043)>5);
    }else check(!p.orbit);
    check(SliverTheme.contrast(p.dim,p.field)>=4.5);
    for(int strength:new int[]{0,20,55,100}){
     int alpha=p.photoAlpha(strength);
     for(int color:new int[]{0,0xffffff}){
      int bg=SliverTheme.blendOver((alpha<<24)|color,p.base);
      for(int ink:new int[]{p.ink,p.dim,p.accent,p.clock})check(SliverTheme.contrast(ink,bg)>=4.5);
     }
    }
   }
  }
  System.out.println("Scrub contrast checked for all presets, both entry modes, and black/white photos.");
 }
}
