package me.arc.sliver;

import me.arc.sliver.navigation.CoverCards;
import me.arc.sliver.navigation.NavigationChoices;

import android.content.SharedPreferences;

public final class TapPages {
 public static final String ENABLED="widget_cover_tap_pages";
 static final String ACTION="tap_page";
 static final int MODE=4;
 static final String OPEN_PICKER="tap_open_picker", CLOSE_PICKER="tap_close_picker";
 static String picker(int id){return "cover_tap_picker_"+id;}
 static int appPage(int appIndex,int rows,int favoritePages){
  return Math.max(1,favoritePages)+Math.max(0,appIndex)/Math.max(1,rows);
 }
 private TapPages(){}
 static String key(int id){return "cover_tap_page_"+id;}
 static int mode(SharedPreferences p){
  return NavigationChoices.fromFlags(p.getBoolean(ENABLED,false),p.getBoolean(CoverCards.LIST_SCRUB,false),
   p.getBoolean(CoverCards.ENABLED,false),p.getBoolean(CoverCards.SCROLL_CARDS,false));
 }
 // available has already accounted for the media strip and compact clocks.
 // Reserve the clock/date block, footer, widget margins and a small host cushion.
 static int rows(int available,boolean clock,boolean agenda,int rowHeight){
  int header=clock?94:agenda?63:44;
  int room=available-header-48-16;
  return Math.max(1,Math.min(7,room/Math.max(1,rowHeight)));
 }
 static int count(int size,int per){
  return size<=0?0:1+(size-1)/Math.max(1,per);
 }
 static int select(int requested,int total){
  return Math.max(0,Math.min(requested,Math.max(0,total-1)));
 }
}
