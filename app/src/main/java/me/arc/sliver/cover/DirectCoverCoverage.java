package me.arc.sliver.cover;

/** Distinguish a missing lower slice from tiny decor offsets or unrelated window sizes. */
public final class DirectCoverCoverage {
 public static boolean clipped(int displayWide,int displayHigh,int windowWide,int windowHigh,int tolerance){
  return displayWide>0&&displayHigh>0&&windowWide>0&&windowHigh>0&&
   Math.abs((long)displayWide-windowWide)<=tolerance&&displayHigh-windowHigh>tolerance;
 }
 private DirectCoverCoverage(){}
}
