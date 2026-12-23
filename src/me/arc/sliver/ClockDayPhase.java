package me.arc.sliver;
import java.time.*;

final class ClockDayPhase {
 static final int DAWN=0,DAY=1,DUSK=2,NIGHT=3;
 private static final int[] HOURS={5,8,17,20};
 private ClockDayPhase(){}
 static int atHour(int h){
  if(h<5||h>=20)return NIGHT;
  if(h<8)return DAWN;
  return h<17?DAY:DUSK;
 }
 static int current(){return atHour(ZonedDateTime.now().getHour());}
 static long next(ZonedDateTime now){
  LocalDate day=now.toLocalDate();
  for(int h:HOURS)if(h>now.getHour()){
   ZonedDateTime candidate=day.atTime(h,0).atZone(now.getZone());
   if(candidate.isAfter(now))return candidate.toInstant().toEpochMilli();
  }
  return day.plusDays(1).atTime(HOURS[0],0).atZone(now.getZone()).toInstant().toEpochMilli();
 }
}
