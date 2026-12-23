package me.arc.sliver.cover;

import me.arc.sliver.favorites.CoverAppMatch;
public final class DirectOverlayPolicy{
 public static float railSlot(float y,int span,int count){
  return span<=0||count<=0?0:Math.max(0,Math.min(count-1,y*count/span-.5f));
 }
 static float railBend(float trackIndex,float fingerIndex){
  float n=(trackIndex-fingerIndex)/4f;return (float)Math.exp(-n*n*.67f);
 }
 public static boolean closePull(float x,float y,float cutoff,int direction){
  return y*direction>=cutoff&&Math.abs(y)>Math.abs(x)*1.25f;
 }
 public static boolean sideSwipe(float x,float y,float cutoff){
  return Math.abs(x)>=cutoff&&Math.abs(x)>Math.abs(y)*1.35f;
 }
 public static boolean stillTap(float x,float y,float slop,int pointers){return pointers==1&&x*x+y*y<=slop*slop;}
 public static boolean commitNoticeSwipe(float x,float y,float width,long ms){
  float distance=Math.min(64f,Math.max(38f,width*.18f));
  if(sideSwipe(x,y,distance))return true;
  return ms>0&&ms<220&&sideSwipe(x,y,28f)&&Math.abs(x)*1000/ms>=290f;
 }
 public static boolean cutoutTouchesLeft(int cutoutStart,int width){
  return width>0&&cutoutStart<width*.46f;
 }
 public static int fitLeftFavorites(int viewport,int count,int minimum,int preferred,int extra){
  return fitFavoriteHeight(viewport,count,minimum,preferred+(viewport>0&&count>=4?extra:0));
 }
 public static char releasedLetter(Character visible,char up){return visible==null?up:visible;}
 static int railRank(char key){return key==TOOLS?28:key=='#'?27:key>='A'&&key<='Z'?key-'A'+1:0;}
 public static Character resolveAnchor(Character wanted,Iterable<Character> present){
  if(wanted==null)return null;
  Character previous=null;
  for(char key:present){
   if(railRank(key)>=railRank(wanted))return key;
   previous=key;
  }
  return previous;
 }
 static int anchorTail(int viewport,int remainingRows,int minimumRow){
  return Math.max(0,viewport-remainingRows*minimumRow);
 }
 static boolean anchorLanded(int first,int intended){return first>=intended&&first<=intended+1;}
 public static final char TOOLS='~';
 public static boolean previewIncludes(Character preview,char group){return preview==null||preview==group;}
 public static int railTop(int height,int bottom,int minTrack){
  return Math.max(0,Math.min(Math.round(height*.36f),bottom-minTrack));
 }
 public static char section(String title){
  String s=CoverAppMatch.normalize(title);
  char c=s.isEmpty()?'#':Character.toUpperCase(s.charAt(0));
  return c>='A'&&c<='Z'?c:'#';
 }
 public static int order(char group){return group=='#'?Integer.MAX_VALUE:group;}
 public static int letterAt(float y,int height,int count){
  if(height<=0||count<=0)return 0;
  return Math.max(0,Math.min(count-1,(int)(y*count/height)));
 }
 static int fitFavoriteHeight(int viewport,int count,int minimum,int preferred){
  if(viewport<=0||count<=0)return preferred;
  return Math.max(minimum,Math.min(preferred,viewport/count));
 }
 public static String shortEvent(String text){
  if(text==null)return "";
  String clean=text.trim();
  int chars=clean.codePointCount(0,clean.length());
  return chars<=19?clean:clean.substring(0,clean.offsetByCodePoints(0,18)).trim()+"…";
 }
 public static float resistedPull(float delta){return Math.copySign(35f*(float)(1-Math.exp(-Math.abs(delta)/72f)),delta);}
 public static float spring(float t){return t>=1f?0f:(float)(Math.exp(-6.4f*t)*Math.cos(9.1f*t));}
 public static int verticalAction(float distance){return distance<=-34f?-1:distance>=34f?1:0;}
 private DirectOverlayPolicy(){}
}
