package me.arc.sliver.icons;

public final class FavoriteIcons {
 public static final String KEY="cover_favorite_icon_size";
 static final int DEFAULT=1;
 static final String[] NAMES={"Small","Default","Large","Extra large"};
 private static final int[] SIZES={22,28,34,40};
 static int valid(int index){return index>=0&&index<SIZES.length?index:DEFAULT;}
 static int dp(int index){return SIZES[valid(index)];}
 static String label(int index){return NAMES[valid(index)];}
 public static int rowHeight(int current,int iconDp){return iconDp<=28?current:Math.max(current,iconDp+4);}
 private FavoriteIcons(){}
}
