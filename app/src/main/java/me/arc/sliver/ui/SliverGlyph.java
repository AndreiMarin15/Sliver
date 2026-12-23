package me.arc.sliver.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;

/** Small, original monochrome icon set with an accessible target independent of glyph size. */
public final class SliverGlyph extends View {
 public static final int BACK=1,CLOSE=2,DONE=3,NOTES=4,MORE=5,WRITE=6,FORWARD=7,SEARCH=8,SETTINGS=9,RECENTS=10,BELL=11,STAR=12,FOLDER=13,INFO=14,HIDE=15,CALENDAR=16,APPS=17,WALLPAPER=18,ADD=19;
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path path=new Path();
 private int symbol;
 public SliverGlyph(Context c,int symbol,int color){super(c);this.symbol=symbol;ink.setColor(color);}
 public void symbol(int icon){symbol=icon;invalidate();}
 public void circle(int color,int ripple){
  GradientDrawable disk=new GradientDrawable();disk.setColor(color);disk.setShape(GradientDrawable.OVAL);
  GradientDrawable mask=new GradientDrawable();mask.setColor(-1);mask.setShape(GradientDrawable.OVAL);
  setBackground(new RippleDrawable(ColorStateList.valueOf(ripple),disk,mask));
 }
 public void action(String label,final Runnable run){
  setContentDescription(label);setTooltipText(label);setFocusable(true);
  SliverPress.control(this,true,new OnClickListener(){public void onClick(View v){run.run();}});
 }
 @Override public CharSequence getAccessibilityClassName(){return isClickable()?android.widget.Button.class.getName():super.getAccessibilityClassName();}
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);float scale=Math.min(getResources().getDisplayMetrics().density,Math.min(getWidth(),getHeight())/24f);
  c.save();c.translate(getWidth()/2f-12*scale,getHeight()/2f-12*scale);c.scale(scale,scale);
  ink.setStrokeWidth(1.8f);ink.setStyle(Paint.Style.STROKE);ink.setStrokeCap(Paint.Cap.ROUND);ink.setStrokeJoin(Paint.Join.ROUND);
  switch(symbol){
   case BACK:line(c,14,6,8,12,14,18);break;
   case FORWARD:line(c,10,7,15,12,10,17);break;
   case ADD:c.drawLine(6,12,18,12,ink);c.drawLine(12,6,12,18,ink);break;
   case CLOSE:c.drawLine(7,7,17,17,ink);c.drawLine(17,7,7,17,ink);break;
   case DONE:line(c,5,12,10,17,19,8);break;
   case NOTES:c.drawRoundRect(6,4,18,20,2,2,ink);c.drawLine(9,9,15,9,ink);c.drawLine(9,13,15,13,ink);break;
   case WRITE:line(c,11,6,5,6,5,19,18,19,18,13);
    line(c,10,14,11,11,18,4,20,6,13,13,10,14);break;
   case RECENTS:c.drawRoundRect(5.5f,8,15.5f,19,2,2,ink);line(c,9,5,18,5,18,15);break;
   case BELL:line(c,6,16,8,13,8,9,10,6,14,6,16,9,16,13,18,16,6,16);line(c,11,19,13,19);break;
   case STAR:
    path.reset();
    for(int i=0;i<10;i++){
     double a=-Math.PI/2+i*Math.PI/5;float r=i%2==0?9f:4.4f;
     float x=12+r*(float)Math.cos(a),y=12+r*(float)Math.sin(a);
     if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
    }
    path.close();c.drawPath(path,ink);break;
   case FOLDER:line(c,3,7,9,7,11,9,21,9,21,18,3,18,3,7);break;
   case INFO:c.drawCircle(12,12,8.5f,ink);c.drawLine(12,11,12,16,ink);c.drawPoint(12,8,ink);break;
   case HIDE:line(c,3,12,7,8,12,7,17,8,21,12,17,16,12,17,7,16,3,12);line(c,4,4,20,20);break;
   case SEARCH:c.drawCircle(10,10,5,ink);c.drawLine(14,14,19,19,ink);break;
   case SETTINGS:
    path.reset();
    for(int i=0;i<32;i++){
     double theta=i*Math.PI/16;
     float r=(i%4==0||i%4==3)?7.5f:9.2f;
     float x=12+r*(float)Math.cos(theta),y=12+r*(float)Math.sin(theta);
     if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
    }
    path.close();c.drawPath(path,ink);c.drawCircle(12,12,3,ink);break;
   case CALENDAR:c.drawRoundRect(4,6,20,20,2,2,ink);line(c,4,10,20,10);line(c,8,4,8,7);line(c,16,4,16,7);break;
   case APPS:for(int x=5;x<=14;x+=9)for(int y=5;y<=14;y+=9)c.drawRoundRect(x,y,x+5,y+5,1,1,ink);break;
   case WALLPAPER:c.drawRoundRect(4,5,20,19,2,2,ink);line(c,4,16,9,11,13,15,15,13,20,18);c.drawPoint(15,9,ink);break;
   case MORE:ink.setStyle(Paint.Style.FILL);c.drawCircle(6,12,1.55f,ink);c.drawCircle(12,12,1.55f,ink);c.drawCircle(18,12,1.55f,ink);break;
  }c.restore();
 }
 private void line(Canvas c,float... points){
  path.reset();path.moveTo(points[0],points[1]);for(int n=2;n<points.length;n+=2)path.lineTo(points[n],points[n+1]);c.drawPath(path,ink);
 }
}
