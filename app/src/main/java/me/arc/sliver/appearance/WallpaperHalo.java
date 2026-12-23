package me.arc.sliver.appearance;

import me.arc.sliver.R;
public final class WallpaperHalo {
 public static final String ENABLED="widget_halo_enabled", INTENSITY="widget_halo_intensity";
 public static final int DEFAULT=48;
 public static final String STYLE="widget_halo_style";
 public static int design(int value){return value>=0&&value<=2?value:0;}
 public static int alpha(int percent){return Math.round(SliverTheme.opacity(percent)*2.55f);}
 public static int art(boolean light,int style){
  if(style==1)return light?R.drawable.widget_halo_horizon_light:R.drawable.widget_halo_horizon_dark;
  if(style==2)return light?R.drawable.widget_halo_stars_light:R.drawable.widget_halo_stars_dark;
  return light?R.drawable.widget_halo_light:R.drawable.widget_halo_dark;
 }
}
