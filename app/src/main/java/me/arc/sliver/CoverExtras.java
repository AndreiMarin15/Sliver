package me.arc.sliver;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Collection;

final class CoverExtras {
 static final String TOOL="cover_quick_tool", JUMP="cover_continuous_az", ACTION="sliver_cover_tool";
 static final String LEFT_RAIL="cover_left_scrub_rail";
 static final int OFF=0, SWITCH=1, SHUFFLE=2;
 static int tool(int value){return value>=OFF&&value<=SHUFFLE?value:OFF;}
 static String previous(List<String> ordered,Collection<String> eligible){
  LinkedHashSet<String> valid=new LinkedHashSet<>();
  for(String pkg:ordered)if(eligible.contains(pkg)&&valid.add(pkg)&&valid.size()==2)return pkg;
  return null;
 }
 static ArrayList<String> shufflePool(List<String> favorites,Collection<String> eligible,String last){
  LinkedHashSet<String> valid=new LinkedHashSet<>();
  for(String pkg:favorites)if(eligible.contains(pkg))valid.add(pkg);
  if(valid.size()>1)valid.remove(last);
  return new ArrayList<>(valid);
 }
}
