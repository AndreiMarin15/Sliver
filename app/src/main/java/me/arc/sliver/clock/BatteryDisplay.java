package me.arc.sliver.clock;

/** Presentation independent of the platform API, so status fallbacks are testable. */
public final class BatteryDisplay {
 public enum State { ON_BATTERY, CHARGING, WIRELESS, FULL, PLUGGED }
 private static final String BOLT="\u26A1\uFE0E";
 private final int level;
 private final State state;
 private final long remaining;
 public BatteryDisplay(int level,State state,long remaining){
  this.level=level;this.state=state;this.remaining=remaining;
 }
 public String text(boolean details){
  String percent=level>=0&&level<=100?level+"%":"—";
  if(state==State.ON_BATTERY)return percent;
  if(!details){
   if(state==State.FULL)return percent+"  ✓";
   if(state==State.PLUGGED)return percent+"  · Plugged in";
   return percent+"  "+BOLT;
  }
  switch(state){
   case FULL:return percent+"  · Full";
   case PLUGGED:return percent+"  · Plugged in";
   case WIRELESS:
   case CHARGING:
    String time=time();
    if(state==State.WIRELESS)return percent+"  · Wireless"+(time.isEmpty()?"":" "+time);
    return percent+"  "+BOLT+" "+(time.isEmpty()?"Charging":time);
   default:return percent;
  }
 }
 public boolean isLow(){return state==State.ON_BATTERY&&level>=0&&level<=15;}
 public boolean charging(){return state==State.CHARGING||state==State.WIRELESS;}
 public String inlineText(){
  String percent=level>=0&&level<=100?level+"%":"—";
  switch(state){
   case ON_BATTERY:return percent;
   case FULL:return percent+" ✓";
   case PLUGGED:return percent+" ·";
   default:return percent+" "+BOLT;
  }
 }
 public String description(boolean details){
  String value=level>=0&&level<=100?"Battery "+level+" percent":"Battery level unavailable";
  switch(state){
   case FULL:value+=", fully charged";break;
   case PLUGGED:value+=", plugged in, not charging";break;
   case WIRELESS:value+=", charging wirelessly";break;
   case CHARGING:value+=", charging";break;
   default:break;
  }
  if(details&&(state==State.CHARGING||state==State.WIRELESS)&&!time().isEmpty())
   value+=", about "+time()+" to full";
  return value+". Tap to refresh.";
 }
 private String time(){
  if(remaining<=0||remaining>24L*60*60*1000)return "";
  long m=1+(remaining-1)/60000;
  return m>=60?(m/60)+"h"+(m%60==0?"":" "+(m%60)+"m"):m+"m";
 }
}
