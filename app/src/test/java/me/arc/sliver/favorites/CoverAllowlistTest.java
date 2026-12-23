package me.arc.sliver.favorites;

import java.util.Collections;
import java.util.Set;

public final class CoverAllowlistTest {
 private static void check(boolean actual,boolean expected){
  if(actual!=expected)throw new AssertionError("Expected "+expected+" but got "+actual);
 }
 public static void main(String[] args){
  Set<String> selected=Collections.singleton("selected.app");
  Set<String> hidden=Collections.singleton("selected.app");
  check(CoverAllowlist.allows(false,selected,"other.app"),true);
  check(CoverAllowlist.allows(true,selected,"selected.app"),true);
  check(CoverAllowlist.allows(true,selected,"other.app"),false);
  check(CoverAllowlist.visible(true,selected,hidden,"other.app",true),false);
  check(CoverAllowlist.visible(true,selected,hidden,"selected.app",false),true);
  check(CoverAllowlist.visible(false,selected,hidden,"selected.app",false),false);
  check(CoverAllowlist.visible(false,selected,hidden,"selected.app",true),true);
  check(CoverAllowlist.visible(false,selected,hidden,"other.app",false),true);
  check(CoverAllowlist.allows(true,Collections.<String>emptySet(),"selected.app"),false);
  System.out.println("Cover allowlist tests passed.");
 }
}
