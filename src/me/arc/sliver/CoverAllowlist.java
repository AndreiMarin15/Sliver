package me.arc.sliver;

import java.util.Set;

/** An explicit, local opt-in list. It does not infer support from launch history. */
final class CoverAllowlist {
 static final String DIRECT_ALL="direct_cover_show_all_apps";
 static final String ENABLED="cover_apps_only";
 static final String PACKAGES="cover_allowed_packages";
 private CoverAllowlist(){}
 static boolean allows(boolean enabled,Set<String> selected,String pkg){
  return !enabled||selected.contains(pkg);
 }
 static boolean visible(boolean enabled,Set<String> selected,Set<String> hidden,String pkg,boolean pinned){
  return enabled?allows(true,selected,pkg):pinned||!hidden.contains(pkg);
 }
}
