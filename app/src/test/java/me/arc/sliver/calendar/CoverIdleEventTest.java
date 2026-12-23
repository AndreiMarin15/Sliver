package me.arc.sliver.calendar;
import java.time.*;
public final class CoverIdleEventTest {
 private static void check(boolean yes){if(!yes)throw new AssertionError();}
 private static long at(String date,String time,ZoneId zone){return LocalDateTime.parse(date+"T"+time).atZone(zone).toInstant().toEpochMilli();}
 public static void main(String[] args){
  ZoneId ph=ZoneId.of("Asia/Manila");
  long now=at("2026-12-15","23:55",ph);
  long tomorrow=at("2026-12-16","23:00",ph),later=at("2026-12-17","01:00",ph);
  check(CoverIdleEvent.show(now,tomorrow,false,ph));
  check(!CoverIdleEvent.show(now,later,false,ph));
  check(!CoverIdleEvent.show(now,now-1,false,ph));
  check(CoverIdleEvent.dateBoundary(now,later,false,ph)==at("2026-12-16","00:00",ph));
  ZoneId ca=ZoneId.of("America/Los_Angeles");
  check(CoverIdleEvent.daysUntil(at("2026-12-15","09:00",ca),
   Instant.parse("2026-12-16T00:00:00Z").toEpochMilli(),true,ca)==1);
  check(CoverIdleEvent.inSlot(true,true,0,false));
  check(!CoverIdleEvent.inSlot(true,true,1,false));
  check(!CoverIdleEvent.inSlot(true,true,0,true));
  check(!CoverIdleEvent.inSlot(false,true,0,false));
 }
}
