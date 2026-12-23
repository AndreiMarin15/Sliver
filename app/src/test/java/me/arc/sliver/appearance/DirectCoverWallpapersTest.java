package me.arc.sliver.appearance;

public final class DirectCoverWallpapersTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  check(DirectCoverWallpapers.resolve(-1,false)==DirectCoverWallpapers.THEME);
  check(DirectCoverWallpapers.resolve(-1,true)==DirectCoverWallpapers.PHOTO);
  check(DirectCoverWallpapers.resolve(DirectCoverWallpapers.THEME,true)==DirectCoverWallpapers.THEME);
  check(DirectCoverWallpapers.resolve(DirectCoverWallpapers.PHOTO,false)==DirectCoverWallpapers.THEME);
  java.util.Set<String> names=new java.util.HashSet<>();
  for(int id=DirectCoverWallpapers.FIRST;id<=DirectCoverWallpapers.LAST;id++){
   check(DirectCoverWallpapers.art(id));
   check(DirectCoverWallpapers.resolve(id,true)==id);
   check(DirectCoverWallpapers.resolve(id,false)==id);
   check(names.add(DirectCoverWallpapers.name(id)));
  }
  check(!DirectCoverWallpapers.art(DirectCoverWallpapers.LAST+1));
  System.out.println("Wallpaper source compatibility and all nine stable catalogue IDs passed");
 }
}
