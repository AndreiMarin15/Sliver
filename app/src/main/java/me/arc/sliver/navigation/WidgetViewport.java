package me.arc.sliver.navigation;

public final class WidgetViewport {
 private WidgetViewport(){}
 public static final int STANDARD_ROW=45, COMPACT_ROW=38;
 public static int continuousAppRowHeight(int baseHeight,boolean cover,boolean roomy){
  return baseHeight+(cover&&roomy?14:0);
 }
 public static int favoriteRowHeight(int widgetHeight,int favorites,boolean clock,boolean compact,boolean agenda) {
  if(compact)return COMPACT_ROW;
  if(favorites<=0)return STANDARD_ROW;
  // Calibrated to the FlexWindow content area, not the entire secondary display.
  // Never go below the existing comfortable compact-row touch target.
  int visible=Math.max(COMPACT_ROW,widgetHeight-headerHeight(widgetHeight,clock,agenda)+10);
  return Math.max(COMPACT_ROW,Math.min(STANDARD_ROW,visible/favorites));
 }
 public static int coverGap(int widgetHeight,int favorites,boolean clock,int rowHeight,boolean agenda) {
  // FlexWindow can report a smaller minimum than the rendered viewport.
  // Keep the initial page clear, with a small allowance for host sizing.
  int firstPage=Math.max(300,widgetHeight-headerHeight(widgetHeight,clock,agenda)+24);
  return Math.min(480,Math.max(0,firstPage-favorites*rowHeight));
 }
 // Compact is 48 dp tall; the battery/agenda column can still use 62 dp.
 public static int withClockSpace(int widgetHeight,boolean clock,boolean compactClock,boolean agenda){
  return widgetHeight+(clock&&compactClock?(agenda?11:25):0);
 }
 private static int headerHeight(int widgetHeight,boolean clock,boolean agenda) {
  return clock?(widgetHeight<130?54:73):(agenda?61:43);
 }
}
