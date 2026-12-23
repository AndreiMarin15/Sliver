package me.arc.sliver.nowbar;


public final class WidgetLiveMediaOwnerTest {
 private static void check(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  WidgetLiveMedia.PlaybackOwner<String> p=new WidgetLiveMedia.PlaybackOwner<>();
  // An initial paused controller has no ownership.
  p.onPlayback("old",false,true);check(!p.owns("old"));
  p.onPlayback("current",true,false);p.adopt("current");check(p.owns("current"));
  p.onPlayback("current",false,true);check(p.owns("current")&&!p.owns("old"));
  p.dismiss("current",true);check(!p.owns("current")&&!p.owns("old")&&!p.canPlay("current"));
  p.onPlayback("current",false,true);check(!p.canPlay("current"));
  p.onPlayback("current",true,false);p.adopt("current");check(p.owns("current"));
  p.dismiss("current",false);p.onPlayback("current",false,false);
  p.onPlayback("current",true,false);check(!p.canPlay("current"));
  p.onPlayback("current",false,true);p.onPlayback("current",true,false);check(p.canPlay("current"));
  p.adopt("current");p.adopt("second");check(!p.owns("current")&&p.owns("second"));
  p.release();check(!p.owns("current")&&!p.owns("second"));
  p.clear();
  check(p.seedPaused("postedPaused")&&p.owns("postedPaused"));
  check(!p.seedPaused("anotherPaused"));
  p.dismiss("postedPaused",true);
  check(!p.seedPaused("postedPaused")&&!p.seedPaused("anotherPaused"));
  p.onPlayback("postedPaused",true,false);
  p.adopt("postedPaused");
  check(p.owns("postedPaused"));
  p.clear();check(p.seedPaused("afterStart"));
  System.out.println("Playback ownership tests passed.");
 }
}
