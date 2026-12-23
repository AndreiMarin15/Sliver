package me.arc.sliver.cover;

/** Keep background work tied to the current purpose and visible cover session. */
public final class DirectCoverEnergy {
 public static boolean displaySignal(int id){return id==0||id==1;}
 public static boolean observeNoticeChanges(boolean notices,boolean liveCards){return notices||liveCards;}
 public static boolean glanceForNotification(boolean liveCards){return liveCards;}
 public static long fallbackHomeDelay(long handoffAgeMs){
  if(handoffAgeMs<10_000)return 950;
  if(handoffAgeMs<60_000)return 1_800;
  return 2_400;
 }
 // Wake the visible agenda only at its actual next-event boundary. Zero means no event.
 public static long agendaDelay(long wall,long begins){
  if(begins<=0)return -1;
  return Math.max(300,Math.min(7L*24*60*60*1000,begins-wall+250));
 }
 private DirectCoverEnergy(){}
}
