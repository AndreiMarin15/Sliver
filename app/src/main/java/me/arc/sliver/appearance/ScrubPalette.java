package me.arc.sliver.appearance;

/** Readable ink for the scrub canvas, including when a user adds a photo. */
public final class ScrubPalette {
 public final int base,ink,dim,accent,clock,field,artwork;
 public final boolean light,orbit;
 private ScrubPalette(int base,int ink,int dim,int accent,int clock,int field,boolean light,boolean orbit,int artwork){
  this.base=base;this.ink=ink;this.dim=dim;this.accent=accent;this.clock=clock;this.field=field;this.light=light;this.orbit=orbit;this.artwork=artwork;
 }
 public static ScrubPalette resolve(int surface,int raw,int finish,int opacity,boolean followCover){
  boolean light=SliverTheme.lightCover(surface,finish,opacity);
  int fill=SliverTheme.backdrop(surface,raw,finish,opacity);
  int base=(SliverTheme.wallpaperBlend(surface,finish)||SliverTheme.creamGradient(surface,finish))?SliverTheme.pastelBackground(surface):(light||followCover)&&fill>>>24!=0?fill|0xff000000:SliverTheme.background(surface);
  int ink=light?SliverTheme.coverInk(surface):0xffeef3fa;
  int dim=light?(DesignEditions.coverEdition(surface)?SliverTheme.mix(SliverTheme.coverInk(surface),base,26):surface==SliverTheme.CREAM_SURFACE?SliverTheme.CREAM_DIM:surface==SliverTheme.MAUVE_SURFACE?SliverTheme.MAUVE_DIM:surface==SliverTheme.PIXEL_SURFACE?0xff4e4878:0xff674557):0xffaebbd1;
  int accent=light?SliverTheme.coverAccent(raw,surface,finish,100):SliverTheme.readable(raw);
  int clock=SliverTheme.clockAccent(accent,surface,finish,light?100:0);
  int field=light?SliverTheme.mix(base,ink,6):SliverTheme.card(surface);
  return new ScrubPalette(base,ink,dim,accent,clock,field,light,surface==SliverTheme.ORBIT_SURFACE,
   followCover&&DesignEditions.coverEdition(surface)?DesignEditions.artwork(surface,finish,opacity):0);
 }
 public int railColor(boolean active,float emphasis){
  if(active)return orbit?0xffedf6ff:accent;
  return SliverTheme.mix(dim,accent,Math.round(emphasis*(orbit?24:38)));
 }
 int photoAlpha(int strength){
  // Bound photo mixing against the worst possible pixel, not the photo average.
  // This does not depend on cropping, background playback, or a recurring sampler.
  int extreme=light?0xff000000:0xffffffff;
  for(int alpha=Math.round(SliverTheme.opacity(strength)*1.07f);alpha>0;alpha--){
   int background=SliverTheme.blendOver((extreme&0x00ffffff)|(alpha<<24),base);
   if(SliverTheme.contrast(ink,background)>=4.6&&SliverTheme.contrast(dim,background)>=4.6
     &&SliverTheme.contrast(accent,background)>=4.6&&SliverTheme.contrast(clock,background)>=4.6)return alpha;
  }
  return 0;
 }
}
