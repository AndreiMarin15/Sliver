package me.arc.sliver.settings;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Local settings search: aliases support everyday wording without indexing any personal data. */
public final class SettingsFind {
 public static final class Item {
  public final String icon,title,path,aliases;
  public final Runnable action;
  public Item(String icon,String title,String path,String aliases,Runnable action){
   this.icon=icon;this.title=title;this.path=path;this.aliases=aliases;this.action=action;
  }
  int rank(String query){
   String name=normalize(title),where=normalize(path),keywords=normalize(aliases);
   if(name.equals(query))return 0;
   if(name.startsWith(query))return 1;
   if(name.contains(query))return 2;
   int score=3;
   for(String word:query.split(" ")){
    if(name.contains(word))continue;
    if(keywords.contains(word))score+=1;
    else if(where.contains(word))score+=2;
    else return Integer.MAX_VALUE;
   }
   return score;
  }
 }
 static String normalize(String text){
  return Normalizer.normalize(text,Normalizer.Form.NFKD).replaceAll("\\p{M}+","")
    .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
 }
 public static List<Item> matches(List<Item> source,String raw){
  String query=normalize(raw);
  List<Item> hits=new ArrayList<>();
  if(query.isEmpty())return hits;
  for(Item i:source)if(i.rank(query)!=Integer.MAX_VALUE)hits.add(i);
  hits.sort(Comparator.comparingInt(i->i.rank(query)));return hits;
 }
 private SettingsFind(){}
}
