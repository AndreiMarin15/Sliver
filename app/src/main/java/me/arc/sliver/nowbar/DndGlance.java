package me.arc.sliver.nowbar;

import android.app.NotificationManager;
import android.content.Context;

/** Reads Android's public global interruption filter without requesting control of Do Not Disturb. */
public final class DndGlance {
 private DndGlance(){}

 public static String read(Context context){
  if(context==null)return null;
  try{
   NotificationManager manager=context.getSystemService(NotificationManager.class);
   return manager==null?null:label(manager.getCurrentInterruptionFilter());
  }catch(RuntimeException unavailable){return null;}
 }

 static String label(int filter){
  switch(filter){
   case NotificationManager.INTERRUPTION_FILTER_NONE:
   case NotificationManager.INTERRUPTION_FILTER_PRIORITY:
   case NotificationManager.INTERRUPTION_FILTER_ALARMS:
    return "Do Not Disturb";
   default:return null;
  }
 }
}
