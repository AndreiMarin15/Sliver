package me.arc.sliver;

import me.arc.sliver.favorites.CoverFavoriteActions;
import me.arc.sliver.favorites.FavoriteRecovery;

import java.util.LinkedHashSet;
import java.util.Set;

/** Inner layout state is never written to widget or Direct Cover preferences. */
public final class InnerHomePrefs {
 public static final String PINS="inner_home_pins",CLOCK="inner_home_clock",NAMES="inner_home_names",
  WALLPAPER="inner_home_wallpaper",SHARED_ICONS="inner_home_shared_icons",
  AGENDA="inner_home_agenda",INLINE="inner_home_inline_alerts",EDITION="inner_home_follow_edition";
 private InnerHomePrefs(){}
 static Set<String> pins(String raw){return new LinkedHashSet<>(CoverFavoriteActions.read(raw));}
 static boolean mainDisplay(int id){return id==0;}
 static String merge(String inner,String cover){
  Set<String> result=pins(inner);
  Set<String> packages=new LinkedHashSet<>();
  for(String key:result)packages.add(FavoriteRecovery.packageName(key));
  for(String key:pins(cover)){
   String pkg=FavoriteRecovery.packageName(key);
   if(!pkg.isEmpty()&&packages.add(pkg))result.add(key);
  }
  return String.join("\n",result);
 }
}
