package me.arc.sliver.icons;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import java.io.ByteArrayOutputStream;

/** Renders full visible glyphs from the selected theme or phone into a bounded widget asset. */
public final class WidgetIconRenderer {
 static final String PIXEL_PRINCESS="me.arc.sliver.pixelprincess";
 private static final int PROBE=160;
 private int[] pixels;
 public static int edge(int iconDp,float density){
  float scale=Math.max(2.3f,Math.min(3.6f,density));
  return Math.max(64,Math.min(128,Math.round(Math.max(16,iconDp)*scale)));
 }
 public static boolean pixelPack(String pkg){return PIXEL_PRINCESS.equals(pkg);}
 public byte[] encode(Drawable drawable,int edge,boolean pixel,boolean compact){
  Bitmap source=null,out=null;
  boolean ownsSource=false;
  try{
   if(pixel&&drawable instanceof BitmapDrawable){
    Bitmap raw=((BitmapDrawable)drawable).getBitmap();
    if(raw!=null&&!raw.isRecycled()&&raw.getConfig()!=Bitmap.Config.HARDWARE&&
       Math.max(raw.getWidth(),raw.getHeight())<=512)source=raw;
   }
   if(source==null){
    int w=drawable.getIntrinsicWidth(),h=drawable.getIntrinsicHeight();
    float aspect=w>0&&h>0?(float)w/h:1f;
    int sw=aspect>=1?PROBE:Math.max(1,Math.round(PROBE*aspect));
    int sh=aspect<=1?PROBE:Math.max(1,Math.round(PROBE/aspect));
    source=Bitmap.createBitmap(sw,sh,Bitmap.Config.ARGB_8888);ownsSource=true;
    Rect old=new Rect(drawable.getBounds());
    boolean filter=drawable.isFilterBitmap();
    try{
     drawable.setFilterBitmap(!pixel);drawable.setBounds(0,0,sw,sh);drawable.draw(new Canvas(source));
    }finally{drawable.setBounds(old);drawable.setFilterBitmap(filter);}
   }
   int w=source.getWidth(),h=source.getHeight();
   if(pixels==null||pixels.length<w*h)pixels=new int[w*h];
   source.getPixels(pixels,0,w,0,0,w,h);
   IconOptics.Bounds ink=IconOptics.bounds(pixels,w,h);
   if(ink==null)return null;
   float span=pixel?IconOptics.pixelSpan(ink,edge):IconOptics.span(ink,edge);
   float scale=span/ink.longest();
   float tw=ink.width()*scale,th=ink.height()*scale;
   float l=(edge-tw)/2f,t=(edge-th)/2f;
   if(pixel){l=Math.round(l);t=Math.round(t);tw=Math.round(tw);th=Math.round(th);}
   out=Bitmap.createBitmap(edge,edge,Bitmap.Config.ARGB_8888);
   Paint paint=new Paint(pixel?0:Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
   // Include a slim source fringe to preserve antialiasing outside the measured contour.
   int pad=pixel?0:2;
   Rect sample=new Rect(Math.max(0,ink.left-pad),Math.max(0,ink.top-pad),Math.min(w,ink.right+pad),Math.min(h,ink.bottom+pad));
   RectF placement=new RectF(l-(ink.left-sample.left)*scale,t-(ink.top-sample.top)*scale,
    l+tw+(sample.right-ink.right)*scale,t+th+(sample.bottom-ink.bottom)*scale);
   new Canvas(out).drawBitmap(source,sample,placement,paint);
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   Bitmap.CompressFormat format=Build.VERSION.SDK_INT>=30&&compact&&!pixel?Bitmap.CompressFormat.WEBP_LOSSLESS:Bitmap.CompressFormat.PNG;
   return out.compress(format,100,bytes)?bytes.toByteArray():null;
  }finally{
   if(out!=null)out.recycle();
   if(ownsSource&&source!=null)source.recycle();
  }
 }
}
