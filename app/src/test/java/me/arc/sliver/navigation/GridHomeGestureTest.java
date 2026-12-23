package me.arc.sliver.navigation;

import java.util.ArrayList;
import java.util.Arrays;
final class GridHomeGestureTest {
 public static void main(String[] args){
  int top=GridHomeGesture.drawerEdges(true,false,true,false);
  int bottom=GridHomeGesture.drawerEdges(true,true,false,false);
  int middle=GridHomeGesture.drawerEdges(true,true,true,false);
  int shortGrid=GridHomeGesture.drawerEdges(true,false,false,false);
  check(GridHomeGesture.canDismiss(top,92)&&!GridHomeGesture.canDismiss(top,-92));
  check(!GridHomeGesture.canDismiss(bottom,92)&&GridHomeGesture.canDismiss(bottom,-92));
  check(!GridHomeGesture.canDismiss(middle,92)&&!GridHomeGesture.canDismiss(middle,-92));
  check(GridHomeGesture.canDismiss(shortGrid,92)&&GridHomeGesture.canDismiss(shortGrid,-92));
  check(GridHomeGesture.drawerEdges(true,false,false,true)==0);
  check(GridHomeGesture.drawerEdges(false,false,false,false)==0);
  check(GridHomeGesture.keepOutsideTap(2,2,8,1,true));
  check(!GridHomeGesture.keepOutsideTap(5,8,8,1,true)); // Drag does not become a tap.
  check(!GridHomeGesture.keepOutsideTap(0,0,8,2,true));
  check(!GridHomeGesture.keepOutsideTap(0,0,8,1,false));
  check(GridHomeGesture.action(5,-95,false,false,false,false,top)==GridHomeGesture.APPS);
  check(GridHomeGesture.action(5,95,false,false,false,false,top)==GridHomeGesture.ALERTS);
  check(GridHomeGesture.action(5,-95,true,false,false,false,bottom)==GridHomeGesture.HOME);
  check(GridHomeGesture.action(5,-95,true,false,false,false,top)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(5,95,true,false,false,false,bottom)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(5,-95,true,false,false,false,middle)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(5,95,true,true,false,false,top)==GridHomeGesture.HOME);
  check(GridHomeGesture.action(5,95,true,false,false,true,top)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(5,-95,false,false,true,false,top)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(45,48,false,false,false,false,top)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(5,35,false,false,false,false,top)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(1,85,false,true,false,false,top)==GridHomeGesture.NONE);
  check(GridHomeGesture.action(1,-85,false,true,false,false,top)==GridHomeGesture.APPS);
  check(GridHomeGesture.assign(GridHomeGesture.APPS,GridHomeGesture.SEARCH,GridHomeGesture.ALERTS,false)==GridHomeGesture.SEARCH);
  check(GridHomeGesture.assign(GridHomeGesture.APPS,GridHomeGesture.SEARCH,GridHomeGesture.ALERTS,true)==GridHomeGesture.APPS);
  check(GridHomeGesture.assign(GridHomeGesture.ALERTS,GridHomeGesture.APPS,GridHomeGesture.NONE,false)==GridHomeGesture.NONE);
  ArrayList<String> grid=new ArrayList<>(Arrays.asList("a","b","c"));
  check(CoverGridPolicy.reorder(grid,"a","c"));
  check(grid.equals(Arrays.asList("b","c","a")));
  check(!CoverGridPolicy.reorder(grid,"c","missing"));
  check(CoverGridPolicy.orderedPins(Arrays.asList("a","b","new"),"removed\nb\na").equals(Arrays.asList("b","a","new")));
 }
 private static void check(boolean ok){if(!ok)throw new AssertionError("Grid gesture or drag rule");}
}
