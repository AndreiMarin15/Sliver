package me.arc.sliver.navigation;

public final class CoverSearchMathTest {
 private static void expect(String expr,String expected){
  String actual=CoverSearchMath.answer(expr);
  if(!java.util.Objects.equals(expected,actual))throw new AssertionError(expr+": "+actual);
 }
 public static void main(String[] args){
  expect("10 × (20 - 3)","170");
  expect("2^3^2","512");
  expect("5%","0.05");
  expect("=1000","1000");
  expect("93000/22/8","528.4090909090909");
  expect("-2^2","-4");
  expect("2048",null);
  expect("1/0",null);
  expect("1+.",null);
  expect("2^100",null);
  expect("melonDS",null);
 }
}
