package me.arc.sliver;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

final class FavoriteRecovery {
 private FavoriteRecovery(){}
 static List<String> missing(List<String> ordered,Collection<String> launchable){
  ArrayList<String> missing=new ArrayList<>();
  for(String key:ordered)if(!launchable.contains(key))missing.add(key);
  return missing;
 }
 static String packageName(String key){
  int slash=key.indexOf('/');
  return slash>0&&slash+1<key.length()?key.substring(0,slash):"";
 }
 static boolean watches(String stored,String pkg){
  if(pkg==null||pkg.isEmpty())return false;
  for(String key:stored.split("\n"))if(pkg.equals(packageName(key)))return true;
  return false;
 }
 static boolean replace(List<String> ordered,String missing,String replacement){
  int index=ordered.indexOf(missing);
  if(index<0||packageName(replacement).isEmpty())return false;
  for(String key:ordered)if(!key.equals(missing)&&packageName(key).equals(packageName(replacement)))return false;
  if(missing.equals(replacement))return false;
  ordered.set(index,replacement);
  return true;
 }
}
