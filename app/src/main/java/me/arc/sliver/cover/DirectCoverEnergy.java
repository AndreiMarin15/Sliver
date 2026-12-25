package me.arc.sliver.cover;

/** Keep background work tied to the current purpose and visible cover session. */
public final class DirectCoverEnergy {
 public static boolean displaySignal(int id){return id==0||id==1;}
 public static boolean observeNoticeChanges(boolean notices,boolean liveCards){return notices||liveCards;}
 public static boolean glanceForNotification(boolean liveCards){return liveCards;}
 public static final long FIRST_RETURN_CHECK_MS=280;
 public static long fallbackHomeDelay(long handoffAgeMs){
  // Only queried during an eligible, awake cover app handoff.
  // Avoid seconds of jitter when Samsung does not broadcast a Home signal.
  if(handoffAgeMs<10_000)return 300;
  if(handoffAgeMs<60_000)return 450;
  return 650;
 }
 // Wake the visible agenda only at its actual next-event boundary. Zero means no event.
 public static long agendaDelay(long wall,long begins){
  if(begins<=0)return -1;
  return Math.max(300,Math.min(7L*24*60*60*1000,begins-wall+250));
 }
 private DirectCoverEnergy(){}
}
