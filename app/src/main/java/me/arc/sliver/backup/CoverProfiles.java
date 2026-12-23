package me.arc.sliver.backup;

import me.arc.sliver.appearance.ScrubBackdrop;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.appearance.WidgetWallpaper;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import org.json.*;

/** Named local snapshots of cover layout only; notification privacy and notes stay global. */
public final class CoverProfiles {
 static final String KEY="sliver_cover_profiles";
 public static final int MAX=6;
 private static final String[] IMAGES={"sliver-widget-photo.png","scrub-bg.jpg"};
 private static final String[] STRINGS={"pins","sliver_icon_pack","cover_favorite_groups_data"};
 private static final String[] SETS={"hidden_cover_packages","cover_allowed_packages"};
 private static final String[] NUMBERS={"theme_accent","theme_surface","theme_cover_backdrop","theme_cover_opacity","cover_clock_skin",
  "scrub_photo_strength","widget_battery_mode","scrub_curve","cover_favorite_icon_size","sliver_app_icon_scale","widget_halo_intensity","widget_halo_style","cover_quick_tool","cover_glance_mode"};
 private static final String[] SWITCHES={"theme_tint_clock","widget_clock_enabled","drawer_labels","compact_rows","cover_apps_only","scrub_use_photo",
  "widget_battery_details","widget_battery_inline","widget_cover_list_scrub","widget_cover_tap_pages","widget_cover_letter_picker","widget_cover_gentle_fling",
  "widget_cover_roomy_continuous","widget_cover_quick_scrub_edge","widget_cover_scrub_favorites","scrub_haptic_ticks","scrub_letter_emphasis",
  "quick_capture_enabled","next_event_actions","widget_halo_enabled","cover_continuous_az","cover_left_scrub_rail","cover_favorite_groups_enabled","cover_glance_live_updates","cover_glance_dnd","cover_glance_stack","cover_glance_context"};
 private CoverProfiles(){}
 public static final class Profile {
  public final String id,name;
  final JSONObject values;
  Profile(String id,String name,JSONObject values){this.id=id;this.name=name;this.values=values;}
  public int number(String key,int fallback){return values.optInt(key,fallback);}
  public boolean flag(String key,boolean fallback){return values.optBoolean(key,fallback);}
  public ArrayList<String> pins(){String value=values.optString("pins","");return value.isEmpty()?new ArrayList<String>():new ArrayList<>(Arrays.asList(value.split("\\n")));}
 }
 public static ArrayList<Profile> read(SharedPreferences prefs){
  ArrayList<Profile> out=new ArrayList<>();HashSet<String> seen=new HashSet<>();
  try{
   JSONArray list=new JSONArray(prefs.getString(KEY,"[]"));
   for(int i=0;i<list.length()&&out.size()<MAX;i++){
    JSONObject row=list.optJSONObject(i);
    if(row==null)continue;
    String id=row.optString("id"),name=row.optString("name");
    JSONObject values=row.optJSONObject("values");
    if(id.matches("[a-f0-9]{32}")&&!name.trim().isEmpty()&&name.length()<=28&&values!=null&&seen.add(id))
     out.add(new Profile(id,name,values));
   }
  }catch(JSONException|ClassCastException invalid){}
  return out;
 }
 private static String photoName(String id,int index){return "cover-profile-"+id+"-"+(index==0?"cover.png":"scrub.jpg");}
 private static AtomicFile path(Context c,String name){return new AtomicFile(new File(c.getFilesDir(),name));}
 private static byte[] read(AtomicFile f)throws IOException{
  try(InputStream in=f.openRead()){return BackupArchive.bounded(in,1024*1024);}
  catch(FileNotFoundException missing){return null;}
 }
 private static void put(AtomicFile f,byte[] bytes)throws IOException{
  if(bytes==null){f.delete();if(f.getBaseFile().exists())throw new IOException("Could not remove image");return;}
  FileOutputStream target=f.startWrite();
  try{target.write(bytes);f.finishWrite(target);}
  catch(IOException|RuntimeException failure){f.failWrite(target);throw failure;}
 }
 public static Bitmap artwork(Context c,Profile p){
  if(p.number("theme_cover_backdrop",0)!=SliverTheme.PHOTO)return null;
  try{
   byte[] b=read(path(c,photoName(p.id,0)));
   return b==null?null:BitmapFactory.decodeByteArray(b,0,b.length);
  }catch(IOException missing){return null;}
 }
 public static boolean save(Context c,SharedPreferences p,String name){
  ArrayList<Profile> known=read(p);
  if(name.isEmpty()||name.length()>28||known.size()>=MAX)return false;
  String id=UUID.randomUUID().toString().replace("-","");
  try{
   Map<String,?> all=p.getAll();JSONObject values=new JSONObject();
   for(String key:STRINGS)if(all.get(key) instanceof String)values.put(key,all.get(key));
   for(String key:SWITCHES)if(all.get(key) instanceof Boolean)values.put(key,all.get(key));
   for(String key:NUMBERS)if(all.get(key) instanceof Integer)values.put(key,all.get(key));
   for(String key:SETS)if(all.get(key) instanceof Set)values.put(key,new JSONArray((Set<?>)all.get(key)));
   for(int i=0;i<IMAGES.length;i++){
    if(i==0&&values.optInt("theme_cover_backdrop")!=SliverTheme.PHOTO)continue;
    if(i==1&&!values.optBoolean("scrub_use_photo"))continue;
    put(path(c,photoName(id,i)),read(path(c,IMAGES[i])));
   }
   known.add(new Profile(id,name,values));persist(p,known);return true;
  }catch(JSONException|IOException|RuntimeException failure){
   for(int i=0;i<IMAGES.length;i++)path(c,photoName(id,i)).delete();
   return false;
  }
 }
 private static void persist(SharedPreferences p,ArrayList<Profile> known)throws JSONException,IOException{
  JSONArray out=new JSONArray();
  for(Profile q:known)out.put(new JSONObject().put("id",q.id).put("name",q.name).put("values",q.values));
  if(out.toString().length()>128*1024)throw new IOException("Profiles exceed storage limit");
  p.edit().putString(KEY,out.toString()).apply();
 }
 public static boolean remove(Context c,SharedPreferences p,Profile q){
  ArrayList<Profile> known=read(p);
  for(int i=0;i<known.size();i++)if(known.get(i).id.equals(q.id)){known.remove(i);break;}
  try{persist(p,known);}catch(JSONException|IOException invalid){return false;}
  for(int i=0;i<IMAGES.length;i++)path(c,photoName(q.id,i)).delete();
  return true;
 }
 public static boolean apply(Context c,SharedPreferences p,Profile q){
  byte[][] previous=new byte[IMAGES.length][],next=new byte[IMAGES.length][];
  int attempted=0;
  try{
   for(int i=0;i<IMAGES.length;i++){
    previous[i]=read(path(c,IMAGES[i]));next[i]=read(path(c,photoName(q.id,i)));
   }
   for(int i=0;i<IMAGES.length;i++){
    // Profiles without active artwork leave the current dormant image available in the editor.
    if(next[i]==null||Arrays.equals(previous[i],next[i]))continue;
    attempted|=1<<i;put(path(c,IMAGES[i]),next[i]);
   }
   SharedPreferences.Editor edit=p.edit();
   for(String key:STRINGS){Object v=q.values.opt(key);if(v instanceof String)edit.putString(key,(String)v);else edit.remove(key);}
   for(String key:NUMBERS){Object v=q.values.opt(key);if(v instanceof Integer)edit.putInt(key,(Integer)v);else edit.remove(key);}
   for(String key:SWITCHES){Object v=q.values.opt(key);if(v instanceof Boolean)edit.putBoolean(key,(Boolean)v);else edit.remove(key);}
   for(String key:SETS){
    JSONArray arr=q.values.optJSONArray(key);Set<String> values=new LinkedHashSet<>();
    if(arr==null){edit.remove(key);continue;}
    for(int i=0;i<arr.length()&&i<2048;i++){String value=arr.optString(i);if(value.matches("[A-Za-z0-9_.]{1,255}"))values.add(value);}
    edit.putStringSet(key,values);
   }
   if(q.number("theme_cover_backdrop",0)==SliverTheme.PHOTO&&next[0]==null)edit.putInt("theme_cover_backdrop",0);
   if(q.flag("scrub_use_photo",false)&&next[1]==null)edit.putBoolean("scrub_use_photo",false);
   edit.apply();
   return true;
  }catch(IOException|RuntimeException failure){
   for(int i=0;i<IMAGES.length;i++)if((attempted&(1<<i))!=0)try{put(path(c,IMAGES[i]),previous[i]);}catch(IOException ignored){}
   return false;
  }finally{WidgetWallpaper.invalidateBackupCache();ScrubBackdrop.invalidateBackupCache();}
 }
}
