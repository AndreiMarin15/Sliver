package me.arc.sliver.favorites;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class FavoriteRecovery {
 private FavoriteRecovery(){}
 public static List<String> missing(List<String> ordered,Collection<String> launchable){
  ArrayList<String> missing=new ArrayList<>();
  for(String key:ordered)if(!launchable.contains(key))missing.add(key);
  return missing;
 }
 public static String packageName(String key){
  int slash=key.indexOf('/');
  return slash>0&&slash+1<key.length()?key.substring(0,slash):"";
 }
 public static boolean watches(String stored,String pkg){
  if(pkg==null||pkg.isEmpty())return false;
  for(String key:stored.split("\n"))if(pkg.equals(packageName(key)))return true;
  return false;
 }
 public static boolean replace(List<String> ordered,String missing,String replacement){
  int index=ordered.indexOf(missing);
  if(index<0||packageName(replacement).isEmpty())return false;
  for(String key:ordered)if(!key.equals(missing)&&packageName(key).equals(packageName(replacement)))return false;
  if(missing.equals(replacement))return false;
  ordered.set(index,replacement);
  return true;
 }
}
