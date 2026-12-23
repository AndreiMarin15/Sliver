package me.arc.sliver.settings;

/** Place fixed controls only where they cannot starve the scrolling viewport. */
public final class SettingsViewport {
 private SettingsViewport(){}
 public static boolean compact(boolean secondary,int screenWidthDp,int screenHeightDp,int windowHeightDp,float fontScale){
  if(secondary)return true;
  int height=windowHeightDp>0?(screenHeightDp>0?Math.min(screenHeightDp,windowHeightDp):windowHeightDp):screenHeightDp;
  float textScale=Math.max(1f,Math.min(fontScale,1.55f));
  return height>0&&height/textScale<=620||screenWidthDp>0&&screenWidthDp<=340;
 }
}
