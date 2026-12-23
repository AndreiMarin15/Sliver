package me.arc.sliver.favorites;

import android.content.SharedPreferences;
import java.util.*;

public final class FavoriteGroups {
 public static final String ENABLED="cover_favorite_groups_enabled", DATA="cover_favorite_groups_data", ACTION="favorite_group";
 public static final String[] DEFAULT_NAMES={"Work","Games","Custom 1","Custom 2"};
 public static final int LIMIT=4, BAR_DP=43;
 public final String[] names=DEFAULT_NAMES.clone();
 public final ArrayList<LinkedHashSet<String>> members=new ArrayList<>();
 private FavoriteGroups(){for(int i=0;i<LIMIT;i++)members.add(new LinkedHashSet<String>());}
 public static String selected(int id){return "cover_favorite_group_"+id;}
 static String name(String value,int slot){
  value=value==null?"":value.replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();
  if(value.isEmpty())return DEFAULT_NAMES[slot];
  int chars=value.codePointCount(0,value.length());
  return chars>14?value.substring(0,value.offsetByCodePoints(0,14)):value;
 }
 public static FavoriteGroups read(SharedPreferences p){
  FavoriteGroups result=new FavoriteGroups();
  String saved=p.getString(DATA,"");
  if(saved.isEmpty()||saved.length()>48000)return result;
  try {
   org.json.JSONArray rows=new org.json.JSONArray(saved);
   for(int i=0;i<Math.min(rows.length(),LIMIT);i++){
    org.json.JSONObject row=rows.optJSONObject(i);if(row==null)continue;
    result.names[i]=name(row.optString("name"),i);
    org.json.JSONArray entries=row.optJSONArray("apps");if(entries==null)continue;
    for(int j=0;j<Math.min(entries.length(),200);j++){
     String pkg=entries.optString(j);
     if(pkg.length()<=150&&pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*"))result.members.get(i).add(pkg);
    }
   }
  }catch(org.json.JSONException ignored){}
  return result;
 }
 public boolean any(){for(Set<String> list:members)if(!list.isEmpty())return true;return false;}
 public boolean active(int slot){return slot>=0&&slot<LIMIT&&!members.get(slot).isEmpty();}
 public boolean save(SharedPreferences p,boolean enabled){
  org.json.JSONArray rows=new org.json.JSONArray();
  try{
   for(int i=0;i<LIMIT;i++){
    org.json.JSONObject row=new org.json.JSONObject();row.put("name",name(names[i],i));
    org.json.JSONArray entries=new org.json.JSONArray();int count=0;
    for(String pkg:members.get(i)){if(count++>=200)break;entries.put(pkg);}
    row.put("apps",entries);rows.put(row);
   }
   String encoded=rows.toString();if(encoded.length()>48000)return false;
   p.edit().putBoolean(ENABLED,enabled).putString(DATA,encoded).apply();return true;
  }catch(org.json.JSONException failure){return false;}
 }
}
