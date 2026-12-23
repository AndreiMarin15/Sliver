package me.arc.sliver;

import me.arc.sliver.calendar.CoverEvent;
import me.arc.sliver.calendar.CoverEventActions;
import me.arc.sliver.widget.WidgetStatus;

import android.content.ContentUris;
import android.content.Context;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Events;
import android.provider.CalendarContract.Instances;

/** The inline preview reads only the exact, visible occurrence after a tap. */
final class CoverInlineEvent {
 final CoverEvent event;
 final CoverEventActions shortcuts;
 private CoverInlineEvent(CoverEvent event,CoverEventActions shortcuts){this.event=event;this.shortcuts=shortcuts;}
 static boolean matches(long id,long begin,long currentId,long currentBegin){
  return id>0&&begin>0&&id==currentId&&begin==currentBegin;
 }
 static CoverInlineEvent read(Context c,long id,long begin,boolean revealTitle,boolean includeActions){
  if(!LabNotifications.unlocked(c)||!WidgetStatus.agendaEnabled(c)||!matches(id,begin,id,begin))return null;
  Uri.Builder u=Instances.CONTENT_URI.buildUpon();
  ContentUris.appendId(u,begin);ContentUris.appendId(u,begin+60000);
  java.util.ArrayList<String> projection=new java.util.ArrayList<>();
  projection.add(Instances.END);projection.add(Instances.ALL_DAY);
  if(revealTitle)projection.add(Instances.TITLE);
  if(includeActions){projection.add(Events.EVENT_LOCATION);projection.add(Events.DESCRIPTION);}
  try(Cursor row=c.getContentResolver().query(u.build(),projection.toArray(new String[0]),
   Instances.EVENT_ID+"=? AND "+Instances.BEGIN+"=? AND "+Instances.VISIBLE+"=1",
   new String[]{Long.toString(id),Long.toString(begin)},null)){
   if(row==null||!row.moveToFirst()||!LabNotifications.unlocked(c)||!WidgetStatus.agendaEnabled(c))return null;
   int actionAt=revealTitle?3:2;
   return new CoverInlineEvent(new CoverEvent(id,begin,row.getLong(0),row.getInt(1)!=0,revealTitle?row.getString(2):null),
    includeActions?new CoverEventActions(row.getString(actionAt),row.getString(actionAt+1)):null);
  }catch(RuntimeException unavailable){return null;}
 }
 /**
  * Open the ordinary Calendar launcher activity. The event deep-link may point
  * to an activity that One UI restricts separately from the app on the cover.
  */
 static Intent calendarLauncher(Context c,int display){
  PackageManager pm=c.getPackageManager();
  java.util.LinkedHashSet<String> packages=new java.util.LinkedHashSet<>();
  try{
   ResolveInfo preferred=pm.resolveActivity(new Intent(Intent.ACTION_VIEW,CalendarContract.Events.CONTENT_URI),
    PackageManager.MATCH_DEFAULT_ONLY);
   if(preferred!=null&&preferred.activityInfo!=null&&!"android".equals(preferred.activityInfo.packageName))
    packages.add(preferred.activityInfo.packageName);
  }catch(RuntimeException unavailable){}
  packages.add("com.samsung.android.calendar");
  packages.add("com.google.android.calendar");
  packages.add("com.android.calendar");
  for(String pkg:packages)try{
   Intent in=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
   for(ResolveInfo r:pm.queryIntentActivities(in,0)){
    if(r.activityInfo==null||!pkg.equals(r.activityInfo.packageName))continue;
    Intent launch=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
     .setComponent(new ComponentName(pkg,r.activityInfo.name))
     .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    if(DirectCoverDisplay.canLaunch(c,launch,display))return launch;
   }
  }catch(RuntimeException unavailable){}
  return null;
 }
 Intent action(String type){
  if(shortcuts==null)return null;
  if("join".equals(type)&&shortcuts.meeting!=null)return new Intent(Intent.ACTION_VIEW,Uri.parse(shortcuts.meeting));
  if("map".equals(type)&&!shortcuts.location.isEmpty())
   return new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(shortcuts.location)));
  return null;
 }
}
