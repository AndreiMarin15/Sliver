package me.arc.sliver.calendar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class CoverEventTest {
 private static long instant(String value){return Instant.parse(value).toEpochMilli();}
 private static void is(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] args){
  ZoneId manila=ZoneId.of("Asia/Manila");
  DateTimeFormatter day=DateTimeFormatter.ofPattern("EEE, MMM d, yyyy",Locale.US);
  DateTimeFormatter time=DateTimeFormatter.ofPattern("h:mm a",Locale.US);
  CoverEvent all=new CoverEvent(208,instant("2026-12-05T00:00:00Z"),instant("2026-12-06T00:00:00Z"),true,"Day off");
  is(all.heading(true).equals("Day off"));is(all.heading(false).equals("Event"));is(all.timeLine(manila,time).equals("All day"));
  is(all.overlaps(LocalDate.parse("2026-12-05"),manila));is(!all.overlaps(LocalDate.parse("2026-12-06"),manila));
  is(all.detail(manila,day,time).equals("Sat, Dec 5, 2026\nAll day"));
  CoverEvent timed=new CoverEvent(208,instant("2026-12-05T15:00:00Z"),instant("2026-12-05T17:00:00Z"),false,null);
  is(timed.overlaps(LocalDate.parse("2026-12-05"),manila));is(timed.overlaps(LocalDate.parse("2026-12-06"),manila));
  is(timed.detail(manila,day,time).equals("Sat, Dec 5, 2026 · 11:00 PM\nSun, Dec 6, 2026 · 1:00 AM"));
  is(timed.heading(true).equals("Event"));
  CoverEvent point=new CoverEvent(208,instant("2026-12-04T16:00:00Z"),instant("2026-12-04T16:00:00Z"),false,"Start");
  is(point.overlaps(LocalDate.parse("2026-12-05"),manila));is(!point.overlaps(LocalDate.parse("2026-12-04"),manila));
  System.out.println("Cover event presentation tests passed.");
 }
}
