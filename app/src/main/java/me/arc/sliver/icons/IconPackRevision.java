package me.arc.sliver.icons;

/** Tracks pack identity even when the new APK keeps its package name and drawable IDs. */
public final class IconPackRevision {
 private IconPackRevision(){}
 static String stamp(String pkg,long version,long updated){
  return pkg+":"+version+":"+updated;
 }
 public static boolean watches(String active,String changed){
  return changed!=null&&!changed.isEmpty()&&changed.equals(active);
 }
 public static boolean changed(String current,String rendered){
  return !current.equals(rendered);
 }
}
