package me.arc.sliver.favorites;

import java.util.Set;

/** An explicit, local opt-in list. It does not infer support from launch history. */
public final class CoverAllowlist {
 public static final String DIRECT_ALL="direct_cover_show_all_apps";
 public static final String ENABLED="cover_apps_only";
 public static final String PACKAGES="cover_allowed_packages";
 private CoverAllowlist(){}
 public static boolean allows(boolean enabled,Set<String> selected,String pkg){
  return !enabled||selected.contains(pkg);
 }
 public static boolean visible(boolean enabled,Set<String> selected,Set<String> hidden,String pkg,boolean pinned){
  return enabled?allows(true,selected,pkg):pinned||!hidden.contains(pkg);
 }
}
