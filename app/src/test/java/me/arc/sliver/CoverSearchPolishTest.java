package me.arc.sliver;

import me.arc.sliver.favorites.CoverAppMatch;
import me.arc.sliver.favorites.CoverFavoriteActions;

import java.util.ArrayList;
import java.util.Arrays;

final class CoverSearchPolishTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 static int rank(String label,String query){return new CoverAppMatch(label).rank(new CoverAppMatch.Query(query));}
 public static void main(String[] args){
  check(rank("Cámara","camara")==0);
  check(rank("Google Maps","goo")==1);
  check(rank("Google Maps","maps")==2);
  check(rank("Google Maps","go ma")==2);
  check(rank("CO-OP TD","coopt")==3);
  check(rank("YouTube Music","ym")==4);
  check(rank("YouTube Music","tube")==5);
  check(rank("YouTube Music","#music")==CoverAppMatch.NONE);
  check(rank("YouTube Music","reddit")==CoverAppMatch.NONE);
  check(rank("Filipino / English","fil en")==2);

  ArrayList<String> keys=CoverFavoriteActions.read("missing/old\nmap/main\nrest/old");
  check(CoverFavoriteActions.action(keys,"music/main")==CoverFavoriteActions.PIN);
  check(CoverFavoriteActions.apply(keys,"music/main",CoverFavoriteActions.PIN));
  check(keys.equals(Arrays.asList("missing/old","map/main","rest/old","music/main")));
  check(!CoverFavoriteActions.apply(keys,"music/main",CoverFavoriteActions.PIN));
  check(CoverFavoriteActions.apply(keys,"rest/new",CoverFavoriteActions.RESTORE));
  check(keys.equals(Arrays.asList("missing/old","map/main","rest/new","music/main")));
  check(CoverFavoriteActions.apply(keys,"map/main",CoverFavoriteActions.PROMOTE));
  check(keys.equals(Arrays.asList("map/main","missing/old","rest/new","music/main")));
  check(!CoverFavoriteActions.apply(keys,"map/main",CoverFavoriteActions.PROMOTE));
  check(!CoverFavoriteActions.apply(keys,"invalid",CoverFavoriteActions.PIN));
 }
}
