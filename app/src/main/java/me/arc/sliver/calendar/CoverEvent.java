package me.arc.sliver.calendar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/** One specific calendar occurrence, never persisted by Sliver. */
public final class CoverEvent {
 public final long id,begin,end;
 public final boolean allDay;
 private final String title;
 public CoverEvent(long id,long begin,long end,boolean allDay,String title){
  this.id=id;this.begin=begin;this.end=end;this.allDay=allDay;
  this.title=title==null?"":title.trim();
 }
 public String heading(boolean showTitle){return showTitle&&!title.isEmpty()?title:"Event";}
 private ZoneId zone(ZoneId device){return allDay?ZoneOffset.UTC:device;}
 public ZonedDateTime start(ZoneId device){return Instant.ofEpochMilli(begin).atZone(zone(device));}
 ZonedDateTime finish(ZoneId device){
  // The end of an all-day event is the beginning of the next, excluded day.
  return Instant.ofEpochMilli(end>begin?(allDay?end-1:end):begin).atZone(zone(device));
 }
 public boolean overlaps(LocalDate day,ZoneId device){
  ZoneId z=zone(device);
  long low=day.atStartOfDay(z).toInstant().toEpochMilli(),high=day.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli();
  return begin<high&&(end>begin?end>low:begin>=low);
 }
 public String timeLine(ZoneId device,DateTimeFormatter time){
  if(allDay)return "All day";
  return time.format(start(device))+(end>begin?" – "+time.format(finish(device)):"");
 }
 public String detail(ZoneId device,DateTimeFormatter day,DateTimeFormatter time){
  ZonedDateTime a=start(device),b=finish(device);
  if(a.toLocalDate().equals(b.toLocalDate()))return day.format(a)+"\n"+timeLine(device,time);
  if(allDay)return day.format(a)+" – "+day.format(b)+"\nAll day";
  return day.format(a)+" · "+time.format(a)+"\n"+day.format(b)+" · "+time.format(b);
 }
}
