package me.arc.sliver;
public final class InnerHomeCompositionTest {
 public static void main(String[] args){
  int width=360,height=800;
  check(InnerHomeComposition.heroTop(width,height)==184);
  check(InnerHomeComposition.heroGutter(width)>=InnerHomeComposition.gutter(width));
  check(InnerHomeComposition.inlineMedia(width,height));
  check(!InnerHomeComposition.inlineMedia(600,360));
  check(InnerHomeComposition.heroTop(800,360)<42);
 }
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
}
