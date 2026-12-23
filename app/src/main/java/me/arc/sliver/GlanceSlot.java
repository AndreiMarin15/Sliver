package me.arc.sliver;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Stores a fingerprint, not a second copy of a note. Never renders note content on a lockable widget. */
public final class GlanceSlot {
 public static final String DIRECT_NOTE="direct_cover_note_under_agenda",DIRECT_NOTICES="direct_cover_notices_under_agenda";
 static final String NOTICE_BUTTON_LABEL="Notification count button";
 public static final String MODE="cover_glance_mode",PIN="cover_glance_note",OPEN="cover_glance_open";
 static final int EVENT=0,NOTE=1,CHECKLIST=2,HIDE=3;
 static final String[] LABELS={"Next event","Pinned note","Checklist progress","Hide"};
 private static final Pattern TASKS=Pattern.compile("(?m)^[ \\t]*(?:[-*+] +)?\\[([ xX])\\](?: +|$)");
 private GlanceSlot(){}
 static int mode(SharedPreferences p){return Math.max(EVENT,Math.min(HIDE,p.getInt(MODE,EVENT)));}
 static int mode(Context c){return mode(c.getSharedPreferences("sliver",Context.MODE_PRIVATE));}
 public static String hash(String value){
  if(value==null||value.isEmpty())return "";
  try{
   byte[] digest=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
   StringBuilder out=new StringBuilder(64);
   for(byte b:digest){
    out.append(Character.forDigit((b&255)>>>4,16));out.append(Character.forDigit(b&15,16));
   }
   return out.toString();
  }catch(java.security.NoSuchAlgorithmException missing){return "";}
 }
 public static int index(JSONArray notes,String pin){
  if(pin==null||!pin.matches("[0-9a-f]{64}"))return -1;
  for(int i=0;i<Math.min(48,notes.length());i++)if(pin.equals(hash(notes.optString(i,""))))return i;
  return -1;
 }
 static String pin(SharedPreferences prefs){
  try{
   JSONArray notes=new JSONArray(prefs.getString(QuickCapture.NOTES,"[]"));
   int i=index(notes,prefs.getString(PIN,""));
   return i<0?null:notes.optString(i,"");
  }catch(org.json.JSONException|RuntimeException bad){return null;}
 }
 static String secondary(int mode,String pinned){
  if(pinned==null)return "Choose a note";
  if(mode==NOTE){
   int n=pinned.split("\\r\\n|\\n|\\r",-1).length;
   return n+(n==1?" line":" lines");
  }
  Matcher list=TASKS.matcher(pinned);int all=0,done=0;
  while(list.find()){all++;if(!" ".equals(list.group(1)))done++;}
  return all==0?"No items":done+"/"+all+" done";
 }
 static boolean noteMode(Context c){int style=mode(c);return style==NOTE||style==CHECKLIST;}
 static void edited(Context c){if(noteMode(c))CoverWidget.refreshGlance(c);}
}
