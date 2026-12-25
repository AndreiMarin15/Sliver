package me.arc.sliver.backup;

import me.arc.sliver.DirectCoverWallpaper;
import me.arc.sliver.GlanceSlot;
import me.arc.sliver.InnerHomePrefs;
import me.arc.sliver.appearance.CoverPanelOpacity;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.favorites.CoverAppNames;
import me.arc.sliver.navigation.CoverDockPolicy;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.GridHomeGesture;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Portable Sliver settings, with bounded input and no arbitrary extraction paths. */
public final class BackupArchive {
 private static final int DOCUMENT_LIMIT=12*1024*1024, ITEM_LIMIT=1024*1024, SETTINGS_LIMIT=512*1024, ASSET_LIMIT=256;
 private static final String SETTINGS="settings.properties";
 private static final LinkedHashMap<String,Character> keys=new LinkedHashMap<>();
 static {
  allow('i',SliverFonts.PREF,CoverPanelOpacity.KEY,GridHomeGesture.UP,GridHomeGesture.DOWN,DirectCoverWallpaper.SELECTED,DirectCoverWallpaper.STRENGTH);
  allow('b',DirectCoverWallpaper.DIM_ENABLED,"direct_cover_favorite_names",
   "inner_home_hide_status_bar","direct_cover_widget_grid","direct_cover_now_bar_playback");
  // 6.45 signed builds also exported these cover choices. Accept them when
  // migrating an old backup, and retain the new multi-card selection going forward.
  allow('i',"direct_cover_bottom_slot","direct_cover_idle_card","direct_cover_idle_stack","direct_cover_idle_stack_last");
  allow('s',"cover_search_tags","sliver_cover_profiles","pins","saved_sliver_themes","sliver_icon_pack","quick_capture_notes","cover_glance_note");
  allow('s',"cover_favorite_groups_data",CoverAppNames.KEY,CoverDockPolicy.SLOTS,InnerHomePrefs.PINS,CoverGridPolicy.PIN_ORDER);
  allow('b',"cover_favorite_groups_enabled",CoverDockPolicy.KEY,CoverAllowlist.DIRECT_ALL,GlanceSlot.DIRECT_NOTE,GlanceSlot.DIRECT_NOTICES,InnerHomePrefs.CLOCK,InnerHomePrefs.NAMES,InnerHomePrefs.WALLPAPER,InnerHomePrefs.SHARED_ICONS,InnerHomePrefs.AGENDA,InnerHomePrefs.INLINE,InnerHomePrefs.EDITION);
  allow('p',"hidden_cover_packages","cover_allowed_packages","cover_clock_dynamic_faces");
  allow('i',"solar_split_arc_size","theme_accent","theme_surface","theme_cover_backdrop","theme_cover_opacity","cover_clock_skin",
   "widget_halo_intensity","widget_halo_style","cover_quick_tool","scrub_photo_strength","widget_battery_mode","scrub_curve","cover_favorite_icon_size","sliver_app_icon_scale","cover_glance_mode");
  allow('b',"theme_tint_clock","widget_clock_enabled","drawer_labels","compact_rows","cover_apps_only",
   "widget_halo_enabled","cover_continuous_az","cover_left_scrub_rail","scrub_use_photo","widget_battery_details","widget_battery_inline","widget_agenda","widget_agenda_title_enabled",
   "widget_cover_list_scrub","widget_cover_tap_pages","widget_cover_letter_arrows","widget_cover_letter_picker",
   "widget_cover_gentle_fling","widget_cover_roomy_continuous","widget_cover_quick_scrub_edge","widget_cover_scrub_favorites",
   "scrub_haptic_ticks","scrub_letter_emphasis","widget_live_notifications","widget_live_media","widget_notice_text",
   "widget_notice_private_text","widget_media_title","quick_capture_enabled","next_event_actions","cover_glance_live_updates","cover_glance_dnd","cover_glance_stack","cover_glance_context","solar_arc_phase_dots");
 }
 private static void allow(char type,String... names){for(String n:names)keys.put(n,type);}
 public static Set<String> preferenceKeys(){return Collections.unmodifiableSet(keys.keySet());}
 public static int assetLimit(String name){return DirectCoverWallpaper.SOURCE.equals(name)?8*1024*1024:ITEM_LIMIT;}
 public static boolean asset(String name){return DirectCoverWallpaper.SOURCE.equals(name)||name.equals("sliver-widget-photo.png")||name.equals("scrub-bg.jpg")||
  name.matches("cover-profile-[a-f0-9]{32}-(?:cover\\.png|scrub\\.jpg)")||name.matches("cover-icon-[0-9a-f]{64}\\.png");}
 public static final class Data {
  public final Map<String,Object> prefs;
  public final Map<String,byte[]> assets;
  public Data(Map<String,Object> prefs,Map<String,byte[]> assets){this.prefs=prefs;this.assets=assets;}
 }
 public static byte[] bounded(InputStream in,int max)throws IOException {
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  byte[] buffer=new byte[8192];int n;
  while((n=in.read(buffer))!=-1){if(n>max-out.size())throw new IOException("Backup exceeds its limit");out.write(buffer,0,n);}
  return out.toByteArray();
 }
 public static void write(OutputStream output,Data data)throws IOException {
  Properties p=new Properties();p.setProperty("schema","1");p.setProperty("application","me.arc.sliver");
  for(String key:keys.keySet()){
   Object value=data.prefs.get(key);if(value==null)continue;
   if(keys.get(key)=='p'){
    if(!(value instanceof Set))throw new IOException("Invalid selection");
    TreeSet<String> sorted=new TreeSet<>();
    for(Object item:(Set<?>)value){if(!(item instanceof String))throw new IOException("Invalid selection");sorted.add((String)item);}
    value=String.join("\n",sorted);
   }
   String raw=value.toString();decode(key,raw);p.setProperty(key,raw);
  }
  ByteArrayOutputStream metadata=new ByteArrayOutputStream();
  p.store(new OutputStreamWriter(metadata,StandardCharsets.UTF_8),"Sliver settings backup");
  if(metadata.size()>SETTINGS_LIMIT||data.assets.size()>ASSET_LIMIT)throw new IOException("Backup exceeds its limit");
  try(ZipOutputStream zip=new ZipOutputStream(output)){
   entry(zip,SETTINGS,metadata.toByteArray());
   int total=metadata.size();
   for(Map.Entry<String,byte[]> part:data.assets.entrySet()){
    byte[] bytes=part.getValue();
    if(!asset(part.getKey())||bytes.length==0||bytes.length>assetLimit(part.getKey())||bytes.length>DOCUMENT_LIMIT-total)throw new IOException("Invalid asset");
    total+=bytes.length;entry(zip,part.getKey(),bytes);
   }
  }
 }
 private static void entry(ZipOutputStream out,String name,byte[] value)throws IOException{
  out.putNextEntry(new ZipEntry(name));out.write(value);out.closeEntry();
 }
 public static Data read(InputStream input)throws IOException{
  byte[] source=bounded(input,DOCUMENT_LIMIT+1024*1024);
  int end=source.length-22;
  if(end<0||le32(source,end)!=0x06054b50L||le16(source,end+4)!=0||le16(source,end+6)!=0
    ||le16(source,end+20)!=0||le16(source,end+8)!=le16(source,end+10)
    ||le32(source,end+12)+le32(source,end+16)!=end)throw new IOException("Incomplete backup file");
  int entries=le16(source,end+10);
  if(entries<1||entries>ASSET_LIMIT+1)throw new IOException("Invalid backup entry count");
  Map<String,byte[]> assets=new LinkedHashMap<>();
  Properties p=null;int total=0;
  try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(source))){
   for(ZipEntry item;(item=zip.getNextEntry())!=null;zip.closeEntry()){
    String name=item.getName();boolean metadata=SETTINGS.equals(name);
    if(item.isDirectory()||(!metadata&&!asset(name))||(metadata?p!=null:assets.containsKey(name)||assets.size()>=ASSET_LIMIT))
     throw new IOException("Unrecognized or duplicate backup entry");
    byte[] bytes=bounded(zip,Math.min(metadata?SETTINGS_LIMIT:assetLimit(name),DOCUMENT_LIMIT-total));total+=bytes.length;
    if(bytes.length==0)throw new IOException("Empty backup entry");
    if(metadata){p=new Properties();p.load(new InputStreamReader(new ByteArrayInputStream(bytes),StandardCharsets.UTF_8));}
    else assets.put(name,bytes);
   }
  }catch(IllegalArgumentException invalid){throw new IOException("Invalid backup format",invalid);}
  if(p==null||entries!=assets.size()+1||!"1".equals(p.getProperty("schema"))||!"me.arc.sliver".equals(p.getProperty("application")))
   throw new IOException("Not a supported Sliver backup");
  Map<String,Object> prefs=new LinkedHashMap<>();
  for(String key:p.stringPropertyNames()){
   if(key.equals("schema")||key.equals("application"))continue;
   prefs.put(key,decode(key,p.getProperty(key)));
  }
  return new Data(prefs,assets);
 }
 private static int le16(byte[] bytes,int off){return (bytes[off]&255)|((bytes[off+1]&255)<<8);}
 private static long le32(byte[] bytes,int off){return le16(bytes,off)|((long)le16(bytes,off+2)<<16);}
 private static Object decode(String key,String raw)throws IOException{
  Character type=keys.get(key);
  if(type==null||raw.length()>128*1024||raw.indexOf(0)!=-1)throw new IOException("Unknown or invalid setting");
  switch(type){
   case 's':return raw;
   case 'p':
    LinkedHashSet<String> packages=new LinkedHashSet<>();
    if(raw.isEmpty())return packages;
    for(String pkg:raw.split("\n",-1)){
     if(!pkg.matches("[A-Za-z0-9_.]{1,255}")||packages.size()>=2048)throw new IOException("Invalid app selection");
     packages.add(pkg);
    }
    return packages;
   case 'b':
    if("true".equals(raw)||"false".equals(raw))return Boolean.valueOf(raw);
    break;
   case 'i':
    try {
     int value=Integer.parseInt(raw);
     if("theme_accent".equals(key)||("theme_surface".equals(key)&&SliverTheme.customSurface(value))||(value>=0&&value<=255))return value;
    }catch(NumberFormatException ignored){}
    break;
  }
  throw new IOException("Invalid setting value");
 }
}
