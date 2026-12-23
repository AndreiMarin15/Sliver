package me.arc.sliver;

/** Coalesces the screen-off, wake, unlock and host-update paths into one reset. */
final class CoverUnlockPolicy {
 private boolean resetOff;
 private long last=Long.MIN_VALUE;
 boolean screenOff(long now){
  // Most reliable place to reset: the existing list is still attached, but no longer visible.
  if(resetOff&&now-last<250L)return false;
  resetOff=true;last=now;return true;
 }
 boolean userPresent(long now){
  if(resetOff){resetOff=false;last=now;return false;}
  return fallback(now);
 }
 boolean fallback(long now){
  if(last!=Long.MIN_VALUE&&now-last<900L)return false;
  last=now;return true;
 }
 boolean wakeUnlocked(long now){
  if(resetOff){resetOff=false;last=now;return false;}
  return fallback(now);
 }
 void clear(){resetOff=false;last=Long.MIN_VALUE;}
}
