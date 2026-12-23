package me.arc.sliver.navigation;
final class WidgetViewportTest {
 private static void check(int actual,int expected){
  if(actual!=expected)throw new AssertionError("Expected "+expected+" but got "+actual);
 }
 private static void fit(int height,int count,boolean clock,boolean compact,boolean agenda,int row,int gap){
  int actual=WidgetViewport.favoriteRowHeight(height,count,clock,compact,agenda);
  check(actual,row);check(WidgetViewport.coverGap(height,count,clock,actual,agenda),gap);
 }
 public static void main(String[] args){
  // Six rows fit unchanged on the Flip. A seventh tightens the spacing
  // without letting the first alphabetical heading peek below the favorites.
  fit(339,6,true,false,true,45,30);
  fit(339,6,true,false,false,45,30);
  fit(339,6,true,true,true,38,72);
  fit(339,7,true,false,true,39,27);
  fit(339,8,true,false,true,38,0);
  fit(339,0,true,false,true,45,300);
  fit(339,6,false,false,false,45,50);
  fit(339,7,false,false,true,41,15);
  fit(430,7,true,false,true,45,66);
  check(WidgetViewport.withClockSpace(339,true,true,false),364);
  check(WidgetViewport.withClockSpace(339,true,true,true),350);
  check(WidgetViewport.withClockSpace(339,false,true,false),339);
  fit(WidgetViewport.withClockSpace(339,true,true,false),7,true,false,false,43,14);
  check(WidgetViewport.continuousAppRowHeight(45,true,false),45);
  check(WidgetViewport.continuousAppRowHeight(38,true,false),38);
  check(WidgetViewport.continuousAppRowHeight(45,true,true),59);
  check(WidgetViewport.continuousAppRowHeight(38,true,true),52);
  check(WidgetViewport.continuousAppRowHeight(45,false,true),45);
  System.out.println("Cover row fit, gap, and continuous spacing tests passed.");
 }
}
