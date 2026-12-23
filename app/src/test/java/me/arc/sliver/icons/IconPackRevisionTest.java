package me.arc.sliver.icons;

public final class IconPackRevisionTest {
 public static void main(String[] args){
  String p="me.arc.sliver.outline.duo";
  String original=IconPackRevision.stamp(p,8,123);
  if(IconPackRevision.changed(original,IconPackRevision.stamp(p,8,123)))throw new AssertionError("same install");
  if(!IconPackRevision.changed(original,IconPackRevision.stamp(p,9,123)))throw new AssertionError("new version");
  if(!IconPackRevision.changed(original,IconPackRevision.stamp(p,8,124)))throw new AssertionError("same-version reinstall");
  if(!IconPackRevision.changed(original,p+":unavailable"))throw new AssertionError("removed");
  if(!IconPackRevision.changed(original,""))throw new AssertionError("switch to phone");
  if(!IconPackRevision.watches(p,p)||IconPackRevision.watches(p,"unrelated")||IconPackRevision.watches("","")||IconPackRevision.watches(p,null))
   throw new AssertionError("watch only the selected pack");
 }
}
