package me.arc.sliver.appearance;

import me.arc.sliver.R;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AtomicFile;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public final class ScrubBackdrop {
 public static final String ENABLED="scrub_use_photo",STRENGTH="scrub_photo_strength";
 public static final int DEFAULT_STRENGTH=55;
 private static Bitmap cache;
 public static synchronized void invalidateBackupCache(){cache=null;}
 private static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),"scrub-bg.jpg"));}
 public static synchronized Bitmap load(Context c){
  if(cache!=null)return cache;
  try(FileInputStream in=file(c).openRead()){cache=BitmapFactory.decodeStream(in);return cache;}
  catch(RuntimeException|java.io.IOException missing){return null;}
 }
 public static synchronized boolean save(Context c,Bitmap photo){
  if(photo==null)return false;
  AtomicFile file=file(c);FileOutputStream out=null;
  try{
   out=file.startWrite();
   if(!photo.compress(Bitmap.CompressFormat.JPEG,88,out)){file.failWrite(out);return false;}
   file.finishWrite(out);cache=photo;return true;
  }catch(RuntimeException|java.io.IOException error){if(out!=null)file.failWrite(out);return false;}
 }
 public static void attachPalette(Context ctx,FrameLayout frame,ScrubPalette palette,boolean followCover){
  Context app=ctx.getApplicationContext();
  SharedPreferences prefs=app.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  frame.setBackground(drawable(ctx,palette,null,0));
  // A matching quick entry uses the widget photo; other entries keep the dedicated scrub photo.
  boolean widgetPhoto=followCover&&prefs.getInt(SliverTheme.COVER_KEY,0)==SliverTheme.PHOTO;
  if(followCover&&!widgetPhoto)return;
  if(!followCover&&!prefs.getBoolean(ENABLED,false))return;
  final int strength=widgetPhoto?prefs.getInt(SliverTheme.OPACITY_KEY,100):prefs.getInt(STRENGTH,DEFAULT_STRENGTH);
  if(strength<=0)return;
  final java.lang.ref.WeakReference<FrameLayout> target=new java.lang.ref.WeakReference<>(frame);
  new Thread(new Runnable(){public void run(){
   final Bitmap bitmap=widgetPhoto?WidgetWallpaper.load(app):load(app);
   final FrameLayout view=target.get();
   if(bitmap!=null&&view!=null)view.post(new Runnable(){public void run(){
    if(view.isAttachedToWindow())view.setBackground(drawable(ctx,palette,bitmap,strength));
   }});
  }},"Sliver scrub photo").start();
 }
 public static Drawable drawable(Context ctx,ScrubPalette palette,Bitmap photo,int strength){
  if(photo!=null&&strength>0)return new Photo(palette.base,photo,palette.photoAlpha(strength));
  Drawable base=new android.graphics.drawable.ColorDrawable(palette.base);
  if(palette.artwork!=0)return new android.graphics.drawable.LayerDrawable(new Drawable[]{base,ctx.getDrawable(palette.artwork)});
  if(!palette.orbit)return base;
  return new android.graphics.drawable.LayerDrawable(new Drawable[]{base,ctx.getDrawable(R.drawable.scrub_orbit_soft)});
 }
 private static final class Photo extends Drawable {
  final int color;final Bitmap photo;
  final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
  final RectF destination=new RectF();
  Photo(int color,Bitmap photo,int alpha){
   this.color=color;this.photo=photo;
   paint.setAlpha(alpha);
  }
  @Override public void draw(Canvas c){
   Rect b=getBounds();if(b.isEmpty())return;
   int save=c.save();c.clipRect(b);c.drawColor(color);
   if(photo!=null){
    float scale=Math.max(b.width()/(float)photo.getWidth(),b.height()/(float)photo.getHeight());
    float halfW=photo.getWidth()*scale/2f,halfH=photo.getHeight()*scale/2f;
    destination.set(b.exactCenterX()-halfW,b.exactCenterY()-halfH,b.exactCenterX()+halfW,b.exactCenterY()+halfH);
    c.drawBitmap(photo,null,destination,paint);
   }
   c.restoreToCount(save);
  }
  @Override public void setAlpha(int alpha){}
  @Override public void setColorFilter(ColorFilter filter){}
  @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 }
}
