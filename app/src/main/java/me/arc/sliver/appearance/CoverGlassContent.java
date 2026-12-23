package me.arc.sliver.appearance;

/** Local tints painted over the parent glass, never a second wallpaper or an opaque card. */
public final class CoverGlassContent {
 public enum Role { CARD, FIELD, CONTROL }
 private CoverGlassContent(){}
 public static int tint(int base,int ink,Role role){
  boolean light=CoverGlassBlend.light(base);
  // Use the panel's own color family, including themed pastels. The weaker wash
  // for cards lets the panel read as one surface; inputs/actions remain distinct.
  int weight=role==Role.CARD?(light?10:20):role==Role.FIELD?(light?14:25):(light?20:35);
  int alpha=role==Role.CARD?126:role==Role.FIELD?153:137;
  return CoverGlassBlend.argb(SliverTheme.mix(base,ink,weight),alpha);
 }
}
