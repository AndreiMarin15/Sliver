package me.arc.sliver.nowbar;

import me.arc.sliver.GlanceSlot;
import me.arc.sliver.PickUpLaterBridge;
import me.arc.sliver.QuickCapture;
import me.arc.sliver.calendar.CoverIdleEvent;

import android.content.SharedPreferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;

/** A single optional idle card. Note changes revalidate the pin before writing. */
public final class CoverIdleChoice {
 public static final String KEY="direct_cover_idle_card";
 public static final int EVENT=0,POCKET=1,BATTERY=2,PIXEL=3,BLANK=4,PICK_UP_LATER=5;
 public static final String[] LABELS=PickUpLaterBridge.idleLabels();
 private static final Pattern ITEM=Pattern.compile("(?m)^[ \t]*(?:[-*+] +)?\\[([ xX])\\](?:[ \t]+|(?=\r?$))([^\r\n]*)");
 static int choose(int value,boolean legacy){return value>=EVENT&&value<=PICK_UP_LATER?value:legacy?EVENT:BLANK;}
 public static int current(SharedPreferences p){return choose(p.getInt(KEY,-1),p.getBoolean(CoverIdleEvent.KEY,CoverIdleEvent.DEFAULT));}
 public static final class Pocket {
  public final String line,status;
  public final int mark;
  Pocket(String line,String status,int mark){this.line=line;this.status=status;this.mark=mark;}
 }
 public static Pocket pocket(String note){
  if(note==null||note.trim().isEmpty())return null;
  Matcher rows=ITEM.matcher(note);
  int count=0,done=0,mark=-1;
  String first="";
  while(rows.find()){
   String label=rows.group(2).trim();if(label.isEmpty())continue;
   count++;
   if(!" ".equals(rows.group(1)))done++;
   else if(mark<0){mark=rows.start(1);first=label;}
  }
  if(count>0)return new Pocket(mark<0?"All done":first,done+"/"+count+" done",mark);
  String oneline=note.trim().split("\r?\n",2)[0];
  return new Pocket(oneline,"Pinned note",-1);
 }
 static String finish(String note,int expected){
  Pocket state=pocket(note);
  if(state==null||expected<0||state.mark!=expected)return note;
  return note.substring(0,expected)+"x"+note.substring(expected+1);
 }
 public static boolean completePinned(SharedPreferences p,String pin,int mark){
  try{
   if(pin==null||!pin.equals(p.getString(GlanceSlot.PIN,"")))return false;
   JSONArray notes=new JSONArray(p.getString(QuickCapture.NOTES,"[]"));
   int index=GlanceSlot.index(notes,pin);
   if(index<0)return false;
   String original=notes.optString(index,""),updated=finish(original,mark);
   if(original.equals(updated))return false;
   notes.put(index,updated);
   p.edit().putString(QuickCapture.NOTES,notes.toString()).putString(GlanceSlot.PIN,GlanceSlot.hash(updated)).apply();
   return true;
  }catch(org.json.JSONException|RuntimeException unavailable){return false;}
 }
 private CoverIdleChoice(){}
}
