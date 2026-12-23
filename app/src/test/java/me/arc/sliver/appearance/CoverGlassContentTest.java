package me.arc.sliver.appearance;

final class CoverGlassContentTest {
 public static void main(String[] args){
  for(int theme:new int[]{0,SliverTheme.CREAM_SURFACE,SliverTheme.STRAWBERRY_SURFACE,
    SliverTheme.ROSE_RIBBON_SURFACE,SliverTheme.PIXEL_SURFACE,SliverTheme.MAUVE_SURFACE,
    DesignEditions.ROSEWATER,DesignEditions.LILAC_KEEPSAKE,41}){
   ScrubPalette p=ScrubPalette.resolve(theme,SliverTheme.SILVER,2,100,true);
   for(int strength:new int[]{0,5,28,65}){
    for(int backdrop:new int[]{0xff000000,0xffffffff,0xff434c62,0xffffdbe9}){
     int softened=SliverTheme.blendOver(CoverGlassBlend.argb(0xff4a4a4a,CoverGlassBlend.blur(strength)),backdrop);
     int glass=SliverTheme.blendOver(CoverGlassBlend.argb(CoverGlassBlend.smoke(p.base,p.ink),
       CoverGlassBlend.veil(strength,p.base,p.ink)),softened);
     int card=layer(p,glass,CoverGlassContent.Role.CARD);
     int field=layer(p,card,CoverGlassContent.Role.FIELD);
     int action=layer(p,card,CoverGlassContent.Role.CONTROL);
     if(strength<=28||p.light){
      check(SliverTheme.contrast(p.ink,card)>=4.5,"card text",theme,strength);
      check(SliverTheme.contrast(p.ink,field)>=4.5,"nested input text",theme,strength);
      check(SliverTheme.contrast(p.ink,action)>=4.5,"nested action text",theme,strength);
     }
     if(strength==5)check(card!=glass&&field!=card&&action!=card,"surface hierarchy",theme,strength);
    }
   }
  }
  ScrubPalette dark=ScrubPalette.resolve(0,SliverTheme.SILVER,2,100,true);
  for(CoverGlassContent.Role role:CoverGlassContent.Role.values()){
   int foreground=CoverGlassContent.tint(dark.base,dark.ink,role);
   check(foreground>>>24<175,"not an opaque slab",0,5);
   check(layer(dark,0xff121212,role)!=layer(dark,0xff3f3f3f,role),"lets material through",0,5);
  }
 }
 private static int layer(ScrubPalette p,int backdrop,CoverGlassContent.Role role){
  return SliverTheme.blendOver(CoverGlassContent.tint(p.base,p.ink,role),backdrop);
 }
 private static void check(boolean pass,String name,int theme,int strength){
  if(!pass)throw new AssertionError(name+" theme="+theme+" frost="+strength);
 }
}
