package me.arc.sliver.nowbar;

import me.arc.sliver.navigation.CoverDockPolicy;

import java.util.LinkedHashSet;

/** Compact on the left of the Flip cover, with local-only card dismissals. */
public final class CoverNowBar {
 public static final int LEFT_DP=14, WIDTH_DP=164, HEIGHT_DP=54, BOTTOM_DP=12, GAP_DP=4;
 private static final int DISMISS_LIMIT=24;
 public static int width(int viewport,int left,int right,int target){
  if(viewport<=0)return target;
  return Math.max(1,Math.min(target,Math.min(Math.round(viewport*.414f),viewport-left-right)));
 }
 public static int cutoutBottom(int windowHeight,int left,int right,int cutLeft,int cutRight,int cutTop,int cutBottom,int contentGap){
  if(windowHeight<=0||cutBottom<=windowHeight/2||cutTop>=windowHeight||
    !CoverDockPolicy.overlaps(left,right,cutLeft,cutRight))return 0;
  return Math.max(0,windowHeight-cutTop+contentGap);
 }
 public static int contentReserve(int bottom,int height,int gap,int currentInset){
  return Math.max(0,bottom+height+gap-currentInset);
 }
 public static final class Dismissed {
  private final LinkedHashSet<String> keys=new LinkedHashSet<>();
  public boolean has(String key){return keys.contains(key);}
  public void add(String key){
   if(key==null)return;
   keys.remove(key);keys.add(key);
   if(keys.size()>DISMISS_LIMIT)keys.remove(keys.iterator().next());
  }
 }
 private CoverNowBar(){}
}
