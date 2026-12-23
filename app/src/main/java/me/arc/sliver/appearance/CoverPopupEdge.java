package me.arc.sliver.appearance;

import android.graphics.drawable.GradientDrawable;

/** Defines a panel edge without putting a tint over the display behind it. */
public final class CoverPopupEdge {
 public static int transparency(android.content.Context context){
  return CoverPanelOpacity.clamp(context.getSharedPreferences("sliver",android.content.Context.MODE_PRIVATE)
   .getInt(CoverPanelOpacity.KEY,CoverPanelOpacity.DEFAULT));
 }
 public static GradientDrawable panel(int base,int ink,int radius,int stroke,int transparency){
  int frost=CoverPanelOpacity.clamp(transparency);
  int alpha=CoverGlassBlend.fallback(frost,base,ink),smoke=CoverGlassBlend.smoke(base,ink);
  GradientDrawable shape=frost==0?new GradientDrawable():
   new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{
    CoverGlassBlend.argb(SliverTheme.mix(smoke,ink,5),alpha),
    CoverGlassBlend.argb(smoke,alpha),CoverGlassBlend.argb(smoke,alpha),
    CoverGlassBlend.argb(SliverTheme.mix(smoke,base,8),alpha)});
  if(frost==0)shape.setColor(base|0xff000000);
  shape.setCornerRadius(radius);
  if(stroke>0&&frost>0){shape.setStroke(stroke,CoverGlassBlend.argb(SliverTheme.mix(smoke,ink,20),46));return shape;}
  return stroke>0?outline(shape,base,ink,stroke):shape;
 }
 static GradientDrawable outline(GradientDrawable shape,int base,int ink,int stroke){
  shape.setStroke(Math.max(1,stroke),SliverTheme.mix(base,ink,24));return shape;
 }
 private CoverPopupEdge(){}
}
