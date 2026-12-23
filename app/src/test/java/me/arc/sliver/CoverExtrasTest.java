package me.arc.sliver;

import me.arc.sliver.appearance.WallpaperHalo;

import java.util.Arrays;
import java.util.List;

final class CoverExtrasTest {
 static void ok(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  List<String> valid=Arrays.asList("a","c");
  ok("c".equals(CoverExtras.previous(Arrays.asList("a","a","b","c"),valid)));
  ok(CoverExtras.previous(Arrays.asList("b","a"),valid)==null);
  ok("a".equals(CoverExtras.previous(Arrays.asList("c","a"),valid)));
  ok(CoverExtras.shufflePool(Arrays.asList("a","c","c","b"),valid,"c").equals(Arrays.asList("a")));
  ok(CoverExtras.shufflePool(Arrays.asList("b","c"),valid,"c").equals(Arrays.asList("c")));
  ok(CoverExtras.shufflePool(Arrays.asList("b"),valid,"b").isEmpty());
  ok(CoverExtras.tool(-1)==CoverExtras.OFF&&CoverExtras.tool(3)==CoverExtras.OFF);
  ok(CoverExtras.tool(1)==CoverExtras.SWITCH&&CoverExtras.tool(2)==CoverExtras.SHUFFLE);
  ok(WallpaperHalo.design(-1)==0&&WallpaperHalo.design(84)==0);
  ok(WallpaperHalo.art(true,1)!=WallpaperHalo.art(false,1));
  ok(WallpaperHalo.art(false,1)!=WallpaperHalo.art(false,2));
 }
}
