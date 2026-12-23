package me.arc.sliver;
public final class InnerHomePrefsTest {
 public static void main(String[] args){
  if(!InnerHomePrefs.mainDisplay(0)||InnerHomePrefs.mainDisplay(1)||InnerHomePrefs.mainDisplay(8))
   throw new AssertionError("Inner Home only on Android's main display");
  String inner="a.pkg/.Old\nb.pkg/.Main";
  String cover="a.pkg/.New\nc.pkg/.Main\nc.pkg/.Other\ninvalid";
  if(!InnerHomePrefs.merge(inner,cover).equals(inner+"\nc.pkg/.Main"))throw new AssertionError("Copy merges without replacing current pins");
  if(InnerHomePrefs.PINS.equals("pins"))throw new AssertionError("Cover favorites must remain separate");
  System.out.println("Inner Home display isolation and one-way Favorite copy passed.");
 }
}
