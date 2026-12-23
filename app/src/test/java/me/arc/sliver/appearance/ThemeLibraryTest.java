package me.arc.sliver.appearance;

import java.util.ArrayList;

public final class ThemeLibraryTest {
 private static void check(boolean valid){if(!valid)throw new AssertionError();}
 public static void main(String[] args){
  check(SliverTheme.backdrop(2,SliverTheme.SILVER,2,40)>>>24==102);
  check(SliverTheme.backdrop(2,SliverTheme.SILVER,SliverTheme.PHOTO,100)==0);
  int custom=0xffbb55ff;
  check(SliverTheme.customSurface(custom)&&SliverTheme.surface(custom)==custom);
  check(SliverTheme.contrast(0xfff6f8fd,SliverTheme.card(custom))>5);
  ArrayList<ThemeLibrary.Recipe> themes=ThemeLibrary.read("broken");
  check(ThemeLibrary.save(themes,new ThemeLibrary.Recipe("Mint | Glass",SliverTheme.SILVER,custom,3,41,true)));
  ArrayList<ThemeLibrary.Recipe> again=ThemeLibrary.read(ThemeLibrary.write(themes));
  check(again.size()==1&&again.get(0).name.equals("Mint Glass")&&again.get(0).opacity==41&&again.get(0).surface==custom&&again.get(0).clock==-1);
  check(ThemeLibrary.save(again,new ThemeLibrary.Recipe("mint glass",0xff88ffaa,0,0,0,false))&&again.size()==1);
  check(ThemeLibrary.save(again,new ThemeLibrary.Recipe("Orbit",SliverTheme.SILVER,16,1,74,true,14)));
  ArrayList<ThemeLibrary.Recipe> mixed=ThemeLibrary.read(ThemeLibrary.write(again));
  check(mixed.size()==2&&mixed.get(0).clock==-1&&mixed.get(1).clock==14);
  check(ThemeLibrary.read("Legacy|-1|2|0|100|0|bad").get(0).clock==-1);
  System.out.println("Theme editor, opacity and saved theme tests passed.");
 }
}
