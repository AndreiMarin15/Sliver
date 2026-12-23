package me.arc.sliver.navigation;
final class GridDrawerStateTest {
 public static void main(String[] args){
  check(GridDrawerState.resolve(false,true,false)==GridDrawerState.LOADING);
  check(GridDrawerState.resolve(false,false,false)==GridDrawerState.EMPTY);
  check(GridDrawerState.resolve(false,false,true)==GridDrawerState.ERROR);
  check(GridDrawerState.resolve(true,true,false)==GridDrawerState.READY);
  check(GridDrawerState.resolve(true,false,true)==GridDrawerState.READY);
  check(GridDrawerState.copy(GridDrawerState.ERROR).contains("retry"));
 }
 private static void check(boolean ok){if(!ok)throw new AssertionError("Grid drawer state");}
}
