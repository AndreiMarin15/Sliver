package me.arc.sliver.icons;

import me.arc.sliver.appearance.SliverTheme;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;

/** Local icon treatment for every app, using its own foreground instead of copied icon packs. */
public final class PhoneEditionIcons {
 private static final int EDGE=96;
 private static final int[] HUES={0xff477bd1,0xff39967e,0xff855bb8,0xffbd5c79,0xffc17a3c,0xff417e9b};
 public static Drawable render(Context context,Drawable original,String identity,int edition,int accent){
  if(original==null||edition<0)return original;
  Bitmap result=Bitmap.createBitmap(EDGE,EDGE,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(result);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  RectF tile=new RectF(3,3,93,93);Path shape=new Path();
  shape.addRoundRect(tile,edition==1||edition==2?45:edition==0?28:23,edition==1||edition==2?45:edition==0?28:23,Path.Direction.CW);
  int hue=HUES[Math.floorMod(identity.hashCode(),HUES.length)];
  int upper=edition==0?SliverTheme.mix(hue,0xffffffff,21):edition==1?0xff252526:
   edition==2?SliverTheme.mix(accent,0xfff5f0ff,76):SliverTheme.mix(hue,0xfff2f8ff,29);
  int lower=edition==0?SliverTheme.mix(hue,0xff152037,44):edition==1?0xff141415:
   edition==2?SliverTheme.mix(accent,0xffe9e2f4,75):SliverTheme.mix(hue,0xff172332,48);
  p.setShader(new LinearGradient(4,4,92,92,upper,lower,Shader.TileMode.CLAMP));canvas.drawPath(shape,p);p.setShader(null);
  int clip=canvas.save();canvas.clipPath(shape);
  Drawable glyph=original;boolean tinted=false,scaled=false;
  if(original instanceof AdaptiveIconDrawable){
   AdaptiveIconDrawable adaptive=(AdaptiveIconDrawable)original;
   if(Build.VERSION.SDK_INT>=33&&(edition==1||edition==2)&&adaptive.getMonochrome()!=null){
    glyph=adaptive.getMonochrome();tinted=true;scaled=true;
   }else if(adaptive.getForeground()!=null&&edition!=1&&edition!=2){
    glyph=adaptive.getForeground();scaled=true;
   }
  }
  Bitmap ink=Bitmap.createBitmap(EDGE,EDGE,Bitmap.Config.ARGB_8888);Canvas glyphCanvas=new Canvas(ink);
  Rect before=new Rect(glyph.getBounds());int side=scaled?92:edition==1||edition==2?53:61,margin=(EDGE-side)/2;
  try{glyph.setBounds(margin,margin,EDGE-margin,EDGE-margin);glyph.draw(glyphCanvas);}
  finally{glyph.setBounds(before);}
  if(tinted)p.setColorFilter(new PorterDuffColorFilter(edition==1?0xfff4f2ee:SliverTheme.mix(accent,0xff181021,63),PorterDuff.Mode.SRC_IN));
  else if(edition==1||edition==2){
   ColorMatrix mono=new ColorMatrix();mono.setSaturation(0);
   p.setColorFilter(new ColorMatrixColorFilter(mono));
  }
  canvas.drawBitmap(ink,0f,0f,p);p.setColorFilter(null);
  if(edition==3){
   p.setShader(new LinearGradient(0,0,0,53,0x66ffffff,0x00ffffff,Shader.TileMode.CLAMP));
   canvas.drawRect(3,3,93,52,p);p.setShader(null);
  }
  canvas.restoreToCount(clip);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(edition==1?2:1.2f);
  p.setColor(edition==1?0x78ffffff:edition==2?0x260c1020:0x55ffffff);canvas.drawPath(shape,p);
  return new BitmapDrawable(context.getResources(),result);
 }
 private PhoneEditionIcons(){}
}
