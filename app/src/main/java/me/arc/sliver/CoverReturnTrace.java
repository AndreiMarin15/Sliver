package me.arc.sliver;

import android.content.Context;
import android.content.SharedPreferences;

/** Local opt-in trace. Only fixed event labels, never app names, IDs or notification content. */
final class CoverReturnTrace {
 private static SharedPreferences local(Context c){return c.getSharedPreferences("cover_return_trace",Context.MODE_PRIVATE);}
 static boolean enabled(Context c){return local(c).getBoolean("enabled",false);}
 static void start(Context c){local(c).edit().clear().putBoolean("enabled",true).apply();}
 static void stop(Context c){local(c).edit().clear().apply();}
 static String report(Context c){
  SharedPreferences p=local(c);
  return "Sliver 5.33 · Cover return"+p.getString("events","\nNo events yet");
 }
 static void note(Context c,String label){
  SharedPreferences p=local(c);if(!p.getBoolean("enabled",false))return;
  String old=p.getString("events",""),next=old+"\n"+label;
  int start=next.length()>1350?next.indexOf('\n',next.length()-1350):0;
  p.edit().putString("events",start>0?next.substring(start):next).apply();
 }
}
