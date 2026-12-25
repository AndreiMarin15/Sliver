package me.arc.sliver.cover;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageEventsQuery;
import android.os.Build;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import java.util.HashSet;
import android.os.Process;

/** Foreground-only decisions for the visible cover; no names or usage history are retained. */
public final class DirectCoverReturn {
 private long from,lastWall;
 private long externalSince,externalWall;
 private final boolean overview;
 private final HashSet<ComponentName> secondaryHomes=new HashSet<>();
 public DirectCoverReturn(Context c,long since,boolean overview){
  this.overview=overview;lastWall=externalSince=externalWall=since;from=DirectCoverHomePolicy.usageStart(since,overview);
  try{
   Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_SECONDARY_HOME);
   for(ResolveInfo r:c.getPackageManager().queryIntentActivities(i,0)){
    if(r.activityInfo==null||r.activityInfo.applicationInfo==null)continue;
    int flags=r.activityInfo.applicationInfo.flags;
    if((flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0)
     secondaryHomes.add(new ComponentName(r.activityInfo.packageName,r.activityInfo.name));
   }
  }catch(RuntimeException ignored){}
 }

 public static boolean granted(Context c){
  AppOpsManager a=c.getSystemService(AppOpsManager.class);
  if(a==null)return false;
  try{return a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;}
  catch(RuntimeException e){return false;}
 }
 public long externalForeground(Context context){
  UsageStatsManager usage=context.getSystemService(UsageStatsManager.class);
  if(usage==null)return -1;
  long end=System.currentTimeMillis();
  if(end<externalWall)externalSince=end;
  externalWall=end;
  try{
   long begin=Math.max(externalSince,end-3000);
   if(begin>=end)return -1;
   UsageEvents events=Build.VERSION.SDK_INT>=35
    ?usage.queryEvents(new UsageEventsQuery.Builder(begin,end).setEventTypes(UsageEvents.Event.ACTIVITY_RESUMED).build())
    :usage.queryEvents(begin,end);
   if(events==null)return -1;
   long latest=begin;boolean yield=false;
   UsageEvents.Event e=new UsageEvents.Event();
   while(events.hasNextEvent()){
    if(!events.getNextEvent(e))break;
    if(e.getEventType()!=UsageEvents.Event.ACTIVITY_RESUMED||e.getTimeStamp()<latest)continue;
    latest=e.getTimeStamp();
    yield=DirectCoverHomePolicy.yieldToExternal(latest>=externalSince,isHome(e),e.getPackageName(),e.getClassName());
   }
   // Allow delayed event delivery, but never read before this visible session.
   return yield?latest:-1;
  }catch(RuntimeException ignored){return -1;}
 }
 private boolean isHome(UsageEvents.Event e){
  String pkg=e.getPackageName(),cls=e.getClassName();
  return DirectCoverHomePolicy.isCoverHome(pkg,cls)
   ||(pkg!=null&&cls!=null&&!DirectCoverHomePolicy.isOverviewActivity(cls)&&secondaryHomes.contains(new ComponentName(pkg,cls)));
 }
 public boolean sawHome(Context context){
  UsageStatsManager usage=context.getSystemService(UsageStatsManager.class);
  if(usage==null)return false;
  long end=System.currentTimeMillis();
  if(end<lastWall){
   // A clock correction starts a new window instead of waiting for old wall time.
   from=DirectCoverHomePolicy.usageStart(end,overview);
  }
  lastWall=end;
  if(end<from)return false;
  try{
   UsageEvents events=Build.VERSION.SDK_INT>=35
    ?usage.queryEvents(new UsageEventsQuery.Builder(from,end).setEventTypes(UsageEvents.Event.ACTIVITY_RESUMED).build())
    :usage.queryEvents(from,end);
   if(events==null)return false;
   UsageEvents.Event e=new UsageEvents.Event();
   long latest=from;
   boolean home=false;
   while(events.hasNextEvent()){
    if(!events.getNextEvent(e))break;
    if(e.getEventType()!=UsageEvents.Event.ACTIVITY_RESUMED||e.getTimeStamp()<latest)continue;
    latest=e.getTimeStamp();
    home=isHome(e);
   }
   // Keep a short overlap for delayed OEM events, never store a package or class.
   from=Math.max(from,end-1800);
   return home;
  }catch(RuntimeException ignored){return false;}
 }
}
