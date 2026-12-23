package me.arc.sliver;

final class RecentsTest {
 public static void main(String[] args){
  expect("b,a,c",Recents.collect("a\nb\nc\nb\n","b"));
  expect("new,a,b,c,d,e",Recents.collect("a\nb\nc\nd\ne\nf\ng","new"));
  expect("a,b,c,d,e,f",Recents.collect("a\na\nb\nc\nd\ne\nf\ng",null));
  expect("",Recents.collect("",null));
  System.out.println("Recents MRU checks passed.");
 }
 private static void expect(String expected,java.util.List<String> actual){
  if(!expected.equals(String.join(",",actual)))throw new AssertionError(actual);
 }
}
