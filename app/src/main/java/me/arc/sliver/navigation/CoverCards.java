package me.arc.sliver.navigation;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class CoverCards {
 public static final String ENABLED="widget_cover_letter_cards",HOME="",OTHERS="#";
 public static final int PREVIEW_ROWS=4;
 public static final String LIST_SCRUB="widget_cover_list_scrub",SCROLL_CARDS="widget_cover_scroll_cards";
 public static final String SCRUB_FAVORITES="widget_cover_scrub_favorites",PIN_GROUP="*";
 public static final String QUICK_EDGE="widget_cover_quick_scrub_edge";
 public static final String GENTLE_FLING="widget_cover_gentle_fling",ROOMY_CONTINUOUS="widget_cover_roomy_continuous";
 public static final String ARROWS="widget_cover_letter_arrows",PICKER="widget_cover_letter_picker";
 static int navigation(boolean cards,boolean favoritesScrub){return cards?1:favoritesScrub?2:0;}
 static int navigation(boolean cards,boolean favoritesScrub,boolean scrollCards){
  return scrollCards?3:navigation(cards,favoritesScrub);
 }
 static int landing(float offset,int step,int count){
  if(step<=0||count<=0)return 0;
  return Math.max(0,Math.min(count-1,Math.round(offset/step)));
 }
 public static int sectionAt(int[] starts,int row){
  if(starts==null||row<0)return -1;
  int group=-1;
  for(int i=0;i<starts.length;i++){
   if(starts[i]>=0&&starts[i]<=row)group=i;
  }
  return group;
 }
 public static String pageKey(int id){return "cover_card_page_"+id;}
 public static String indexKey(int id){return "cover_card_index_"+id;}
 public static List<String> pages(Iterable<String> groups){
  TreeSet<String> sorted=new TreeSet<>();
  boolean others=false;
  for(String key:groups){
   if(OTHERS.equals(key))others=true;
   else if(key!=null&&key.length()==1&&key.charAt(0)>='A'&&key.charAt(0)<='Z')sorted.add(key);
  }
  ArrayList<String> pages=new ArrayList<>();pages.add(HOME);pages.addAll(sorted);if(others)pages.add(OTHERS);
  return pages;
 }
 public static int scrubPosition(float y,int height,int groups){
  if(height<=0||groups<=0||Float.isNaN(y))return -1;
  return Math.max(0,Math.min(groups-1,(int)(y/height*groups)));
 }
 public static int position(List<String> pages,String current){return Math.max(0,pages.indexOf(current));}
}
