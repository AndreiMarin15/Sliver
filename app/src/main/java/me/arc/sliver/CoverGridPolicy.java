package me.arc.sliver;

import java.util.ArrayList;
import java.util.List;

/** Preferences are portable; widget IDs are owned by Android on this device. */
final class CoverGridPolicy {
 static final String PIN_ORDER="direct_cover_grid_pin_order";
 static final String ENABLED="direct_cover_widget_grid";
 static final String DEVICE_PREFS="sliver_cover_grid_widgets";
 static final String WIDGETS="ids", PENDING="pending";
 static final int HOST_ID=5821, WIDGET_LIMIT=2;
 static final int NATIVE_CLOCK=-2,NATIVE_MEDIA=-3;
 static boolean nativeId(int id){return id==NATIVE_CLOCK||id==NATIVE_MEDIA;}
 static int nativeHeight(int id){return id==NATIVE_CLOCK?102:128;}
 static final int MIN_WIDGET_HEIGHT=96, MAX_WIDGET_HEIGHT=220;
 static List<Integer> ids(String raw){
  List<Integer> out=new ArrayList<>();
  if(raw==null||raw.length()>60)return out;
  for(String part:raw.split(",")){
   if(out.size()>=WIDGET_LIMIT)break;
   try{int id=Integer.parseInt(part);if((id>0||nativeId(id))&&!out.contains(id))out.add(id);}catch(NumberFormatException ignored){}
  }
  return out;
 }
 static String encode(List<Integer> ids){
  StringBuilder out=new StringBuilder();
  for(int id:ids){if(out.length()>0)out.append(',');out.append(id);}
  return out.toString();
 }
 static boolean move(List<Integer> ids,int id,int direction){
  if(direction!=1&&direction!=-1)return false;
  int from=ids.indexOf(id),to=from+direction;
  if(from<0||to<0||to>=ids.size())return false;
  java.util.Collections.swap(ids,from,to);return true;
 }
 static List<String> orderedPins(List<String> available,String saved){
  java.util.LinkedHashSet<String> left=new java.util.LinkedHashSet<>(available);
  List<String> ordered=new ArrayList<>();
  for(String key:CoverFavoriteActions.read(saved))if(left.remove(key))ordered.add(key);
  ordered.addAll(left);return ordered;
 }
 static <T> boolean reorder(List<T> list,T item,T target){
  int from=list.indexOf(item),to=list.indexOf(target);
  if(from<0||to<0||from==to)return false;
  list.remove(from);list.add(to,item);return true;
 }
 static int perPage(int columns){return Math.max(1,columns)*2;}
 static int pageCount(int apps,int columns){return Math.max(1,(Math.max(0,apps)+perPage(columns)-1)/perPage(columns));}
 static int pageFor(int index,int columns){return Math.max(0,index)/perPage(columns);}
 static int pageTarget(int page,int direction,int apps,int columns){
  if(direction!=1&&direction!=-1)return -1;
  int target=page+direction;
  if(target<0||target>=pageCount(apps,columns))return -1;
  return direction<0?Math.min(apps-1,(target+1)*perPage(columns)-1):target*perPage(columns);
 }
 static int iconSize(int percent){return Math.round(36*Math.max(60,Math.min(140,percent))/100f);}
 static int columns(int width){return width>=280?4:3;}
 static int widgetHeight(int minimum,int requested){
  return Math.max(Math.max(MIN_WIDGET_HEIGHT,minimum),Math.min(MAX_WIDGET_HEIGHT,requested));
 }
 private CoverGridPolicy(){}
}
