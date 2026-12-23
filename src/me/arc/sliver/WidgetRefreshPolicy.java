package me.arc.sliver;

final class WidgetRefreshPolicy {
 static final long PERIOD_MS=60*60*1000L, FLEX_MS=30*60*1000L;
 static boolean batteryOnInteraction(int mode,long last,long now){
  return mode==0&&(last<0||now<last||now-last>=15000);
 }
 static boolean needsAutomaticJob(boolean hasWidget,int batteryMode,boolean widgetAgenda){
  return hasWidget&&(batteryMode==0||widgetAgenda);
 }
}
