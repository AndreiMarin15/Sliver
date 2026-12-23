package me.arc.sliver.nowbar;

/** The cover can show other resumable players without changing the widget's single owner. */
final class CoverPlaybackStack {
 static final int LIMIT=8;
 static int rank(boolean playing,boolean paused,boolean resumable,boolean played,boolean notice,boolean hasTrack){
  if(playing)return 2;
  return paused&&resumable&&hasTrack&&(played||notice)?1:0;
 }
 private CoverPlaybackStack(){}
}
