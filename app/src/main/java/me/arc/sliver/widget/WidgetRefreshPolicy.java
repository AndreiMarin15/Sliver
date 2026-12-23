package me.arc.sliver.widget;

public final class WidgetRefreshPolicy {
 public static final long PERIOD_MS=60*60*1000L, FLEX_MS=30*60*1000L;
 public static boolean batteryOnInteraction(int mode,long last,long now){
  return mode==0&&(last<0||now<last||now-last>=15000);
 }
 public static boolean needsAutomaticJob(boolean hasWidget,int batteryMode,boolean widgetAgenda){
  return hasWidget&&(batteryMode==0||widgetAgenda);
 }
}
