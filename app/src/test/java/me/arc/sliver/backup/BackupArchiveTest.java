package me.arc.sliver.backup;

import me.arc.sliver.DirectCoverWallpaper;
import me.arc.sliver.InnerHomePrefs;
import me.arc.sliver.appearance.CoverPanelOpacity;
import me.arc.sliver.navigation.CoverDockPolicy;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

final class BackupArchiveTest {
 public static void main(String[] args)throws Exception {
  Map<String,Object> settings=new LinkedHashMap<>();
  settings.put("pins","ph.first/ph.first.Main\nph.second/ph.second.Main");
  settings.put("saved_sliver_themes","Mauve 🌙\nRose #1");
  settings.put("theme_accent",0xffb7c5dd);settings.put("cover_clock_skin",20);
  settings.put("scrub_curve",72);settings.put("widget_cover_list_scrub",true);
  settings.put("widget_live_media",false);settings.put("hidden_cover_packages",new HashSet<>(Arrays.asList("ph.hide","test.mail")));
  settings.put("quick_capture_notes","a private note");settings.put("quick_capture_enabled",true);
  settings.put("next_event_actions",true);
  settings.put("cover_search_recents","never export usage");settings.put("widget_jump_55","never export widget ID");
  settings.put("widget_setup_complete",true);
  settings.put("internal_permission_cache",true);
  settings.put("direct_cover_runtime",true);settings.put("default_home_role",true);
  settings.put(InnerHomePrefs.PINS,"ph.first/ph.first.Main");
  settings.put(InnerHomePrefs.NAMES,true);
  settings.put(DirectCoverWallpaper.SELECTED,1);
  settings.put(DirectCoverWallpaper.STRENGTH,71);
  settings.put(DirectCoverWallpaper.DIM_ENABLED,true);
  settings.put("direct_cover_favorite_names",false);
  settings.put("inner_home_hide_status_bar",true);
  settings.put("direct_cover_widget_grid",true);
  settings.put("direct_cover_now_bar_playback",false);
  settings.put("direct_cover_bottom_slot",0);
  settings.put("direct_cover_idle_card",1);
  settings.put("direct_cover_idle_stack",35);
  settings.put("direct_cover_idle_stack_last",1);
  settings.put(CoverDockPolicy.SLOTS,"search,notifications");
  settings.put(CoverPanelOpacity.KEY,42);
  Map<String,byte[]> assets=new LinkedHashMap<>();
  assets.put("sliver-widget-photo.png",new byte[]{1,2,3});
  assets.put("scrub-bg.jpg",new byte[]{4,5,6});
  assets.put("cover-icon-"+String.join("",Collections.nCopies(64,"a"))+".png",new byte[]{7,8});
  byte[] cover=new byte[1024*1024+1];
  new Random(579).nextBytes(cover);
  assets.put(DirectCoverWallpaper.SOURCE,cover); // Exercise the larger archive limit for Direct Cover.
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  BackupArchive.write(bytes,new BackupArchive.Data(settings,assets));
  BackupArchive.Data result=BackupArchive.read(new ByteArrayInputStream(bytes.toByteArray()));
  for(String key:Arrays.asList(InnerHomePrefs.PINS,InnerHomePrefs.NAMES,DirectCoverWallpaper.SELECTED,
   DirectCoverWallpaper.STRENGTH,DirectCoverWallpaper.DIM_ENABLED,"direct_cover_favorite_names",CoverDockPolicy.SLOTS,CoverPanelOpacity.KEY))
   check(result.prefs.containsKey(key),"Lost backed-up key: "+key);
  check(!result.prefs.containsKey("direct_cover_runtime")&&!result.prefs.containsKey("default_home_role"),"Device-level state is excluded");
  for(String key:settings.keySet()){
   if(BackupArchive.preferenceKeys().contains(key))check(settings.get(key).equals(result.prefs.get(key)),key);
   else check(!result.prefs.containsKey(key),"Unexpected private key "+key);
  }
  for(String name:assets.keySet())check(Arrays.equals(assets.get(name),result.assets.get(name)),name);
  invalid(Arrays.copyOf(bytes.toByteArray(),bytes.size()-1));
  invalid(Arrays.copyOf(bytes.toByteArray(),bytes.size()/2));
  invalid("not a backup".getBytes(StandardCharsets.UTF_8));
  invalid(zip("schema=99\napplication=me.arc.sliver",null));
  invalid(zip("schema=1\napplication=other",null));
  invalid(zip("schema=1\napplication=me.arc.sliver\nwidget_live_media=123",null));
  invalid(zip("schema=1\napplication=me.arc.sliver\nwidget_jump_7=A",null));
  invalid(zip("schema=1\napplication=me.arc.sliver","../scrub-bg.jpg"));
  invalid(zip("schema=1\napplication=me.arc.sliver","unknown-image.png"));
  invalid(zip("schema=1\napplication=me.arc.sliver","scrub-bg.jpg"));
  check(BackupArchive.read(new ByteArrayInputStream(zip("schema=1\napplication=me.arc.sliver",null))).prefs.isEmpty(),"Default settings");
  BackupArchive.Data old=BackupArchive.read(new ByteArrayInputStream(zip("schema=1\napplication=me.arc.sliver\ninner_home_hide_status_bar=true\ndirect_cover_widget_grid=true\ndirect_cover_now_bar_playback=false\ndirect_cover_bottom_slot=0\ndirect_cover_idle_card=1",null)));
  check(old.prefs.size()==5,"Previously signed 6.45 settings still restore");
  System.out.println("Backup archive round trip and invalid file tests passed.");
 }
 private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 private static void invalid(byte[] bytes)throws Exception{
  try{BackupArchive.read(new ByteArrayInputStream(bytes));}catch(IOException rejected){return;}
  throw new AssertionError("Expected invalid backup to be rejected");
 }
 private static byte[] zip(String properties,String asset)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  try(ZipOutputStream zip=new ZipOutputStream(out)){
   zip.putNextEntry(new ZipEntry("settings.properties"));zip.write(properties.getBytes(StandardCharsets.UTF_8));zip.closeEntry();
   if(asset!=null){zip.putNextEntry(new ZipEntry(asset));zip.write(new byte[1024*1024+1]);zip.closeEntry();}
  }
  return out.toByteArray();
 }
}
