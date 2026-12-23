package me.arc.sliver.appearance;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Local, static cover-size artwork. Stable IDs; no bitmap caches, timers, or assets. */
public final class DirectCoverWallpapers {
 public static final int THEME=0,PHOTO=1,FIRST=2,LAST=10;
 private static final String[] NAMES={"Theme background","Photo","Carbon Veil","Silver Dusk","Afterglow","Rosewater","Vanilla Silk","Plum Glass","Tidal Arc","Brass Fold","Orchid Horizon"};
 private static final int[][] DARK={
  {0xff101216,0xff07090c,0xff353e4a,0xff8492a3},
  {0xff101820,0xff080c12,0xff36536c,0xff9bbfd9},
  {0xff211519,0xff100c10,0xff694337,0xffe3a97f},
  {0xff291822,0xff180e15,0xff674158,0xffd68fae},
  {0xff22201b,0xff11100d,0xff5a4a34,0xffd9bd87},
  {0xff1f1929,0xff120e1a,0xff5c4980,0xffba9bdf},
  {0xff0b1417,0xff070e11,0xff1f4649,0xff87c9bf},
  {0xff1c1713,0xff0d0b09,0xff49362b,0xffd4aa81},
  {0xff211725,0xff110c15,0xff4d3656,0xffc594ba}
 };
 private static final int[][] LIGHT={
  {0xffefedf1,0xffe4e3e8,0xffd2d0d8,0xffa59aaf},
  {0xffedf4f9,0xffdee9f3,0xffb9d2e5,0xff8eafcd},
  {0xffffeee1,0xfff7e1d8,0xffe7bcab,0xffc99585},
  {0xffffeff5,0xfffce3ec,0xffefbfd4,0xffd592b3},
  {0xfffff6e7,0xffffeddb,0xffefd6b4,0xffcca97c},
  {0xfff5effa,0xffeee1f5,0xffd8c6e9,0xffac91c9},
  {0xffedf7f5,0xffdfefed,0xffb4d6d4,0xff659d98},
  {0xfff7eee3,0xffeaddcc,0xffd4baa1,0xffa77f64},
  {0xfff7eff7,0xffefe3f0,0xffcfb6da,0xff966d9e}
 };
 private DirectCoverWallpapers(){}
 public static int studioArt(int surface){return surface>=43&&surface<=45?8+surface-43:THEME;}
 public static boolean art(int id){return id>=FIRST&&id<=LAST;}
 public static int resolve(int configured,boolean hasPhoto){
  if(art(configured)||configured==THEME)return configured;
  return hasPhoto?PHOTO:THEME; // Legacy installs inferred the source from the saved file.
 }
 public static String name(int source){return source>=THEME&&source<=LAST?NAMES[source]:NAMES[THEME];}
 public static Drawable drawable(int source,boolean light){return new Art(source-FIRST,(light?LIGHT:DARK)[source-FIRST],light);}

 private static final class Art extends Drawable {
  final int variant,top,bottom,glow,line;
  final boolean light;
  final Paint fillPaint=new Paint(Paint.ANTI_ALIAS_FLAG),linePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path band=new Path();
  LinearGradient base;
  RadialGradient haze;
  Art(int variant,int[] colors,boolean light){
   this.variant=variant;this.light=light;
   top=colors[0];bottom=colors[1];glow=colors[2];line=colors[3];
  }
  @Override protected void onBoundsChange(Rect r){
   float w=r.width(),h=r.height();if(w<=0||h<=0)return;
   base=new LinearGradient(0,0,w*.38f,h,top,bottom,Shader.TileMode.CLAMP);
   haze=new RadialGradient(w*.91f,h*(variant==2?.41f:.46f),Math.max(w,h)*.69f,
    new int[]{glow,(glow&0x00ffffff)},null,Shader.TileMode.CLAMP);
  }
  @Override public void draw(Canvas c){
   Rect r=getBounds();if(r.isEmpty()||base==null)return;
   float w=r.width(),h=r.height();
   int save=c.save();c.translate(r.left,r.top);c.clipRect(0,0,w,h);
   // Color alpha modulates shaders too. Never reuse the translucent line Paint
   // for the opaque fill, or later frames leave the previous cover UI visible.
   fillPaint.setShader(base);c.drawRect(0,0,w,h,fillPaint);
   fillPaint.setShader(haze);c.drawRect(0,0,w,h,fillPaint);fillPaint.setShader(null);
   int stroke=(line&0xffffff)|(light?0x31000000:0x40000000);
   linePaint.setColor(stroke);linePaint.setStyle(Paint.Style.STROKE);linePaint.setStrokeWidth(Math.max(1f,w*.005f));
   if(variant>=6){
    // Studio pieces stay calm behind labels; their geometry lives off the
    // right-hand edge, leaving Favorites and the bottom slot quiet.
    linePaint.setStrokeWidth(Math.max(1f,w*.003f));
    if(variant==6){
     for(int i=0;i<3;i++){
      float step=i*w*.034f;
      c.drawArc(w*.28f+step,h*-.45f+step,w*1.73f-step,h*.87f-step,69f,112f,false,linePaint);
     }
    }else if(variant==7){
     for(int i=0;i<3;i++){
      float x=w*(.62f+i*.07f);
      band.reset();band.moveTo(x,h*.06f);band.lineTo(w*.97f,h*.28f+i*h*.06f);
      band.lineTo(w*.71f+i*w*.06f,h*.67f);band.lineTo(w*1.06f,h*.84f);c.drawPath(band,linePaint);
     }
    }else{
     for(int i=0;i<3;i++){
      float y=h*(.40f+i*.057f);
      band.reset();band.moveTo(w*.46f,y+h*.16f);
      band.cubicTo(w*.68f,y+h*.15f,w*.75f,y-h*.11f,w*1.08f,y-h*.04f);c.drawPath(band,linePaint);
     }
    }
   }else if(variant==0||variant==3){
    // A folded veil; concentrated on the right so text and the dock stay clear.
    for(int i=0;i<3;i++){
     float offset=i*w*.045f;
     band.reset();band.moveTo(w*.62f+offset,h*.08f);
     band.cubicTo(w*.98f+offset,h*.26f,w*.51f+offset,h*.55f,w*1.04f+offset,h*.76f);
     c.drawPath(band,linePaint);
    }
   }else if(variant==1||variant==4){
    float rx=w*(variant==1?.33f:.28f),ry=h*.34f,x=w*.94f,y=h*.52f;
    c.drawOval(x-rx,y-ry,x+rx,y+ry,linePaint);
    c.drawOval(x-rx-w*.035f,y-ry-h*.025f,x+rx+w*.035f,y+ry+h*.025f,linePaint);
   }else{
    float x=w*.86f,y=h*.40f,radius=w*(variant==2?.14f:.24f);
    c.drawCircle(x,y,radius,linePaint);
    if(variant==5)c.drawCircle(x+w*.077f,y+h*.04f,radius,linePaint);
    else c.drawLine(x-radius*1.17f,y+radius*.43f,x+radius*1.40f,y+radius*.43f,linePaint);
   }
   c.restoreToCount(save);
  }
  @Override public void setAlpha(int alpha){}
  @Override public void setColorFilter(ColorFilter filter){}
  @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 }
}
