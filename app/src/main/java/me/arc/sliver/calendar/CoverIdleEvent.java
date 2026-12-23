package me.arc.sliver.calendar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

public final class CoverIdleEvent {
 public static final String KEY="direct_cover_idle_next_event";
 public static final boolean DEFAULT=true;
 public static int daysUntil(long wall,long begin,boolean allDay,ZoneId local){
  if(begin<=0)return Integer.MAX_VALUE;
  LocalDate today=Instant.ofEpochMilli(wall).atZone(local).toLocalDate();
  LocalDate event=Instant.ofEpochMilli(begin).atZone(allDay?ZoneOffset.UTC:local).toLocalDate();
  return (int)ChronoUnit.DAYS.between(today,event);
 }
 public static boolean show(long wall,long begins,boolean allDay,ZoneId local){
  int days=daysUntil(wall,begins,allDay,local);
  return begins>=wall&&days>=0&&days<=1;
 }
 public static boolean inSlot(boolean setting,boolean eligible,int activities,boolean scrubbing){
  return setting&&eligible&&activities==0&&!scrubbing;
 }
 public static long dateBoundary(long wall,long begin,boolean allDay,ZoneId local){
  int days=daysUntil(wall,begin,allDay,local);
  if(days<1||days==Integer.MAX_VALUE)return -1;
  return Instant.ofEpochMilli(wall).atZone(local).toLocalDate().plusDays(Math.max(1,days-1))
   .atStartOfDay(local).toInstant().toEpochMilli();
 }
 private CoverIdleEvent(){}
}
