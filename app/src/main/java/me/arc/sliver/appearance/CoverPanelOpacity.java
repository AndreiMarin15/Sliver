package me.arc.sliver.appearance;

/** The transparency value belongs to the panel surface, never to its content or outline. */
public final class CoverPanelOpacity {
 public static final String KEY="direct_cover_panel_transparency";
 public static final int MAX=65,DEFAULT=28;
 public static int clamp(int value){return Math.max(0,Math.min(MAX,value));}
 static int fill(int color,int transparency){
  return (color&0xffffff)|(Math.round(255f*(100-clamp(transparency))/100f)<<24);
 }
 private CoverPanelOpacity(){}
}
