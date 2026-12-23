package me.arc.sliver;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** A theme-colored tiny companion. Changes only on tap; no ticker or frames while idle. */
final class CoverPocketPixel extends View {
 private static final String[] FACE={".##..##.","########","########","##.##.##","########",".######.","..####.."};
 private final Paint paint=new Paint();
 private final int ink,accent;
 private int pose;
 CoverPocketPixel(Context c,int ink,int accent){super(c);this.ink=ink;this.accent=accent;}
 void pose(int value){pose=value&3;invalidate();}
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);
  float pixel=Math.max(1f,(float)Math.floor(Math.min(getWidth(),getHeight())/10f));
  float x=(getWidth()-8*pixel)/2,y=(getHeight()-7*pixel)/2;
  paint.setColor(accent);
  for(int row=0;row<FACE.length;row++)for(int col=0;col<8;col++){
   boolean dot=FACE[row].charAt(col)=='#';
   if(row==3&&pose==1)dot=col!=2; // wink
   if(dot)c.drawRect(x+col*pixel,y+row*pixel,x+(col+1)*pixel,y+(row+1)*pixel,paint);
  }
  paint.setColor(ink);
  if(pose==2){c.drawRect(x-pixel,y,x,y+pixel,paint);c.drawRect(x+8*pixel,y-pixel,x+9*pixel,y,paint);}
  if(pose==3){c.drawRect(x+3*pixel,y+4*pixel,x+5*pixel,y+5*pixel,paint);}
 }
}
