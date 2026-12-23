package me.arc.sliver.cover;

/** Give Samsung an unobstructed chance to finish its own cover unlock transition. */
public final class DirectCoverUnlock {
 private static final long HOLD_MS=100;
 private static final long SIGNAL_TTL_MS=2200;
 private boolean previouslyLocked;
 private long presentAt=-1,readyAt=-1,probeSince=-1;
 public void clear(){previouslyLocked=false;presentAt=readyAt=probeSince=-1;}
 public void locked(){previouslyLocked=true;readyAt=probeSince=-1;}
 public void present(long uptime){presentAt=uptime;}
 public long ready(long uptime,long wall){
  if(readyAt<0){
   if(!previouslyLocked&&(presentAt<0||uptime-presentAt>SIGNAL_TTL_MS))return 0;
   readyAt=uptime;
   probeSince=Math.max(0,wall-320);
  }
  return Math.max(0,readyAt+HOLD_MS-uptime);
 }
 public long takeProbe(){long start=probeSince;clear();return start;}
}
