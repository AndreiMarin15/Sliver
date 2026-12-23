package me.arc.sliver.appearance;

import me.arc.sliver.R;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorSpace;
import android.graphics.ImageDecoder;
import android.graphics.ImageDecoder.ImageInfo;
import android.graphics.ImageDecoder.Source;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Size;
import android.view.View;
import android.widget.RemoteViews;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/** Private, bounded photo for the stock cover widget only, not the system wallpaper. */
public final class WidgetWallpaper {
 public static final int MAX_EDGE=320;
 private static final String NAME="sliver-widget-photo.png";
 private static Bitmap cached;
 public static synchronized void invalidateBackupCache(){cached=null;}
 private WidgetWallpaper(){}

 public static Bitmap decode(Context context,Uri uri) throws IOException{
  if(uri==null||!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()))throw new IOException("No local photo selected");
  return decode(ImageDecoder.createSource(context.getContentResolver(),uri));
 }

 private static Bitmap decode(Source source) throws IOException{
  return ImageDecoder.decodeBitmap(source,new ImageDecoder.OnHeaderDecodedListener(){
   @Override public void onHeaderDecoded(ImageDecoder decoder,ImageInfo info,Source input){
    Size size=info.getSize();
    int width=size.getWidth(),height=size.getHeight();
    int edge=Math.max(width,height);
    if(edge>MAX_EDGE){
     int smallWidth=Math.max(1,(int)Math.round((double)width*MAX_EDGE/edge));
     int smallHeight=Math.max(1,(int)Math.round((double)height*MAX_EDGE/edge));
     decoder.setTargetSize(smallWidth,smallHeight);
    }
    // Bound software parcel memory to 320*320*4 bytes, even for a wide-gamut input.
    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
   }
  });
 }

 private static AtomicFile file(Context ctx){return new AtomicFile(new File(ctx.getFilesDir(),NAME));}

 public static synchronized Bitmap load(Context context){
  if(cached!=null&&!cached.isRecycled())return cached;
  AtomicFile store=file(context);
  // openRead restores the previous complete photo if a prior save was interrupted.
  try(FileInputStream stream=store.openRead()){
   BitmapFactory.Options options=new BitmapFactory.Options();
   options.inPreferredConfig=Bitmap.Config.ARGB_8888;
   cached=BitmapFactory.decodeStream(stream,null,options);
   return cached;
  }catch(IOException|RuntimeException unavailable){return null;}
 }

 public static synchronized boolean save(Context context,Bitmap photo){
  if(photo==null||photo.isRecycled()||Math.max(photo.getWidth(),photo.getHeight())>MAX_EDGE||
     photo.getConfig()==Bitmap.Config.HARDWARE)return false;
  AtomicFile store=file(context);
  FileOutputStream os=null;
  try{
   os=store.startWrite();
   if(!photo.compress(Bitmap.CompressFormat.PNG,100,os)){store.failWrite(os);return false;}
   store.finishWrite(os);
   cached=photo;
   return true;
  }catch(IOException|RuntimeException problem){
   if(os!=null)store.failWrite(os);
   return false;
  }
 }

 public static int alphaForPercent(int percent){return (Math.max(0,Math.min(100,percent))*255+50)/100;}
 /** Invoke for full cover updates only. Zero clears any old photo without loading it. */
 public static void apply(Context context,RemoteViews views,int opacity){
  int alpha=alphaForPercent(opacity);
  Bitmap photo=alpha==0?null:load(context);
  views.setImageViewBitmap(R.id.widget_cover_photo,photo);
  views.setViewVisibility(R.id.widget_cover_photo,photo==null?View.GONE:View.VISIBLE);
  if(photo!=null)views.setInt(R.id.widget_cover_photo,"setImageAlpha",alpha);
 }
}
