package me.arc.sliver.navigation;

/** Retain stable stored IDs when removing choices from the UI. */
public final class NavigationChoices {
 public static final String[] LABELS={"Continuous list","Favorites + Scrub","Tap Pages"};
 private static final int[] IDS={0,2,4};
 private NavigationChoices(){}
 public static int canonical(int id){
  switch(id){case 1:case 2:case 3:return 2;case 4:return 4;default:return 0;}
 }
 public static int row(int id){
  int mode=canonical(id);
  for(int i=0;i<IDS.length;i++)if(IDS[i]==mode)return i;
  return 0;
 }
 public static int mode(int row){return row>=0&&row<IDS.length?IDS[row]:0;}
 // Give each top-level mode its own view identity. Normal updates in the
 // same mode can recycle rows; applying a mode or flipping a page cannot.
 public static int coverCollectionId(int mode,int epoch,int page,int openFolder){
  int group=openFolder>=0?3:row(mode);
  int slot=openFolder>=0?openFolder:mode==4?page:0;
  return (group<<29)|((epoch&0x1ffff)<<12)|(slot&0xfff);
 }
 public static int fromFlags(boolean tapPages,boolean listScrub,boolean letterCards,boolean scrollCards){
  return tapPages?4:listScrub||letterCards||scrollCards?2:0;
 }
}
