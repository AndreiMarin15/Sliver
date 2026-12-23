package me.arc.sliver.navigation;

/** Geometry of the rows that become visible above the preview heading on release. */
public final class ScrubLanding {
 public static final class Prefix {
  public final int first,crop,gap;
  Prefix(int first,int crop,int gap){this.first=first;this.crop=crop;this.gap=gap;}
 }
 public static Prefix prefix(int[] heights,int target,int offset){
  int first=Math.max(0,Math.min(target,heights.length)),remaining=Math.max(0,offset);
  while(first>0&&remaining>0){
   int size=Math.max(1,heights[--first]);
   if(size>remaining)return new Prefix(first,size-remaining,0);
   remaining-=size;
  }
  return new Prefix(first,0,remaining);
 }
 public static int offset(int previewTop,int defaultTop,int height,int minVisibleBelow){
  return Math.max(0,Math.min(previewTop>=0?previewTop:defaultTop,Math.max(0,height-minVisibleBelow)));
 }
 public static int tail(int height,int offset,int[] heights,int selected){
  int used=Math.max(0,offset);
  for(int i=Math.max(0,selected);i<heights.length&&used<height;i++)used+=Math.max(1,heights[i]);
  return Math.max(0,height-used);
 }
 public static boolean matches(int actualTop,int expected,int tolerance){
  return Math.abs((long)actualTop-expected)<=tolerance;
 }
 private ScrubLanding(){}
}
