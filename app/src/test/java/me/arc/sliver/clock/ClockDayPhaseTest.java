package me.arc.sliver.clock;
import java.time.*;

final class ClockDayPhaseTest {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 static ZonedDateTime time(ZoneId zone,int h,int m){return ZonedDateTime.of(2026,12,8,h,m,0,0,zone);}
 public static void main(String[] args){
  check(ClockDayPhase.atHour(4)==ClockDayPhase.NIGHT);
  check(ClockDayPhase.atHour(5)==ClockDayPhase.DAWN);
  check(ClockDayPhase.atHour(8)==ClockDayPhase.DAY);
  check(ClockDayPhase.atHour(17)==ClockDayPhase.DUSK);
  check(ClockDayPhase.atHour(20)==ClockDayPhase.NIGHT);
  ZoneId manila=ZoneId.of("Asia/Manila");
  check(ClockDayPhase.next(time(manila,4,59))==time(manila,5,0).toInstant().toEpochMilli());
  check(ClockDayPhase.next(time(manila,5,0))==time(manila,8,0).toInstant().toEpochMilli());
  check(ClockDayPhase.next(time(manila,23,59))==time(manila,5,0).plusDays(1).toInstant().toEpochMilli());
  ZoneId ny=ZoneId.of("America/New_York");
  ZonedDateTime spring=ZonedDateTime.of(2026,3,8,1,55,0,0,ny);
  check(Instant.ofEpochMilli(ClockDayPhase.next(spring)).atZone(ny).getHour()==5);
 }
}
