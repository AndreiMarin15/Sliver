package me.arc.sliver;

import me.arc.sliver.calendar.CoverEvent;
import me.arc.sliver.widget.WidgetStatus;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract.Instances;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;

/** One user-initiated read, shared with nobody and discarded when the popup closes. */
final class DirectCoverAgenda {
 static ArrayList<CoverEvent> read(Context c,boolean titles){
  if(!LabNotifications.unlocked(c)||!WidgetStatus.agendaEnabled(c))return null;
  ZoneId zone=ZoneId.systemDefault();
  LocalDate day=LocalDate.now(zone),last=day.plusDays(7);
  long start=day.atStartOfDay(zone).toInstant().toEpochMilli();
  long utc=day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
  long end=last.atStartOfDay(zone).toInstant().toEpochMilli();
  long utcEnd=last.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
  Uri.Builder uri=Instances.CONTENT_URI.buildUpon();
  ContentUris.appendId(uri,Math.min(start,utc));ContentUris.appendId(uri,Math.max(end,utcEnd));
  String[] columns=titles?new String[]{Instances.BEGIN,Instances.END,Instances.ALL_DAY,Instances.EVENT_ID,Instances.TITLE}:
   new String[]{Instances.BEGIN,Instances.END,Instances.ALL_DAY};
  ArrayList<CoverEvent> events=new ArrayList<>();
  try(Cursor rows=c.getContentResolver().query(uri.build(),columns,Instances.VISIBLE+"=1",null,Instances.BEGIN+" ASC")){
   if(rows==null)return null;
   long now=System.currentTimeMillis();
   while(events.size()<60&&rows.moveToNext()){
    long from=rows.getLong(0),to=rows.getLong(1);boolean all=rows.getInt(2)!=0;
    if(all?(to<=utc||from>=utcEnd):(Math.max(from,to)<now||from>=end))continue;
    events.add(new CoverEvent(titles?rows.getLong(3):-1,from,to,all,titles?rows.getString(4):null));
   }
   return events;
  }catch(RuntimeException unavailable){return null;}
 }
 private DirectCoverAgenda(){}
}
