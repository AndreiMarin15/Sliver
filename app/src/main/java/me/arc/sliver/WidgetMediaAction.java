package me.arc.sliver;

import me.arc.sliver.nowbar.WidgetLiveMedia;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** Immutable, widget-bound taps. The media service revalidates the currently displayed track. */
public final class WidgetMediaAction extends BroadcastReceiver {
 @Override public void onReceive(Context context,Intent tap){
  int id=tap.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
  AppWidgetManager manager=AppWidgetManager.getInstance(context);
  AppWidgetProviderInfo info=manager==null?null:manager.getAppWidgetInfo(id);
  if(info==null||!new ComponentName(context,FlexWidget.class).equals(info.provider)||
     !LabNotifications.unlocked(context)||!LabNotifications.granted(context))return;
  String command=tap.getStringExtra("command"),key=tap.getStringExtra("track");
  if(!"toggle".equals(command)&&!"previous".equals(command)&&!"next".equals(command)&&!"dismiss".equals(command))return;
  WidgetLiveMedia.Snapshot snapshot=WidgetLiveMedia.snapshot(context);
  if(snapshot==null||key==null||!key.equals(snapshot.key))return;
  if("toggle".equals(command)&&snapshot.playing!=tap.getBooleanExtra("playing",false))return;
  WidgetLiveMedia.action(context,command,key);
 }
}
