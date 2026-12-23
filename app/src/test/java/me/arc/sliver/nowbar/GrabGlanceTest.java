package me.arc.sliver.nowbar;

public final class GrabGlanceTest {
 private static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(GrabGlance.status("In the kitchen").equals("In the kitchen"));
  check(GrabGlance.status("   YOUR order  is on the way ").equals("On the way"));
  check(GrabGlance.status("₱99 Burger King weekend").isEmpty());
  check(GrabGlance.status("₱407.00 is currently authorized").isEmpty());
  check(GrabGlance.status("On the way to exclusive deals").isEmpty());
  check(GrabGlance.eta("08:39 PM - 08:54 PM").equals("8:39 PM – 8:54 PM"));
  check(GrabGlance.eta("ETA: 11:55 PM—12:20 AM").equals("11:55 PM – 12:20 AM"));
  check(GrabGlance.eta("Sale 08:39 PM - 08:54 PM").isEmpty());
  check(GrabGlance.eta("8:39 PM - 11:54 PM").isEmpty());
  check(GrabGlance.eta("8:70 PM - 8:54 PM").isEmpty());
  check(GrabGlance.ended("Your order has been delivered!"));
  check(!GrabGlance.ended("Delivered deals all weekend"));
  check(GrabGlance.widgetDetail("8:39 PM – 8:54 PM").equals("8:39–8:54 PM"));
  check(GrabGlance.widgetDetail("11:55 PM – 12:20 AM").equals("11:55 PM–12:20 AM"));
  check(GrabGlance.widgetDetail("In the kitchen").equals("In the kitchen"));
  check(GrabGlance.arrival("Arriving by 08:20 PM").equals("By 8:20 PM"));
  check(GrabGlance.arrival("GrabFood\nArriving by 08:20 PM\nOn time · Get ready to dig in!").equals("By 8:20 PM"));
  check(GrabGlance.splitArrival("Arriving by", "08:20 PM").equals("By 8:20 PM"));
  check(GrabGlance.arrival("Order another meal by 08:20 PM").isEmpty());
  check(GrabGlance.arrival("Arriving by 08:99 PM").isEmpty());
  check(GrabGlance.arrival("Arriving by 08:20 PM - 08:40 PM").isEmpty());
  check(GrabGlance.splitArrival("Sale ends", "08:20 PM").isEmpty());
  long now=1700000000000L;
  check(GrabGlance.fresh(now-60_000L,now));
  check(!GrabGlance.fresh(now-GrabGlance.WINDOW-1L,now));
  check(!GrabGlance.fresh(now+1L,now));
  check(GrabGlance.paired(now,now-1000L));
  check(!GrabGlance.paired(now,now-GrabGlance.PAIR_WINDOW-1L));
 }
}
