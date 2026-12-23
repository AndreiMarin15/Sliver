package me.arc.sliver.nowbar;

import me.arc.sliver.SliverLab;
import me.arc.sliver.navigation.CoverDockPolicy;
public final class CoverBottomSlot {
 public static final String PLAYBACK="direct_cover_now_bar_playback";
 public static final String KEY="direct_cover_bottom_slot";
 public static final String[] LABELS={"Now Bar","Cover shortcuts","None"};
 public static final int NOW=0,SHORTCUTS=1,NONE=2;
 public static int mode(int selected,boolean media,boolean shortcuts){
  return selected>=NOW&&selected<=NONE?selected:media?NOW:shortcuts?SHORTCUTS:NONE;
 }
 public static boolean playback(android.content.SharedPreferences p){
  return mode(p.getInt(KEY,-1),p.getBoolean(SliverLab.WIDGET_MEDIA,false),
   p.getBoolean(CoverDockPolicy.KEY,CoverDockPolicy.DEFAULT))==NOW&&
   p.getBoolean(PLAYBACK,true);
 }
 public static int step(int current,int change,int count){
  return count<1?0:Math.floorMod(current+(change<0?-1:1),count);
 }
 private CoverBottomSlot(){}
}
