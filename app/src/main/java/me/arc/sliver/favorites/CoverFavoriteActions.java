package me.arc.sliver.favorites;

import java.util.ArrayList;
import java.util.List;

/** Edits one app by package without rebuilding or dropping unresolved Favorite slots. */
public final class CoverFavoriteActions {
 public static final int PIN=0,RESTORE=1,PROMOTE=2,ALREADY_FIRST=3;
 private CoverFavoriteActions(){}
 public static ArrayList<String> read(String raw){
  ArrayList<String> keys=new ArrayList<>();
  for(String key:raw.split("\n"))if(!key.isEmpty())keys.add(key);
  return keys;
 }
 public static int action(List<String> keys,String chosen){
  String pkg=FavoriteRecovery.packageName(chosen);
  if(pkg.isEmpty())return ALREADY_FIRST;
  for(int i=0;i<keys.size();i++){
   String key=keys.get(i);
   if(pkg.equals(FavoriteRecovery.packageName(key)))
    return key.equals(chosen)?i==0?ALREADY_FIRST:PROMOTE:RESTORE;
  }
  return PIN;
 }
 public static boolean apply(List<String> keys,String chosen,int expected){
  if(action(keys,chosen)!=expected||expected==ALREADY_FIRST)return false;
  String pkg=FavoriteRecovery.packageName(chosen);
  if(expected==PIN){keys.add(chosen);return true;}
  if(expected==RESTORE){
   for(int i=0;i<keys.size();i++)if(pkg.equals(FavoriteRecovery.packageName(keys.get(i)))){
    keys.set(i,chosen);return true;
   }
  }
  if(expected==PROMOTE&&keys.remove(chosen)){keys.add(0,chosen);return true;}
  return false;
 }
}
