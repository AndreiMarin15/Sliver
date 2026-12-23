package me.arc.sliver.notifications;

import android.app.Notification;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;

/** Embedded Big Picture payload only; never opens provider, resource, or network data. */
public final class NoticePicture {
 private static final int INPUT_EDGE=4096,INPUT_BYTES=16*1024*1024;
 public static final int THUMB_EDGE=128,FULL_EDGE=768;
 public static final int THUMB_LIMIT=24;
 private NoticePicture(){}
 static int fit(int side,int longSide,int capped){
  if(side<=0||longSide<=0||capped<=0)return 0;
  return longSide<=capped?side:Math.max(1,Math.round((float)side*capped/longSide));
 }
 public static Bitmap bitmap(Context context,Notification notice,int limit){
  if(notice==null||notice.visibility==Notification.VISIBILITY_SECRET||notice.extras==null)return null;
  try{
   Bundle extras=notice.extras;
   Parcelable raw=extras.getParcelable(Notification.EXTRA_PICTURE);
   Bitmap source=raw instanceof Bitmap?(Bitmap)raw:null;
   if(source==null&&Build.VERSION.SDK_INT>=31){
    Parcelable embedded=extras.getParcelable(Notification.EXTRA_PICTURE_ICON);
    if(embedded instanceof Icon&&((Icon)embedded).getType()==Icon.TYPE_BITMAP){
     Drawable drawable=((Icon)embedded).loadDrawable(context);
     if(drawable instanceof BitmapDrawable)source=((BitmapDrawable)drawable).getBitmap();
    }
   }
   if(source==null||source.isRecycled()||source.getAllocationByteCount()>INPUT_BYTES)return null;
   int w=source.getWidth(),h=source.getHeight(),longSide=Math.max(w,h);
   if(w<1||h<1||longSide>INPUT_EDGE)return null;
   int capped=Math.min(FULL_EDGE,Math.max(1,limit));
   return longSide<=capped?source:Bitmap.createScaledBitmap(source,fit(w,longSide,capped),fit(h,longSide,capped),true);
  }catch(RuntimeException malformed){return null;}
 }
}
