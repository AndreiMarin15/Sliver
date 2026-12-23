package me.arc.sliver.navigation;

/** Gesture intent depends on the foreground page and whether the touched content can scroll. */
public final class GridHomeGesture {
 public static final int NONE=0,APPS=1,ALERTS=2,HOME=3,SEARCH=4;
 public static final String UP="direct_cover_grid_swipe_up",DOWN="direct_cover_grid_swipe_down";
 static final int TOP=1,BOTTOM=2;
 public static int drawerEdges(boolean onDrawer,boolean canScrollUp,boolean canScrollDown,boolean flinging){
  if(!onDrawer||flinging)return 0;
  return (canScrollUp?0:TOP)|(canScrollDown?0:BOTTOM);
 }
 public static boolean canDismiss(int edges,float dy){
  return dy>0?(edges&TOP)!=0:dy<0&&(edges&BOTTOM)!=0;
 }
 public static boolean keepOutsideTap(float dx,float dy,int slop,int fingers,boolean outside){
  return outside&&fingers==1&&dx*dx+dy*dy<=slop*slop;
 }
 public static int assign(int gesture,int up,int down,boolean editing){
  if(editing||gesture==HOME||gesture==NONE)return gesture;
  if(gesture==APPS)return up==SEARCH?SEARCH:APPS;
  return down==SEARCH?SEARCH:down==NONE?NONE:ALERTS;
 }
 public static int action(float dx,float dy,boolean drawer,boolean editing,boolean widget,boolean scrolls,int drawerEdges){
  if(widget||scrolls||Math.abs(dy)<43f||Math.abs(dy)<Math.abs(dx)*1.35f)return NONE;
  if(drawer)return canDismiss(drawerEdges,dy)?HOME:NONE;
  if(editing&&dy>=0)return NONE;
  return dy<0?APPS:ALERTS;
 }
 public static int page(float dx,float dy,boolean drawer,boolean widget){
  if(drawer||widget||Math.abs(dx)<46f||Math.abs(dx)<Math.abs(dy)*1.45f)return 0;
  return dx<0?1:-1;
 }
 private GridHomeGesture(){}
}
