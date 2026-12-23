package me.arc.sliver.icons;

import java.util.HashMap;
import java.util.HashSet;

/** Component mappings take precedence; package fallback never guesses between distinct icons. */
final class IconPackMapping<T> {
 private final HashMap<String,T> exact=new HashMap<>(), byPackage=new HashMap<>(), inferred=new HashMap<>();
 private final HashSet<String> ambiguous=new HashSet<>();
 private static final String PKG="[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*";
 static String normalize(String component){
  if(component==null||component.length()>550)return null;
  String name=component.trim();
  if(name.startsWith("ComponentInfo{")&&name.endsWith("}"))name=name.substring(14,name.length()-1).trim();
  if(name.matches(PKG))return name;
  int slash=name.indexOf('/');
  if(slash<1||slash!=name.lastIndexOf('/'))return null;
  String pkg=name.substring(0,slash),cls=name.substring(slash+1);
  if(!pkg.matches(PKG))return null;
  if(cls.startsWith("."))cls=pkg+cls;
  if(!cls.matches("[A-Za-z0-9_$]+(?:\\.[A-Za-z0-9_$]+)*"))return null;
  return pkg+"/"+cls;
 }
 void put(String component,T drawable){
  String key=normalize(component);
  if(key==null||drawable==null)return;
  int slash=key.indexOf('/');
  if(slash<0){if(!byPackage.containsKey(key))byPackage.put(key,drawable);return;}
  if(exact.containsKey(key))return;
  exact.put(key,drawable);
  String pkg=key.substring(0,slash);
  T previous=inferred.get(pkg);
  if(previous==null)inferred.put(pkg,drawable);
  else if(!previous.equals(drawable))ambiguous.add(pkg);
 }
 T get(String component){
  String key=normalize(component);
  if(key==null)return null;
  T match=exact.get(key);
  if(match!=null)return match;
  int slash=key.indexOf('/');
  String pkg=slash<0?key:key.substring(0,slash);
  match=byPackage.get(pkg);
  return match!=null||ambiguous.contains(pkg)?match:inferred.get(pkg);
 }
 boolean isEmpty(){return exact.isEmpty()&&byPackage.isEmpty();}
}
