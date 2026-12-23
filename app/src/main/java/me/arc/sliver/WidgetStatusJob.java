package me.arc.sliver;

import me.arc.sliver.widget.WidgetRefreshPolicy;
import me.arc.sliver.widget.WidgetStatus;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/** One deferrable job shared by both widget hosts; no alarms or foreground service. */
public final class WidgetStatusJob extends JobService {
 private static final int ID=46294;
 private final Handler main=new Handler(Looper.getMainLooper());
 private Thread current;

 static void sync(Context ctx){
  try{
   JobScheduler scheduler=ctx.getSystemService(JobScheduler.class);
   if(scheduler==null)return;
   int battery=CoverWidget.batteryMode(ctx);
   boolean events=WidgetStatus.agendaEnabled(ctx);
   if(!WidgetRefreshPolicy.needsAutomaticJob(hasWidgets(ctx),battery,events)){
    if(scheduler.getPendingJob(ID)!=null)scheduler.cancel(ID);
    return;
   }
   if(scheduler.getPendingJob(ID)!=null)return;
   scheduler.schedule(new JobInfo.Builder(ID,new ComponentName(ctx,WidgetStatusJob.class))
    .setPeriodic(WidgetRefreshPolicy.PERIOD_MS,WidgetRefreshPolicy.FLEX_MS)
    .setRequiresBatteryNotLow(true).build());
  }catch(RuntimeException ignored){}
 }
 private static boolean hasWidgets(Context ctx){
  AppWidgetManager widget=AppWidgetManager.getInstance(ctx);
  return widget!=null&&(widget.getAppWidgetIds(new ComponentName(ctx,CoverWidget.class)).length>0
   ||widget.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class)).length>0);
 }
 @Override public boolean onStartJob(final JobParameters params){
  if(!WidgetRefreshPolicy.needsAutomaticJob(hasWidgets(this),CoverWidget.batteryMode(this),WidgetStatus.agendaEnabled(this))){
   main.post(new Runnable(){public void run(){sync(WidgetStatusJob.this);}});
   return false;
  }
  current=new Thread(new Runnable(){public void run(){
   final Thread worker=Thread.currentThread();
   try{CoverWidget.refreshAutomatic(WidgetStatusJob.this);}
   finally{
    main.post(new Runnable(){public void run(){
     if(current==worker){current=null;jobFinished(params,false);}
    }});
   }
  }},"Sliver widget status");
  current.start();return true;
 }
 @Override public boolean onStopJob(JobParameters params){
  Thread worker=current;current=null;if(worker!=null)worker.interrupt();
  return false;
 }
}
