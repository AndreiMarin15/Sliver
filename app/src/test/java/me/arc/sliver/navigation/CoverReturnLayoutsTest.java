package me.arc.sliver.navigation;

import me.arc.sliver.R;
import me.arc.sliver.clock.CoverClockStyle;

final class CoverReturnLayoutsTest {
 public static void main(String[] args){
  java.util.HashSet<Integer> ids=new java.util.HashSet<>();
  for(int i=0;i<CoverClockStyle.NAMES.length;i++){
   int normal=CoverClockStyle.layout(i), fresh=CoverReturnLayouts.fresh(normal);
   if(normal==fresh||!ids.add(normal)||!ids.add(fresh))throw new AssertionError("root identity "+i);
   if(CoverReturnLayouts.logical(fresh)!=normal||CoverReturnLayouts.logical(normal)!=normal)
    throw new AssertionError("clock mapping "+i);
  }
  if(CoverReturnLayouts.fresh(R.layout.cover_scroll)!=R.layout.cover_scroll)
   throw new AssertionError("inner layout changed");
 }
}
