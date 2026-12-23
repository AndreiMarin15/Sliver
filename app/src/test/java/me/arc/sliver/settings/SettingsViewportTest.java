package me.arc.sliver.settings;
final class SettingsViewportTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  check(SettingsViewport.compact(true,474,523,523,1));
  check(SettingsViewport.compact(true,900,1200,1150,1));
  check(SettingsViewport.compact(false,474,523,490,1));
  check(SettingsViewport.compact(false,420,900,520,1));
  check(SettingsViewport.compact(false,410,820,820,1.5f));
  check(SettingsViewport.compact(false,320,740,720,1));
  check(!SettingsViewport.compact(false,410,820,790,1));
  check(!SettingsViewport.compact(false,0,0,0,1));
 }
}
