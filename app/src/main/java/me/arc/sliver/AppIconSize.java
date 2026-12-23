package me.arc.sliver;

import android.content.Context;
import android.content.SharedPreferences;

/** A single app-art size for widgets and Sliver browsers; older Favorites settings remain until Apply. */
final class AppIconSize {
 static final String KEY="sliver_app_icon_scale";
 static final int MIN=60, MAX=140, STEP=5, DEFAULT=100, BASE=28;
 static int percent(int value){
  int bounded=Math.max(MIN,Math.min(MAX,value));
  return MIN+Math.round((bounded-MIN)/(float)STEP)*STEP;
 }
 static int dp(int value){return Math.round(BASE*percent(value)/100f);}
 static boolean active(SharedPreferences prefs){return prefs.contains(KEY);}
 static int view(SharedPreferences prefs,int legacy){
  return active(prefs)?dp(prefs.getInt(KEY,DEFAULT)):legacy;
 }
 static int view(Context context,int legacy){return view(context.getSharedPreferences("sliver",Context.MODE_PRIVATE),legacy);}
 static int favorite(SharedPreferences prefs){return view(prefs,FavoriteIcons.dp(prefs.getInt(FavoriteIcons.KEY,FavoriteIcons.DEFAULT)));}
 static int initial(SharedPreferences prefs){return active(prefs)?percent(prefs.getInt(KEY,DEFAULT)):percent(Math.round(favorite(prefs)*100f/BASE));}
 static int row(int current,int icon){return Math.max(current,icon+4);}
 static String label(SharedPreferences prefs){
  return !active(prefs)&&favorite(prefs)!=BASE?"Favorites only · "+initial(prefs)+"%":initial(prefs)+"%";
 }
 private AppIconSize(){}
}
