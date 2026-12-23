package me.arc.sliver.favorites;

import android.content.SharedPreferences;
import org.json.JSONObject;

/** Cover-only names keyed by launcher activity, not Android labels. */
public final class CoverAppNames {
 public static final String KEY="direct_cover_app_names";
 private static final int MAX_RAW=32000,MAX_LABEL=34;
 static String clean(String candidate){
  String name=candidate==null?"":candidate.replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").replaceAll("\\s+"," ").trim();
  int n=name.codePointCount(0,name.length());
  return n>MAX_LABEL?name.substring(0,name.offsetByCodePoints(0,MAX_LABEL)).trim():name;
 }
 public static JSONObject read(SharedPreferences prefs){
  try{
   String raw=prefs.getString(KEY,"{}");
   return raw.length()<=MAX_RAW?new JSONObject(raw):new JSONObject();
  }catch(org.json.JSONException|RuntimeException ignored){return new JSONObject();}
 }
 public static String title(JSONObject names,String key,String original){
  String alias=clean(names.optString(key,""));
  return alias.isEmpty()?original:alias;
 }
 public static boolean save(SharedPreferences prefs,String key,String input){
  if(key==null||key.indexOf('/')<=0||key.length()>240)return false;
  try{
   JSONObject map=read(prefs);String name=clean(input);
   if(name.isEmpty())map.remove(key);else map.put(key,name);
   String raw=map.toString();if(raw.length()>MAX_RAW)return false;
   prefs.edit().putString(KEY,raw).apply();return true;
  }catch(org.json.JSONException|RuntimeException ignored){return false;}
 }
 private CoverAppNames(){}
}
