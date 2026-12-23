package me.arc.sliver;
final class WallpaperHalo {
 static final String ENABLED="widget_halo_enabled", INTENSITY="widget_halo_intensity";
 static final int DEFAULT=48;
 static final String STYLE="widget_halo_style";
 static int design(int value){return value>=0&&value<=2?value:0;}
 static int alpha(int percent){return Math.round(SliverTheme.opacity(percent)*2.55f);}
 static int art(boolean light,int style){
  if(style==1)return light?R.drawable.widget_halo_horizon_light:R.drawable.widget_halo_horizon_dark;
  if(style==2)return light?R.drawable.widget_halo_stars_light:R.drawable.widget_halo_stars_dark;
  return light?R.drawable.widget_halo_light:R.drawable.widget_halo_dark;
 }
}
