package me.arc.sliver.appearance;

import me.arc.sliver.R;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Small complementary swatches: actual theme colors, with a sample clock and settings controls. */
public final class ThemeSample extends View {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final RectF box=new RectF();
 private final int base,card,cover,clock,detail,accent;
 private final boolean transparent,pixel;
 private final Drawable glow,art;
 private final Typeface type;
 public ThemeSample(Context context,int raw,int surface,int finish,int opacity,boolean tint){
  super(context);
  base=SliverTheme.background(surface);card=SliverTheme.card(surface);accent=SliverTheme.readable(raw);
  int wash=SliverTheme.backdrop(surface,raw,finish,opacity);
  transparent=finish==0||finish==SliverTheme.PHOTO;
  pixel=SliverTheme.pixelArt(surface,finish,opacity);
  glow=SliverTheme.orbitGlow(surface,finish)?context.getDrawable(R.drawable.widget_orbit_soft):null;
  if(glow!=null){glow.setBounds(0,0,100,60);glow.setAlpha(SliverTheme.orbitAlpha(opacity));}
  int edition=PhoneEditions.surface(surface);
  int artId=edition<0?0:DesignEditions.artwork(surface,finish,opacity);
  art=artId==0?null:context.getDrawable(artId);
  if(art!=null)art.setBounds(0,0,100,60);
  type=Typeface.create(pixel||edition==1?"monospace":"sans-serif-light",Typeface.NORMAL);
  cover=SliverTheme.lightCover(surface,finish,opacity)?SliverTheme.pastelBackground(surface):
   SliverTheme.blendOver(wash,0xff253247);
  detail=SliverTheme.coverAccent(raw,surface,finish,opacity);
  clock=SliverTheme.lightCover(surface,finish,opacity)||tint?SliverTheme.clockAccent(detail,surface,finish,opacity):0xfff7f9fe;
 }
 private void shape(Canvas c,float l,float t,float r,float b,float radius,int color){
  paint.setColor(color);box.set(l,t,r,b);c.drawRoundRect(box,radius,radius,paint);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);
  if(getWidth()==0||getHeight()==0)return;
  c.save();c.scale(getWidth()/160f,getHeight()/60f);
  shape(c,0,0,160,60,10,base);
  shape(c,0,0,100,60,10,cover);
  if(transparent&&!pixel){
   shape(c,2,39,46,56,9,SliverTheme.mix(cover,0xffc1d1eb,12));
   shape(c,54,4,98,28,10,SliverTheme.mix(cover,0xffc1d1eb,7));
  }
  if(pixel){
   shape(c,77,8,80,18,0,detail);shape(c,74,11,83,14,0,detail);
   shape(c,94,18,96,22,0,detail);
  }
  if(art!=null){int saved=c.save();c.clipRect(0,0,100,60);art.draw(c);c.restoreToCount(saved);}
  if(glow!=null)glow.draw(c);
  paint.setTypeface(type);
  paint.setColor(clock);paint.setTextSize(21);c.drawText("9:41",8,32,paint);
  shape(c,9,40,35,43,1.5f,detail);shape(c,39,40,48,43,1.5f,detail);
  shape(c,107,8,154,24,4,card);shape(c,107,29,154,49,4,card);
  shape(c,111,13,135,16,1.5f,accent);shape(c,111,34,132,36,1,accent);
  shape(c,111,41,143,43,1,SliverTheme.mix(accent,card,38));
  c.restore();
 }
}
