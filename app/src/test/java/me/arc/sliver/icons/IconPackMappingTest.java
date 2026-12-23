package me.arc.sliver.icons;

final class IconPackMappingTest {
 private static void want(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  IconPackMapping<String> icons=new IconPackMapping<>();
  icons.put("ComponentInfo{com.test/.First}","heart");
  want("heart".equals(icons.get("com.test/com.test.First")));
  want("heart".equals(icons.get("com.test/.Renamed")));
  icons.put("ComponentInfo{com.test/com.test.Second$Inner}","bow");
  want("bow".equals(icons.get("com.test/.Second$Inner")));
  want(icons.get("com.test/.Renamed")==null);
  icons.put("com.test","fallback");
  want("fallback".equals(icons.get("com.test/.Renamed")));
  want("heart".equals(icons.get("com.test/.First")));
  icons.put("com.test/.First","duplicate");
  want("heart".equals(icons.get("com.test/.First")));
  want(IconPackMapping.normalize("ComponentInfo{../other}")==null);
  want(IconPackMapping.normalize("x/y/z")==null);
  want(icons.get("com.unknown/.Main")==null);
  System.out.println("Icon pack component mapping and fallback tests passed.");
 }
}
