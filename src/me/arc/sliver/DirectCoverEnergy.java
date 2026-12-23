package me.arc.sliver;

/** Keep background work tied to the current purpose and visible cover session. */
final class DirectCoverEnergy {
 static boolean displaySignal(int id){return id==0||id==1;}
 static boolean observeNoticeChanges(boolean notices,boolean liveCards){return notices||liveCards;}
 static boolean glanceForNotification(boolean liveCards){return liveCards;}
 static long fallbackHomeDelay(long handoffAgeMs){
  if(handoffAgeMs<10_000)return 950;
  if(handoffAgeMs<60_000)return 1_800;
  return 2_400;
 }
 // Wake the visible agenda only at its actual next-event boundary. Zero means no event.
 static long agendaDelay(long wall,long begins){
  if(begins<=0)return -1;
  return Math.max(300,Math.min(7L*24*60*60*1000,begins-wall+250));
 }
 private DirectCoverEnergy(){}
}
