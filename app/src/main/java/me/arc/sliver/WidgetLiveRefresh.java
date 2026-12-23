package me.arc.sliver;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

public final class WidgetLiveRefresh {
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static Context app;
 private static boolean pending;
 private WidgetLiveRefresh(){}
 private static final Runnable redraw=new Runnable(){public void run(){
  pending=false;
  if(app==null)return;
  AppWidgetManager widgets=AppWidgetManager.getInstance(app);
  if(widgets==null)return;
  int[] ids=widgets.getAppWidgetIds(new ComponentName(app,FlexWidget.class));
  for(int id:ids)CoverWidget.renderLive(app,id);
 }};
 // A modal cover panel can obscure an update. Republish once after its exit;
 // no polling, and no dependence on an Android removal callback.
 private static final Runnable settledDismiss=new Runnable(){public void run(){
  if(app!=null){WidgetNoticeIndex.reconcile();requestImmediate(app);}
 }};
 static void afterDismiss(Context context){
  requestImmediate(context);
  main.removeCallbacks(settledDismiss);
  main.postDelayed(settledDismiss,440);
 }
 public static void requestImmediate(final Context context){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   main.post(new Runnable(){public void run(){requestImmediate(context);}});return;
  }
  app=context.getApplicationContext();
  main.removeCallbacks(redraw);pending=true;main.post(redraw);
 }
 public static void request(final Context context){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   main.post(new Runnable(){public void run(){request(context);}});return;
  }
  app=context.getApplicationContext();
  if(!pending){pending=true;main.postDelayed(redraw,700);}
 }
}
