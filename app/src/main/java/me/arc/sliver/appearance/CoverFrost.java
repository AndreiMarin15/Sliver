package me.arc.sliver.appearance;

import me.arc.sliver.R;

import android.graphics.*;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.view.View;
import java.lang.ref.WeakReference;

/** Creates a tiny, static blur from only Sliver's wallpaper drawable, never the view hierarchy. */
public final class CoverFrost {
 private Drawable lastBackground;
 private Bitmap blurred;
 private int width,height;
 private final WeakReference<View> root;
 public CoverFrost(View root){this.root=new WeakReference<>(root);}
 Bitmap wallpaper(){
  View v=root.get();if(v==null)return null;
  Drawable wallpaper=v.getBackground();int w=v.getWidth(),h=v.getHeight();
  if(wallpaper==null||w<=0||h<=0)return null;
  if(wallpaper==lastBackground&&width==w&&height==h)return blurred;
  width=w;height=h;lastBackground=wallpaper;blurred=null;
  int sampleW=Math.max(1,Math.round(64f*w/Math.max(w,h))),sampleH=Math.max(1,Math.round(64f*h/Math.max(w,h)));
  Bitmap b=Bitmap.createBitmap(sampleW,sampleH,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);
  Rect old=new Rect(wallpaper.getBounds());
  try{
   wallpaper.setBounds(0,0,sampleW,sampleH);wallpaper.draw(canvas);
  }finally{wallpaper.setBounds(old);}
  int[] pixels=new int[sampleW*sampleH];
  b.getPixels(pixels,0,sampleW,0,0,sampleW,sampleH);
  FrostBlur.soften(pixels,sampleW,sampleH);
  b.setPixels(pixels,0,sampleW,0,0,sampleW,sampleH);
  blurred=b;return blurred;
 }
 public static Drawable surface(View destination,CoverFrost source,int base,int ink,int radius,int edge,int strength){
  if(source==null||strength<=0)return CoverPopupEdge.panel(base,ink,radius,edge,strength);
  // Panels can be built before they are measured or before the photo has
  // decoded. Sample on the first actual draw, and reuse until the wallpaper changes.
  return new Glass(destination,source,base,ink,radius,edge,strength);
 }
 /** Bind real panels to the same stored slider that the settings preview edits. */
 public static void bind(View target,CoverFrost source,int base,int ink,int radius,int edge){
  Object current=target.getTag(R.id.sliver_frost_binding);
  if(current instanceof Bound){
   Bound old=(Bound)current;
   if(old.source==source&&old.base==base&&old.ink==ink&&old.radius==radius&&old.edge==edge)return;
   old.remove(target);
  }
  Bound binding=new Bound(target,source,base,ink,radius,edge);
  target.setTag(R.id.sliver_frost_binding,binding);
  target.addOnAttachStateChangeListener(binding);
  if(target.isAttachedToWindow())binding.onViewAttachedToWindow(target);
  else binding.draw();
 }
 public static void unbind(View target){
  Object current=target.getTag(R.id.sliver_frost_binding);
  if(current instanceof Bound)((Bound)current).remove(target);
  target.setTag(R.id.sliver_frost_binding,null);target.setBackground(null);
 }
 private static final class Bound implements View.OnAttachStateChangeListener,SharedPreferences.OnSharedPreferenceChangeListener {
  final WeakReference<View> view;
  final SharedPreferences prefs;
  final CoverFrost source;
  final int base,ink,radius,edge;
  final Runnable repaint=this::draw;
  int last=-1;
  Bound(View target,CoverFrost source,int base,int ink,int radius,int edge){
   view=new WeakReference<>(target);this.source=source;this.base=base;this.ink=ink;this.radius=radius;this.edge=edge;
   prefs=target.getContext().getSharedPreferences("sliver",android.content.Context.MODE_PRIVATE);
  }
  void draw(){
   View target=view.get();if(target==null||target.getTag(R.id.sliver_frost_binding)!=this)return;
   int strength=CoverPanelOpacity.clamp(prefs.getInt(CoverPanelOpacity.KEY,CoverPanelOpacity.DEFAULT));
   if(strength==last&&target.getBackground()!=null)return;
   last=strength;target.setBackground(surface(target,source,base,ink,radius,edge,strength));
  }
  @Override public void onViewAttachedToWindow(View target){prefs.registerOnSharedPreferenceChangeListener(this);draw();}
  @Override public void onViewDetachedFromWindow(View target){
   prefs.unregisterOnSharedPreferenceChangeListener(this);target.removeCallbacks(repaint);
  }
  @Override public void onSharedPreferenceChanged(SharedPreferences ignored,String key){
   View target=view.get();
   if(target!=null&&target.isAttachedToWindow()&&(key==null||CoverPanelOpacity.KEY.equals(key))){
    target.removeCallbacks(repaint);target.post(repaint);
   }
  }
  void remove(View target){onViewDetachedFromWindow(target);target.removeOnAttachStateChangeListener(this);}
 }
 private static final class Glass extends Drawable{
  final WeakReference<View> target;
  final CoverFrost source;
  Bitmap sample;
  final int radius,edge,tint,fallbackTint,line;
  final boolean light;
  final Paint wallpaper=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),outline=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Paint sheen=new Paint(Paint.ANTI_ALIAS_FLAG),lip=new Paint(Paint.ANTI_ALIAS_FLAG);
  BitmapShader shader;
  final Matrix matrix=new Matrix();
  final RectF rect=new RectF();
  final int[] rootAt=new int[2],targetAt=new int[2];
  Glass(View target,CoverFrost source,int base,int ink,int radius,int edge,int strength){
   this.target=new WeakReference<>(target);this.source=source;
   this.radius=Math.round(radius*1.13f);this.edge=edge;
   light=CoverGlassBlend.light(base);
   int smoke=CoverGlassBlend.smoke(base,ink);
   tint=CoverGlassBlend.argb(smoke,CoverGlassBlend.veil(strength,base,ink));
   fallbackTint=CoverGlassBlend.argb(smoke,CoverGlassBlend.fallback(strength,base,ink));
   line=SliverTheme.mix(base,ink,24);
   wallpaper.setAlpha(CoverGlassBlend.blur(strength));
   wallpaper.setColorFilter(light?new LightingColorFilter(0xffb5b5b5,0x004a4a4a):new LightingColorFilter(0xffd4d4d4,0));
   outline.setStyle(Paint.Style.STROKE);outline.setStrokeWidth(edge);outline.setColor(line);
   lip.setStyle(Paint.Style.STROKE);lip.setStrokeWidth(Math.max(1f,edge*.65f));
  }
  @Override protected void onBoundsChange(Rect b){
   if(b.isEmpty())return;
   // Diffuse top light and two thin edge reflections. No effects outside the panel.
   sheen.setShader(new LinearGradient(b.left,b.top,b.right,b.bottom,
    new int[]{light?0x18ffffff:0x12dceaff,0x00ffffff,light?0x08607187:0x13000308},
    new float[]{0f,.57f,1f},Shader.TileMode.CLAMP));
   if(edge>0){
    outline.setShader(new LinearGradient(b.left,b.top,b.right,b.bottom,
     new int[]{light?0x51ffffff:0x30f0f5ff,(line&0xffffff)|0x16000000,(line&0xffffff)|0x2d000000},
     new float[]{0f,.53f,1f},Shader.TileMode.CLAMP));
    lip.setShader(new LinearGradient(b.left,b.top,b.left,b.bottom,
     new int[]{light?0x37ffffff:0x12ffffff,0x00ffffff,light?0x04667c99:0x085f809e},
     new float[]{0f,.42f,1f},Shader.TileMode.CLAMP));
   }
  }
  @Override public void draw(Canvas c){
   Rect b=getBounds();if(b.isEmpty())return;
   rect.set(b);
   Bitmap current=null;
   try{current=source.wallpaper();}catch(RuntimeException unavailable){}
   if(current!=sample){
    sample=current;
    shader=sample==null?null:new BitmapShader(sample,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
    wallpaper.setShader(shader);
   }
   View origin=source.root.get(),view=target.get();
   boolean canDraw=shader!=null&&origin!=null&&view!=null&&origin.getWidth()>0&&origin.getHeight()>0;
   if(canDraw){
    origin.getLocationOnScreen(rootAt);view.getLocationOnScreen(targetAt);
    matrix.setScale(origin.getWidth()/(float)sample.getWidth(),origin.getHeight()/(float)sample.getHeight());
    matrix.postTranslate(rootAt[0]-targetAt[0],rootAt[1]-targetAt[1]);
    if(radius>0)matrix.postScale(1.025f,1.025f,b.exactCenterX(),b.exactCenterY());
    shader.setLocalMatrix(matrix);c.drawRoundRect(rect,radius,radius,wallpaper);
   }
   // No opaque base layer: actual wallpaper stays visible under the softened sample.
   fill.setColor(canDraw?tint:fallbackTint);c.drawRoundRect(rect,radius,radius,fill);
   c.drawRoundRect(rect,radius,radius,sheen);
   if(edge>0){
    rect.inset(edge/2f,edge/2f);c.drawRoundRect(rect,radius,radius,outline);
    rect.inset(edge,edge);float inner=Math.max(0,radius-edge);
    if(!rect.isEmpty())c.drawRoundRect(rect,inner,inner,lip);
   }
  }
  @Override public void getOutline(Outline o){o.setRoundRect(getBounds(),radius);}
  @Override public void setAlpha(int alpha){}
  @Override public void setColorFilter(ColorFilter filter){}
  @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;} // rounded corners
 }
}
