package me.arc.sliver.appearance;

import me.arc.sliver.clock.CoverClockStyle;
import java.util.ArrayList;
import java.util.HashSet;
final class PhoneEditionsTest {
 public static void main(String[] args){
  check(PhoneEditions.preset(37)==-1&&PhoneEditions.preset(42)==-1);
  HashSet<Integer> art=new HashSet<>(),clocks=new HashSet<>();
  ArrayList<ThemeLibrary.Recipe> recipes=new ArrayList<>();
  for(int i=0;i<4;i++){
   int p=PhoneEditions.FIRST_PRESET+i,s=SliverTheme.THEME_SURFACE[p],c=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[p]],f=SliverTheme.THEME_COVER[p];
   check(PhoneEditions.preset(p)==i&&PhoneEditions.surface(s)==i&&PhoneEditions.icon(PhoneEditions.IDS[i])==i);
   check(SliverTheme.family(p).equals("Phone Editions"));
   ScrubPalette palette=ScrubPalette.resolve(s,c,f,100,true);
   check(palette.artwork!=0&&art.add(palette.artwork));
   check(DesignEditions.artwork(s,SliverTheme.PHOTO,100)==0);
   check(SliverTheme.contrast(palette.ink,palette.base)>=4.5&&SliverTheme.contrast(palette.accent,palette.base)>=4.5);
   check(clocks.add(CoverClockStyle.forTheme(p)));
   check(ThemeLibrary.save(recipes,new ThemeLibrary.Recipe(SliverTheme.THEMES[p],c,s,f,100,true,
    CoverClockStyle.forTheme(p),PhoneEditions.IDS[i],PhoneEditions.FONTS[i],PhoneEditions.FROST[i])));
  }
  ArrayList<ThemeLibrary.Recipe> restored=ThemeLibrary.read(ThemeLibrary.write(recipes));
  check(restored.size()==4);
  for(int i=0;i<4;i++){
   ThemeLibrary.Recipe r=restored.get(i);
   check(PhoneEditions.icon(r.iconPack)==i&&r.font==PhoneEditions.FONTS[i]&&r.frost==PhoneEditions.FROST[i]);
  }
  check(ThemeLibrary.read("Old|1|2|0|100|0|1").get(0).iconPack==null);
 }
 private static void check(boolean pass){if(!pass)throw new AssertionError("Phone Editions");}
}
