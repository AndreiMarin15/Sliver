package me.arc.sliver;

/** Keep showing usable results while a catalog refresh is pending or fails. */
final class GridDrawerState {
 static final int READY=0,LOADING=1,EMPTY=2,ERROR=3;
 static int resolve(boolean hasApps,boolean loading,boolean failed){
  return hasApps?READY:loading?LOADING:failed?ERROR:EMPTY;
 }
 static String copy(int state){
  switch(state){
   case LOADING:return "Loading apps…";
   case ERROR:return "Couldn’t load apps. Tap to retry.";
   case EMPTY:return "No apps are available on the cover.\nCheck the cover app filter in Settings.";
   default:return "";
  }
 }
 private GridDrawerState(){}
}
