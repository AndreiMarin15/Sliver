package me.arc.sliver.ui;
public final class TapWindowTest {
 private static void check(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  TapWindow one=new TapWindow(280),two=new TapWindow(280);
  check(one.take(0));check(!one.take(0));check(!one.take(279));check(two.take(279));
  check(one.take(280));check(!two.take(280));check(one.take(560));
  System.out.println("Per-control tap guard checks passed.");
 }
}
