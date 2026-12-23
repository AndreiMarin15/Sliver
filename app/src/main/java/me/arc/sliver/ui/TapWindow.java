package me.arc.sliver.ui;

/** A short per-control guard against accidental double activation. */
final class TapWindow {
 private final long interval;
 private long next=-1L;
 TapWindow(long interval){this.interval=interval;}
 boolean take(long now){
  if(now<next)return false;
  next=now+interval;return true;
 }
}
