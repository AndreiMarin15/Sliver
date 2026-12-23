package me.arc.sliver.appearance;

import me.arc.sliver.clock.CoverClockStyle;

final class DesignEditionsTest {
 public static void main(String[] args){
  int[] clocks={CoverClockStyle.LETTERPRESS,CoverClockStyle.ANALOG,CoverClockStyle.TERMINAL,CoverClockStyle.BIG_DATE};
  java.util.HashSet<Integer> artwork=new java.util.HashSet<>();
  String[] names={"Broadsheet","Field Notes","Blueprint","After Hours"};
  for(int i=0;i<4;i++){
   int preset=DesignEditions.FIRST_PRESET+i;
   if(!names[i].equals(SliverTheme.THEMES[preset])||!SliverTheme.family(preset).equals("Design Editions")
     ||CoverClockStyle.forTheme(preset)!=clocks[i]||DesignEditions.caption(preset).isEmpty())throw new AssertionError("preset "+i);
   int surface=SliverTheme.THEME_SURFACE[preset];
   int tint=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[preset]];
   int art=DesignEditions.artwork(surface,2,100);
   if(art==0||!artwork.add(art)||DesignEditions.artwork(surface,0,100)!=0||DesignEditions.artwork(surface,3,100)!=0)
    throw new AssertionError("art "+i);
   if(SliverTheme.pixelArt(surface,2,100))throw new AssertionError("pixel art "+i);
   int ink=SliverTheme.coverAccent(tint,surface,2,100);
   int background=SliverTheme.backdrop(surface,tint,2,100);
   if(SliverTheme.contrast(ink,background)<4.5)throw new AssertionError("contrast "+i);
  }
 }
}
