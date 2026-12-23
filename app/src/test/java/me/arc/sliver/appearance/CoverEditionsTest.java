package me.arc.sliver.appearance;

import me.arc.sliver.clock.CoverClockStyle;

final class CoverEditionsTest {
 public static void main(String[] args){
  int first=DesignEditions.COVER_FIRST_PRESET;
  String[] names={"Rosewater Ribbon","Lilac Keepsake","Moonstone Satin"};
  int[] clocks={CoverClockStyle.SWEETHEART,CoverClockStyle.MOONBEAM,CoverClockStyle.SOLAR_SPLIT};
  if(SliverTheme.THEMES.length!=SliverTheme.THEME_ACCENT.length||
     SliverTheme.THEMES.length!=SliverTheme.THEME_SURFACE.length||
     SliverTheme.THEMES.length!=SliverTheme.THEME_COVER.length||
     SliverTheme.NAMES.length!=SliverTheme.COLORS.length+1)throw new AssertionError("table length");
  java.util.HashSet<Integer> existingArtwork=new java.util.HashSet<>();
  for(int i=0;i<names.length;i++){
   int p=first+i,s=SliverTheme.THEME_SURFACE[p],f=SliverTheme.THEME_COVER[p],n=SliverTheme.presetOpacity(p);
   if(!names[i].equals(SliverTheme.THEMES[p])||!SliverTheme.family(p).equals("Cover Editions")||
      CoverClockStyle.forTheme(p)!=clocks[i]||!DesignEditions.coverEdition(s))throw new AssertionError("preset "+i);
   int tint=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[p]];
   ScrubPalette direct=ScrubPalette.resolve(s,tint,f,n,true);
   ScrubPalette standalone=ScrubPalette.resolve(s,tint,f,n,false);
   if(direct.light!=(i<2)||direct.artwork==0||!existingArtwork.add(direct.artwork)||
     direct.artwork!=DesignEditions.artwork(s,f,n)||standalone.artwork!=0||
     DesignEditions.artwork(s,SliverTheme.PHOTO,100)!=0)throw new AssertionError("surface "+i);
   for(int color:new int[]{direct.ink,direct.dim,direct.accent,direct.clock}){
    if(SliverTheme.contrast(color,direct.base)<4.5)throw new AssertionError("contrast "+i);
   }
  }
  int cream=SliverTheme.CREAM_PRESET;
  if(!"Pink Cream Pixels".equals(SliverTheme.THEMES[cream])||SliverTheme.THEME_SURFACE[cream]!=SliverTheme.CREAM_SURFACE||
     SliverTheme.THEME_COVER[cream]!=0||CoverClockStyle.forTheme(cream)!=CoverClockStyle.POCKET_LCD)
   throw new AssertionError("original theme identifiers");
 }
}
