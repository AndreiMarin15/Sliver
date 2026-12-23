package me.arc.sliver.icons;

import me.arc.sliver.appearance.WidgetWallpaper;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;

/** Bounded app icon art chosen by the owner. Never reads another launcher's settings. */
public final class AppIconOverrides {
 private AppIconOverrides(){}
 private static AtomicFile file(Context context,ComponentName app){
  try{
   byte[] digest=MessageDigest.getInstance("SHA-256").digest(app.flattenToString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
   StringBuilder name=new StringBuilder("cover-icon-");
   for(byte b:digest){name.append(Character.forDigit((b>>>4)&15,16));name.append(Character.forDigit(b&15,16));}
   return new AtomicFile(new File(context.getFilesDir(),name+".png"));
  }catch(java.security.NoSuchAlgorithmException missing){throw new IllegalStateException(missing);}
 }
 public static synchronized BitmapDrawable drawable(Context context,ComponentName app){
  if(app==null)return null;
  AtomicFile saved=file(context,app);
  if(!saved.getBaseFile().exists())return null;
  try(InputStream input=saved.openRead()){
   Bitmap bitmap=BitmapFactory.decodeStream(input);
   return bitmap==null?null:new BitmapDrawable(context.getResources(),bitmap);
  }catch(IOException|RuntimeException unavailable){return null;}
 }
 public static boolean exists(Context context,ComponentName app){return file(context,app).getBaseFile().exists();}
 public static synchronized int count(Context context){return IconOverrideFiles.count(context.getFilesDir());}
 public static synchronized IconOverrideFiles.Result clearAll(Context context){return IconOverrideFiles.clear(context.getFilesDir());}

 public static synchronized boolean save(Context context,ComponentName app,Bitmap selected){
  AtomicFile target=file(context,app);
  if(selected==null){target.delete();return !target.getBaseFile().exists();}
  int edge=Math.max(selected.getWidth(),selected.getHeight());
  if(edge<=0||edge>WidgetWallpaper.MAX_EDGE||selected.isRecycled())return false;
  final int size=72;
  float scale=(float)size/edge,width=selected.getWidth()*scale,height=selected.getHeight()*scale;
  float left=(size-width)/2f,top=(size-height)/2f;
  Bitmap thumbnail=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
  new Canvas(thumbnail).drawBitmap(selected,null,new RectF(left,top,left+width,top+height),new Paint(Paint.FILTER_BITMAP_FLAG));
  FileOutputStream output=null;
  try{
   output=target.startWrite();
   if(!thumbnail.compress(Bitmap.CompressFormat.PNG,100,output)){target.failWrite(output);return false;}
   target.finishWrite(output);return true;
  }catch(IOException|RuntimeException unavailable){
   if(output!=null)target.failWrite(output);return false;
  }finally{thumbnail.recycle();}
 }
}
