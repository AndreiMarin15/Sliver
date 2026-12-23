package me.arc.sliver.settings;

final class CoverHomeSettingsCopyTest {
 public static void main(String[] args){
  check(CoverHomeSettingsCopy.mode(true).equals("Grid Home"));
  check(CoverHomeSettingsCopy.mode(false).equals("A–Z Home"));
  String grid=CoverHomeSettingsCopy.gestures(true),az=CoverHomeSettingsCopy.gestures(false);
  check(grid.contains("up for Apps")&&grid.contains("down for alerts")&&grid.contains("blank area"));
  check(grid.contains("edit apps and widgets")&&grid.contains("down at the top")&&grid.contains("up at the bottom"));
  check(az.contains("up for Search")&&az.contains("down for alerts")&&az.contains("A–Z rail"));
  check(!az.contains("add widgets"));
 }
 private static void check(boolean ok){if(!ok)throw new AssertionError("Cover Home guide");}
}
