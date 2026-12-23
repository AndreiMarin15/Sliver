package me.arc.sliver;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** A small on-device MRU of launches requested through the cover widget. */
final class Recents {
 private static final String KEY="cover_search_recents";
 private static final int LIMIT=6;
 private Recents(){}

 static List<String> read(SharedPreferences prefs){
  return collect(prefs.getString(KEY,""),null);
 }
 static void record(SharedPreferences prefs,String pkg){
  prefs.edit().putString(KEY,android.text.TextUtils.join("\n",collect(prefs.getString(KEY,""),pkg))).apply();
 }
 static void clear(SharedPreferences prefs){prefs.edit().remove(KEY).apply();}
 static List<String> collect(String stored,String first){
  LinkedHashSet<String> distinct=new LinkedHashSet<>();
  if(first!=null&&!first.isEmpty())distinct.add(first);
  for(String pkg:stored.split("\n")){
   if(distinct.size()>=LIMIT)break;
   if(!pkg.isEmpty())distinct.add(pkg);
  }
  return new ArrayList<>(distinct);
 }
}
