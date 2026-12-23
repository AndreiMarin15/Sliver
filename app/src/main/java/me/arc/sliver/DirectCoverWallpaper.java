package me.arc.sliver;

import me.arc.sliver.appearance.DirectCoverWallpapers;
import me.arc.sliver.appearance.ScrubBackdrop;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverTheme;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorSpace;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Size;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;

/** App-private, static photo for Direct Cover. Never writes Samsung's wallpaper or widget art. */
public final class DirectCoverWallpaper {
 public static final String DIM_ENABLED="direct_cover_photo_dim_enabled";
 public static final String SELECTED="direct_cover_wallpaper_source";
 public static final String STRENGTH="direct_cover_photo_strength";
 static final int DEFAULT_STRENGTH=85;
 static final int EDGE=1536;
 public static final String SOURCE="sliver-direct-cover.jpg";
 private static int generation;
 private static Bitmap cache,innerCache;
 private static int innerRevision;
 private DirectCoverWallpaper(){}
 private static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),InnerSurface.is(c)?"sliver-inner-home.jpg":SOURCE));}
 static boolean exists(Context c){return file(c).getBaseFile().isFile();}
 static int selected(Context c){
  int stored=c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt(SELECTED,-1);
  return DirectCoverWallpapers.resolve(stored,stored!=DirectCoverWallpapers.THEME&&!DirectCoverWallpapers.art(stored)&&exists(c));
 }
 static int strength(Context c){
  return bounded(c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt(STRENGTH,DEFAULT_STRENGTH));
 }
 static boolean dimEnabled(Context c){
  return c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(DIM_ENABLED,false);
 }
 private static int dimPercent(Context c){return dimEnabled(c)?100-strength(c):0;}
 static int bounded(int s){return Math.max(0,Math.min(100,s));}
 static ScrubPalette palette(Context c){
  android.content.SharedPreferences p=c.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  return ScrubPalette.resolve(SliverTheme.surface(p.getInt(SliverTheme.SURFACE_KEY,0)),
   p.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),p.getInt(SliverTheme.COVER_KEY,0),
   p.getInt(SliverTheme.OPACITY_KEY,100),true);
 }
 static Bitmap decode(Context c,Uri uri)throws IOException{
  if(uri==null||!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()))throw new IOException("Missing photo");
  return ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(decoder,info,source)->{
   Size size=info.getSize();int w=size.getWidth(),h=size.getHeight(),e=Math.max(w,h);
   if(e>EDGE)decoder.setTargetSize(Math.max(1,Math.round(w*(float)EDGE/e)),Math.max(1,Math.round(h*(float)EDGE/e)));
   decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
   decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
  });
 }
 static synchronized Bitmap load(Context c){
  Bitmap cached=InnerSurface.is(c)?innerCache:cache;if(cached!=null&&!cached.isRecycled())return cached;
  try(FileInputStream in=file(c).openRead()){Bitmap result=BitmapFactory.decodeStream(in);if(InnerSurface.is(c))innerCache=result;else cache=result;return result;}
  catch(IOException|RuntimeException unavailable){return null;}
 }
 static synchronized boolean save(Context c,Bitmap bitmap){
  if(bitmap==null||bitmap.isRecycled()||Math.max(bitmap.getWidth(),bitmap.getHeight())>EDGE||bitmap.getConfig()==Bitmap.Config.HARDWARE)return false;
  AtomicFile file=file(c);FileOutputStream out=null;
  try{
   out=file.startWrite();
   if(!bitmap.compress(Bitmap.CompressFormat.JPEG,91,out)){file.failWrite(out);return false;}
   file.finishWrite(out);if(InnerSurface.is(c)){innerCache=bitmap;innerRevision++;}else{cache=bitmap;generation++;}return true;
  }catch(IOException|RuntimeException failed){if(out!=null)file.failWrite(out);return false;}
 }
 static synchronized void clear(Context c){file(c).delete();if(InnerSurface.is(c)){innerCache=null;innerRevision++;}else{cache=null;generation++;}}
 static synchronized void invalidateBackupCache(){cache=null;innerCache=null;generation++;innerRevision++;}
 private static synchronized int revision(Context c){return InnerSurface.is(c)?innerRevision:generation;}
 private static synchronized Bitmap ready(Context c){Bitmap bitmap=InnerSurface.is(c)?innerCache:cache;return bitmap!=null&&!bitmap.isRecycled()?bitmap:null;}

 static void preview(Context c,FrameLayout frame,ScrubPalette p,int source,Bitmap bitmap,int dimPercent){
  int surface=c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt(SliverTheme.SURFACE_KEY,0);
  int art=source==DirectCoverWallpapers.THEME?DirectCoverWallpapers.studioArt(surface):source;
  Drawable background=DirectCoverWallpapers.art(art)?DirectCoverWallpapers.drawable(art,p.light):
   source==DirectCoverWallpapers.PHOTO&&bitmap!=null?new CoverPhoto(p.base,bitmap,bounded(dimPercent)):
   new ThemeFrame(p.base,ScrubBackdrop.drawable(c,p,null,0));
  frame.setBackground(background);
 }
 static void apply(Context context,FrameLayout frame,ScrubPalette palette){
  Context app=InnerSurface.is(context)?context:context.getApplicationContext();
  final int source=selected(app);
  final int dim=dimPercent(app);
  final boolean isPhoto=source==DirectCoverWallpapers.PHOTO;
  final Bitmap ready=isPhoto?ready(app):null;
  preview(context,frame,palette,source,ready,dim);
  if(!isPhoto||ready!=null)return;
  final int expected=revision(app);
  final WeakReference<FrameLayout> ref=new WeakReference<>(frame);
  new Thread(()->{
   Bitmap bitmap=load(app);
   FrameLayout view=ref.get();
   if(bitmap!=null&&view!=null)view.post(()->{
    if(view.isAttachedToWindow()&&expected==revision(app)&&source==selected(app)&&dim==dimPercent(app))
     preview(view.getContext(),view,palette,source,bitmap,dim);
   });
  },"Sliver Direct Cover wallpaper").start();
 }
 /** Direct Cover is an opaque window even when the theme artwork itself is translucent. */
 private static final class ThemeFrame extends Drawable {
  private final int base;
  private final Drawable artwork;
  ThemeFrame(int base,Drawable artwork){this.base=base|0xff000000;this.artwork=artwork;}
  @Override protected void onBoundsChange(Rect bounds){artwork.setBounds(bounds);}
  @Override public void draw(Canvas canvas){
   Rect b=getBounds();if(b.isEmpty())return;
   int saved=canvas.save();canvas.clipRect(b);
   canvas.drawColor(base,android.graphics.PorterDuff.Mode.SRC);
   artwork.draw(canvas);canvas.restoreToCount(saved);
  }
  @Override public void setAlpha(int alpha){}
  @Override public void setColorFilter(ColorFilter filter){}
  @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 }
 private static final class CoverPhoto extends Drawable {
  private final Bitmap photo;
  private final int base,dim;
  private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
  private final RectF destination=new RectF();
  CoverPhoto(int base,Bitmap photo,int dimPercent){
   this.base=base;this.photo=photo;dim=(Math.round(dimPercent*255f/100f)<<24);
  }
  @Override public void draw(Canvas canvas){
   Rect b=getBounds();if(b.isEmpty())return;
   int saved=canvas.save();
   canvas.clipRect(b);
   canvas.drawColor(base);
   float scale=Math.max(b.width()/(float)photo.getWidth(),b.height()/(float)photo.getHeight());
   float w=photo.getWidth()*scale/2f,h=photo.getHeight()*scale/2f;
   destination.set(b.exactCenterX()-w,b.exactCenterY()-h,b.exactCenterX()+w,b.exactCenterY()+h);
   canvas.drawBitmap(photo,null,destination,paint);
   if(dim!=0)canvas.drawColor(dim);
   canvas.restoreToCount(saved);
  }
  @Override public void setAlpha(int alpha){}
  @Override public void setColorFilter(ColorFilter filter){}
  @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 }
}
