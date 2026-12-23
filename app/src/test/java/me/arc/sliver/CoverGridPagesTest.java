package me.arc.sliver;

import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.GridHomeGesture;

public class CoverGridPagesTest {
 public static void main(String[] args){
  check(CoverGridPolicy.pageCount(0,4)==1,"empty stays on home");
  check(CoverGridPolicy.pageCount(8,4)==1&&CoverGridPolicy.pageCount(9,4)==2,"paginate only overflow");
  check(CoverGridPolicy.pageCount(7,3)==2,"small display still fits grid");
  check(CoverGridPolicy.pageTarget(0,-1,17,4)==-1,"no wrap at start");
  check(CoverGridPolicy.pageTarget(0,1,17,4)==8,"next page drop target");
  check(CoverGridPolicy.pageTarget(1,-1,17,4)==7,"previous page drop target");
  check(CoverGridPolicy.pageTarget(2,1,17,4)==-1&&CoverGridPolicy.pageTarget(0,0,17,4)==-1,"no illegal drop");
  check(CoverGridPolicy.pageFor(8,4)==1&&CoverGridPolicy.pageFor(7,4)==0,"follow moved tile");
  check(GridHomeGesture.page(-55,9,false,false)==1&&GridHomeGesture.page(51,11,false,false)==-1,"horizontal direction");
  check(GridHomeGesture.page(52,52,false,false)==0&&GridHomeGesture.page(-100,0,true,false)==0
   &&GridHomeGesture.page(-100,0,false,true)==0,"avoid diagonal, drawer, and widget interception");
 }
 private static void check(boolean b,String desc){if(!b)throw new AssertionError(desc);}
}
