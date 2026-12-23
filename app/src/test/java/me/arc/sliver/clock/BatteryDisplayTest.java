package me.arc.sliver.clock;

public final class BatteryDisplayTest {
 public static void main(String[] args){
  check("23%",new BatteryDisplay(23,BatteryDisplay.State.ON_BATTERY,0).text(true));
  check("—",new BatteryDisplay(-1,BatteryDisplay.State.ON_BATTERY,0).text(true));
  check("100%  · Full",new BatteryDisplay(100,BatteryDisplay.State.FULL,60000).text(true));
  check("80%  · Plugged in",new BatteryDisplay(80,BatteryDisplay.State.PLUGGED,60000).text(true));
  check("68%  · Wireless 32m",new BatteryDisplay(68,BatteryDisplay.State.WIRELESS,32*60000L).text(true));
  check("68%  · Wireless",new BatteryDisplay(68,BatteryDisplay.State.WIRELESS,-1).text(true));
  BatteryDisplay wired=new BatteryDisplay(43,BatteryDisplay.State.CHARGING,60*60000L+1);
  check("43%  \u26A1\uFE0E 1h 1m",wired.text(true));
  check("43%  \u26A1\uFE0E",wired.text(false));
  check("43% \u26A1\uFE0E",wired.inlineText());
  check("100% ✓",new BatteryDisplay(100,BatteryDisplay.State.FULL,0).inlineText());
  check("96%",new BatteryDisplay(96,BatteryDisplay.State.ON_BATTERY,0).inlineText());
  check("Battery 43 percent, charging, about 1h 1m to full. Tap to refresh.",wired.description(true));
  check("43%  \u26A1\uFE0E Charging",new BatteryDisplay(43,BatteryDisplay.State.CHARGING,Long.MAX_VALUE).text(true));
  System.out.println("BatteryDisplay tests passed");
 }
 private static void check(String expected,String actual){
  if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);
 }
}
