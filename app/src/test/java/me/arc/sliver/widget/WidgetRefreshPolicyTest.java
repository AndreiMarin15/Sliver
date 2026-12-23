package me.arc.sliver.widget;

public final class WidgetRefreshPolicyTest {
 private static void want(boolean expected,boolean widget,int battery,boolean agenda){
  if(WidgetRefreshPolicy.needsAutomaticJob(widget,battery,agenda)!=expected)throw new AssertionError();
 }
 public static void main(String[] args){
  want(false,false,0,true);
  want(true,true,0,false);
  want(false,true,1,false);
  want(false,true,2,false);
  want(true,true,1,true);
  want(true,true,2,true);
  if(!WidgetRefreshPolicy.batteryOnInteraction(0,-1,12)
   ||WidgetRefreshPolicy.batteryOnInteraction(0,1200,16199)
   ||!WidgetRefreshPolicy.batteryOnInteraction(0,1200,16200)
   ||WidgetRefreshPolicy.batteryOnInteraction(1,-1,21000)
   ||WidgetRefreshPolicy.batteryOnInteraction(2,-1,21000))throw new AssertionError("interaction throttle or manual mode");
  System.out.println("Widget refresh policy tests passed.");
 }
}
