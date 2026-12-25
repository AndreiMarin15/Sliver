package me.arc.sliver.nowbar;

/** A note card has actions in both the empty and populated states. */
public final class PocketListPresentation {
 public final String primary;
 public final boolean quickDone,expandedDone,showActions;
 public final int height;
 private PocketListPresentation(boolean pinned,boolean next,boolean expanded){
  primary=pinned?"Edit note":"New note";
  quickDone=pinned&&next&&!expanded;
  expandedDone=pinned&&next&&expanded;
  showActions=expanded;
  height=expanded?(expandedDone?162:110):54;
 }
 public static PocketListPresentation of(boolean pinned,boolean next,boolean expanded){
  return new PocketListPresentation(pinned,next,expanded);
 }
}
