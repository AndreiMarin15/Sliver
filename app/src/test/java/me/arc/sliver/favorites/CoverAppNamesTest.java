package me.arc.sliver.favorites;
public final class CoverAppNamesTest {
 public static void main(String[] args){
  if(!CoverAppNames.clean("   My\nApp   ").equals("My App"))throw new AssertionError("single line name");
  if(!CoverAppNames.clean("a\u202Eb").equals("a b"))throw new AssertionError("remove directional controls");
  if(!CoverAppNames.clean("  ").isEmpty())throw new AssertionError("blank restores original");
  String emoji=CoverAppNames.clean("✨".repeat(50));
  if(emoji.codePointCount(0,emoji.length())!=34)throw new AssertionError("bounded label");
  System.out.println("Cover app name normalization passed.");
 }
}
