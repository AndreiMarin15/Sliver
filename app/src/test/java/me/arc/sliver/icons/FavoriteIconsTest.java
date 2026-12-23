package me.arc.sliver.icons;

public final class FavoriteIconsTest {
 public static void main(String[] args) {
  check(FavoriteIcons.dp(FavoriteIcons.DEFAULT)==28);
  check(FavoriteIcons.dp(-1)==28&&FavoriteIcons.dp(99)==28);
  check(FavoriteIcons.dp(0)<FavoriteIcons.dp(1)&&FavoriteIcons.dp(1)<FavoriteIcons.dp(2));
  check(FavoriteIcons.rowHeight(38,FavoriteIcons.dp(3))==44);
  check(FavoriteIcons.rowHeight(38,FavoriteIcons.dp(2))==38);
  check(FavoriteIcons.rowHeight(45,FavoriteIcons.dp(3))==45);
 }
 private static void check(boolean ok){if(!ok)throw new AssertionError("cover icon dimensions");}
}
