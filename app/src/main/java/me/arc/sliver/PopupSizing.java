package me.arc.sliver;

/** Cover sheets fit short displays without pushing their controls off the edge. */
final class PopupSizing {
 private PopupSizing(){}
 static int width(int screen,boolean compact){
  return Math.max(1,Math.min(compact?420:464,screen-(compact?20:40)));
 }
 static int body(int height,int controls,boolean keyboard){
  return Math.max(keyboard?42:56,Math.min(keyboard?130:340,height-Math.max(0,controls)));
 }
 static boolean stack(int actions,int width,float font){
  return actions>2||(actions==2&&(width<324||font>1.25f));
 }
}
