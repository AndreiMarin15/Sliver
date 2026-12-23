package me.arc.sliver.settings;

import java.util.Arrays;
import java.util.List;

public class SettingsFindTest {
 public static void main(String[] args){
  int[] calls={0};
  SettingsFind.Item band=new SettingsFind.Item("a","Now Bar","Cover Home","playback video",()->calls[0]++);
  SettingsFind.Item frost=new SettingsFind.Item("b","Panel frost","Appearance","blur transparency glass",()->{});
  SettingsFind.Item themes=new SettingsFind.Item("c","Themes","Appearance","pink édition wallpaper",()->{});
  SettingsFind.Item misc=new SettingsFind.Item("d","Cover settings","Access & support","panel frost",()->{});
  List<SettingsFind.Item> entries=Arrays.asList(band,frost,themes,misc);
  check(SettingsFind.matches(entries,"  NOW—BAR ").get(0)==band,"normalizes dash and case");
  check(SettingsFind.matches(entries,"panel frost").get(0)==frost,"exact title ranks above alias");
  check(SettingsFind.matches(entries,"glass appearance").get(0)==frost,"multi-token across fields");
  check(SettingsFind.matches(entries,"edition").get(0)==themes,"accent insensitive");
  check(SettingsFind.matches(entries,"  ").isEmpty()&&SettingsFind.matches(entries,"made up").isEmpty(),"no phantom results");
  check(calls[0]==0,"query never invokes actions");
  SettingsFind.matches(entries,"video").get(0).action.run();
  check(calls[0]==1,"result can route to target");
 }
 private static void check(boolean b,String desc){if(!b)throw new AssertionError(desc);}
}
