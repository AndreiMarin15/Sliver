package me.arc.sliver.ui;

/** Motion targets in dp. A committed gesture never moves back toward Home before leaving. */
final class SheetExitPolicy {
 static float target(float current, int direction, float travel) {
  int sign=direction<0?-1:1;
  return sign*(Math.max(0,current*sign)+travel);
 }
 static int duration(float heightDp,boolean released) {
  return Math.round(Math.max(175,Math.min(235,180+heightDp*.09f)))-(released?18:0);
 }
 private SheetExitPolicy(){}
}
