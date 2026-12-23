package me.arc.sliver;

import me.arc.sliver.cover.DirectCoverReturn;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;

/** User opt-in is kept apart from restorable appearance settings. */
final class DirectCoverStartup {
 private static final String ENABLED="enabled",UPDATE="restart_after_update";
 private static SharedPreferences state(Context c){return c.getSharedPreferences("direct_cover_runtime",Context.MODE_PRIVATE);}
 static boolean enabled(Context c){return state(c).getBoolean(ENABLED,false);}
 static boolean enable(Context c){
  state(c).edit().putBoolean(ENABLED,true).commit();
  return start(c);
 }
 static boolean restart(Context c){
  if(!enabled(c)||!DirectCoverDisplay.supported()||!Settings.canDrawOverlays(c))return false;
  try{
   c.startForegroundService(new Intent(c,DirectCoverService.class).setAction(DirectCoverService.RESTART));
   return true;
  }catch(RuntimeException e){DirectCoverService.startFailure(e);return false;}
 }
 static void disable(Context c){
  clear(c);c.stopService(new Intent(c,DirectCoverService.class));
 }
 static void clear(Context c){state(c).edit().putBoolean(ENABLED,false).remove(UPDATE).apply();}
 static void started(Context c){state(c).edit().remove(UPDATE).apply();}
 static void replaced(Context c){
  SharedPreferences legacy=state(c);
  // Old Direct Cover builds had no persisted switch. This private upgrade restores the
  // existing configured session only when both opt-in Android grants are already present.
  if(!legacy.contains(ENABLED)){
   boolean restore=DirectCoverDisplay.supported()&&Settings.canDrawOverlays(c)&&DirectCoverReturn.granted(c);
   legacy.edit().putBoolean(ENABLED,restore).commit();
  }
  if(!enabled(c))return;
  state(c).edit().putBoolean(UPDATE,true).apply();start(c);
 }
 static void resumeUpgrade(Context c){if(enabled(c)&&!DirectCoverService.active())start(c);}
 private static boolean start(Context c){
  if(!enabled(c)||!DirectCoverDisplay.supported()||!Settings.canDrawOverlays(c))return false;
  if(DirectCoverService.active())return true;
  try{c.startForegroundService(new Intent(c,DirectCoverService.class));return true;}
  catch(RuntimeException e){DirectCoverService.startFailure(e);return false;}
 }
 private DirectCoverStartup(){}
}
