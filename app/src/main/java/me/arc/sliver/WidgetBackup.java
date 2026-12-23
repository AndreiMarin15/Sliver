package me.arc.sliver;

import me.arc.sliver.appearance.ScrubBackdrop;
import me.arc.sliver.appearance.WidgetWallpaper;
import me.arc.sliver.backup.BackupArchive;
import me.arc.sliver.settings.FirstRunGate;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;

final class WidgetBackup {
 private static final int LIMIT=12*1024*1024;
 private static SharedPreferences prefs(Context a){return a.getSharedPreferences("sliver",Context.MODE_PRIVATE);}
 private static AtomicFile file(Context a,String name){return new AtomicFile(new File(a.getFilesDir(),name));}

 private static Map<String,byte[]> snapshot(Context a)throws IOException {
  Map<String,byte[]> assets=new LinkedHashMap<>();int total=0;
  File[] paths=a.getFilesDir().listFiles();
  if(paths==null)throw new IOException("Cannot read local storage");
  for(File path:paths)if(path.isFile()&&BackupArchive.asset(path.getName())){
   if(assets.size()>=256)throw new IOException("Too many assets");
   try(InputStream in=file(a,path.getName()).openRead()){
    byte[] bytes=BackupArchive.bounded(in,Math.min(BackupArchive.assetLimit(path.getName()),LIMIT-total));total+=bytes.length;
    assets.put(path.getName(),bytes);
   }
  }
  return assets;
 }
 static synchronized void save(Context a,Uri destination)throws IOException{
  BackupArchive.Data data=new BackupArchive.Data(new LinkedHashMap<String,Object>(prefs(a).getAll()),snapshot(a));
  ByteArrayOutputStream built=new ByteArrayOutputStream();BackupArchive.write(built,data);
  try(OutputStream out=a.getContentResolver().openOutputStream(destination,"wt")){
   if(out==null)throw new IOException("Cannot open backup destination");
   built.writeTo(out);
  }
 }
 static BackupArchive.Data inspect(Context a,Uri source)throws IOException{
  BackupArchive.Data data;
  try(InputStream in=a.getContentResolver().openInputStream(source)){
   if(in==null)throw new IOException("Cannot read backup file");
   data=BackupArchive.read(in);
  }
  for(Map.Entry<String,byte[]> entry:data.assets.entrySet()){
   String name=entry.getKey();byte[] bytes=entry.getValue();
   BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
   int size=DirectCoverWallpaper.SOURCE.equals(name)?DirectCoverWallpaper.EDGE:
    name.startsWith("cover-icon-")?72:WidgetWallpaper.MAX_EDGE;
   String mime=name.endsWith(".jpg")?"image/jpeg":"image/png";
   if(!mime.equals(bounds.outMimeType)||bounds.outWidth<1||bounds.outHeight<1||bounds.outWidth>size||bounds.outHeight>size)
    throw new IOException("Unsupported backup image");
   Bitmap decoded=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
   if(decoded==null)throw new IOException("Invalid backup image");
   decoded.recycle();
  }
  return data;
 }
 private static void replace(AtomicFile file,byte[] bytes)throws IOException{
  if(bytes==null){file.delete();if(file.getBaseFile().exists())throw new IOException("Could not replace image");return;}
  FileOutputStream stream=file.startWrite();
  try{stream.write(bytes);stream.getFD().sync();file.finishWrite(stream);}
  catch(IOException|RuntimeException error){file.failWrite(stream);throw error;}
 }
 @SuppressWarnings("unchecked")
 private static boolean writePrefs(SharedPreferences p,Map<String,?> data,boolean complete){
  SharedPreferences.Editor e=p.edit();
  for(String key:BackupArchive.preferenceKeys()){
   Object v=data.get(key);
   if(v instanceof String)e.putString(key,(String)v);
   else if(v instanceof Boolean)e.putBoolean(key,(Boolean)v);
   else if(v instanceof Integer)e.putInt(key,(Integer)v);
   else if(v instanceof Set)e.putStringSet(key,(Set<String>)v);
   else e.remove(key);
  }
  if(complete)e.putBoolean(FirstRunGate.COMPLETE,true);
  else if(data.get(FirstRunGate.COMPLETE) instanceof Boolean)e.putBoolean(FirstRunGate.COMPLETE,(Boolean)data.get(FirstRunGate.COMPLETE));
  else e.remove(FirstRunGate.COMPLETE);
  return e.commit();
 }
 static synchronized void restore(Context a,BackupArchive.Data data)throws IOException{
  Map<String,byte[]> previous=snapshot(a);
  SharedPreferences p=prefs(a);Map<String,?> prior=p.getAll();
  LinkedHashSet<String> names=new LinkedHashSet<>(previous.keySet());names.addAll(data.assets.keySet());
  ArrayList<String> attempted=new ArrayList<>();
  boolean prefWrite=false;
  try{
   for(String name:names){
    if(Arrays.equals(previous.get(name),data.assets.get(name)))continue;
    attempted.add(name);replace(file(a,name),data.assets.get(name));
   }
   prefWrite=true;
   if(!writePrefs(p,data.prefs,true))throw new IOException("Cannot save preferences");
  }catch(IOException|RuntimeException failure){
   for(String name:attempted)try{replace(file(a,name),previous.get(name));}catch(IOException|RuntimeException ignored){}
   if(prefWrite)writePrefs(p,prior,false);
   throw failure;
  }finally{
   WidgetWallpaper.invalidateBackupCache();ScrubBackdrop.invalidateBackupCache();DirectCoverWallpaper.invalidateBackupCache();
  }
 }
}
