package me.arc.sliver.icons;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.util.Xml;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

/** Recognizes installed ADW-format packs without running pack code or touching its files. */
public final class InstalledIconPack {
 public static final String PREF="sliver_icon_pack";
 private static final int MAX_ENTRIES=50000, MAX_EVENTS=300000, MAX_BYTES=8*1024*1024;
 private static final String[] ACTIONS={"org.adw.launcher.THEMES","org.adw.ActivityStarter.THEMES",
  "com.gau.go.launcherex.theme","app.lawnchair.icons.THEMED_ICON"};
 private static String cachedId;
 private static String cachedRevision;
 private static InstalledIconPack cachedPack;
 private final String packageName;
 private final Resources resources;
 private final IconPackMapping<String> mapping;
 public static final class Entry {
  public final String id,label;
  public Entry(String id,String label){this.id=id;this.label=label;}
 }
 private InstalledIconPack(String id,Resources r,IconPackMapping<String> mapping){
  packageName=id;resources=r;this.mapping=mapping;
 }
 public static ArrayList<Entry> discover(Context ctx){
  PackageManager pm=ctx.getPackageManager();
  LinkedHashMap<String,Entry> found=new LinkedHashMap<>();
  for(String action:ACTIONS){
   collect(pm,new Intent(action),found);
  }
  collect(pm,new Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME"),found);
  collect(pm,new Intent(Intent.ACTION_MAIN).addCategory("org.adw.launcher.THEMES"),found);
  found.remove(ctx.getPackageName());
  ArrayList<Entry> sorted=new ArrayList<>(found.values());
  Collator collator=Collator.getInstance();
  sorted.sort(new java.util.Comparator<Entry>(){
   public int compare(Entry a,Entry b){
    int byLabel=collator.compare(a.label,b.label);return byLabel!=0?byLabel:a.id.compareTo(b.id);
   }
  });
  return sorted;
 }
 private static void collect(PackageManager pm,Intent query,LinkedHashMap<String,Entry> into){
  try{
   List<ResolveInfo> results=pm.queryIntentActivities(query,0);
   for(ResolveInfo result:results){
    if(result.activityInfo==null)continue;
    String id=result.activityInfo.packageName;
    if(into.containsKey(id))continue;
    ApplicationInfo app=result.activityInfo.applicationInfo;
    CharSequence name=app==null?null:app.loadLabel(pm);
    into.put(id,new Entry(id,name==null?id:name.toString()));
   }
  }catch(RuntimeException ignored){}
 }
 public static synchronized void invalidate(){
  cachedId=null;cachedRevision=null;cachedPack=null;
 }
 public static String activeRevision(Context ctx){
  String id=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getString(PREF,"");
  if(id==null||id.isEmpty())return "";
  try{return revision(ctx.getPackageManager().getPackageInfo(id,0),id);}
  catch(PackageManager.NameNotFoundException|RuntimeException ignored){return id+":unavailable";}
 }
 private static String revision(PackageInfo info,String id){
  return IconPackRevision.stamp(id,info.getLongVersionCode(),info.lastUpdateTime);
 }
 public static synchronized InstalledIconPack load(Context ctx,String id){
  if(id==null||id.isEmpty())return null;
  PackageManager pm=ctx.getPackageManager();
  try{
   PackageInfo info=pm.getPackageInfo(id,0);
   String revision=revision(info,id);
   if(id.equals(cachedId)&&revision.equals(cachedRevision)&&cachedPack!=null)return cachedPack;
   Resources r=pm.getResourcesForApplication(id);
   IconPackMapping<String> entries=loadMapping(r,id);
   cachedId=id;cachedRevision=revision;
   cachedPack=entries==null||entries.isEmpty()?null:new InstalledIconPack(id,r,entries);
   return cachedPack;
  }catch(PackageManager.NameNotFoundException|RuntimeException ignored){return null;}
 }
 private static IconPackMapping<String> loadMapping(Resources r,String id){
  int resource=r.getIdentifier("appfilter","xml",id);
  if(resource!=0)try(XmlResourceParser parser=r.getXml(resource)){
   IconPackMapping<String> mapping=parse(parser);
   if(!mapping.isEmpty())return mapping;
  }catch(XmlPullParserException|IOException|RuntimeException ignored){}
  try(InputStream input=new Limited(r.getAssets().open("appfilter.xml"))){
   XmlPullParser parser=Xml.newPullParser();
   parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);
   parser.setInput(input,null);
   return parse(parser);
  }catch(XmlPullParserException|IOException|RuntimeException ignored){return null;}
 }
 private static IconPackMapping<String> parse(XmlPullParser parser) throws XmlPullParserException,IOException{
  IconPackMapping<String> result=new IconPackMapping<>();
  int end=0,tags=0;
  for(int e=parser.getEventType();e!=XmlPullParser.END_DOCUMENT&&end++<MAX_EVENTS;e=parser.nextToken()){
   if(e==XmlPullParser.DOCDECL)throw new XmlPullParserException("Icon pack declarations not supported");
   if(e!=XmlPullParser.START_TAG||!"item".equals(parser.getName()))continue;
   if(tags++>=MAX_ENTRIES)break;
   String component=parser.getAttributeValue(null,"component");
   String name=parser.getAttributeValue(null,"drawable");
   if(parser instanceof XmlResourceParser){
    int reference=((XmlResourceParser)parser).getAttributeResourceValue(null,"drawable",0);
    if(reference!=0)name="@"+Integer.toString(reference);
   }
   if(name!=null&&name.length()<=150)result.put(component,name.trim());
  }
  return result;
 }
 int resourceId(ComponentName component){
  if(component==null)return 0;
  String name=mapping.get(component.flattenToString());
  if(name==null||name.isEmpty())return 0;
  try{
   int id;
   if(name.matches("@[0-9]+"))id=Integer.parseInt(name.substring(1));
   else{
    if(name.startsWith("@"))name=name.substring(1);
    boolean mip=name.startsWith("mipmap/");
    if(mip||name.startsWith("drawable/"))name=name.substring(name.indexOf('/')+1);
    if(!name.matches("[A-Za-z0-9_]+"))return 0;
    id=resources.getIdentifier(name,mip?"mipmap":"drawable",packageName);
    if(id==0&&!mip)id=resources.getIdentifier(name,"mipmap",packageName);
   }
   if(id==0||!packageName.equals(resources.getResourcePackageName(id)))return 0;
   String type=resources.getResourceTypeName(id);
   if(!"drawable".equals(type)&&!"mipmap".equals(type))return 0;
   return id;
  }catch(RuntimeException ignored){return 0;}
 }
 public Drawable drawable(ComponentName component){
  int id=resourceId(component);
  if(id==0)return null;
  try{return resources.getDrawableForDensity(id,resources.getDisplayMetrics().densityDpi,null);}
  catch(RuntimeException unavailable){return null;}
 }
 public android.graphics.drawable.Icon remoteIcon(ComponentName component){
  int id=resourceId(component);
  return id==0?null:android.graphics.drawable.Icon.createWithResource(packageName,id);
 }
 private static final class Limited extends FilterInputStream{
  private int remaining=MAX_BYTES;
  Limited(InputStream stream){super(stream);}
  @Override public int read() throws IOException{
   if(remaining<=0)throw new IOException("Icon pack mapping too large");
   int n=super.read();if(n>=0)remaining--;return n;
  }
  @Override public int read(byte[] b,int off,int len) throws IOException{
   if(len==0)return 0;
   if(remaining<=0)throw new IOException("Icon pack mapping too large");
   int n=super.read(b,off,Math.min(len,remaining));if(n>0)remaining-=n;return n;
  }
 }
}
