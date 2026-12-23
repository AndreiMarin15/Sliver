package me.arc.sliver.appearance;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** A static visual explanation of each layout, not a screenshot of personal data. */
public final class CoverLayoutArtwork extends View {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final RectF cover=new RectF();
 private final int ink,dim,base,surface;
 private final boolean grid;
 private LinearGradient wash;
 public CoverLayoutArtwork(Context context,boolean grid,int base,int ink,int accent){
  super(context);this.base=base;this.ink=ink;this.grid=grid;
  dim=SliverTheme.mix(base,ink,56);surface=SliverTheme.mix(base,accent,22);
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
 }
 @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
  float width=Math.min(w*.92f,h*1.20f);
  cover.set((w-width)/2,2,(w+width)/2,Math.max(3,h-2));
  wash=new LinearGradient(cover.left,cover.bottom,cover.right,cover.top,base,surface,Shader.TileMode.CLAMP);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(cover.width()<1||cover.height()<4)return;
  float l=cover.left,t=cover.top,w=cover.width(),h=cover.height();
  paint.setShader(wash);c.drawRoundRect(cover,w*.13f,w*.13f,paint);paint.setShader(null);
  paint.setColor(dim);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,w*.008f));
  c.drawRoundRect(cover,w*.13f,w*.13f,paint);paint.setStyle(Paint.Style.FILL);
  paint.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));paint.setTextSize(h*.20f);
  paint.setColor(ink);c.drawText("09:41",l+w*.13f,t+h*.31f,paint);
  float icon=Math.min(w*.057f,h*.065f);
  if(grid){
   for(int i=0;i<8;i++){
    float x=l+w*(.17f+(i%4)*.218f),y=t+h*(.57f+(i/4)*.18f);
    paint.setColor(i%3==1?dim:ink);
    c.drawRoundRect(x-icon,y-icon,x+icon,y+icon,icon*.45f,icon*.45f,paint);
   }
  }else{
   for(int i=0;i<4;i++){
    paint.setColor(ink);c.drawCircle(l+w*.18f,t+h*(.44f+i*.115f),icon*.64f,paint);
    paint.setColor(dim);c.drawCircle(l+w*.88f,t+h*(.43f+i*.105f),icon*.24f,paint);
   }
  }
  paint.setColor(base);c.drawRoundRect(l+w*.10f,t+h*.86f,l+w*.45f,t+h*.94f,h*.04f,h*.04f,paint);
 }
}
