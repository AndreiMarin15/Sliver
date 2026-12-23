package me.arc.sliver;
public final class InnerHomeScrubCompositionTest {
 public static void main(String[] args) {
  check(InnerHomeComposition.heroTop(360,320)<InnerHomeComposition.heroTop(360,800));
  check(InnerHomeComposition.heroTop(0,800)==0);
  check(InnerHomeComposition.favoriteRow(false)>InnerHomeComposition.favoriteRow(true));
  check(InnerHomeComposition.columns(360)==4);
  check(InnerHomeComposition.favoritesGap(360,800)>InnerHomeComposition.favoritesGap(600,360));
 }
 private static void check(boolean value){if(!value)throw new AssertionError("Inner launcher composition");}
}
