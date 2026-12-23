package me.arc.sliver.nowbar;
public final class QueueExpansionTest {
 public static void main(String[] args){
  QueueExpansion state=new QueueExpansion();
  state.bind("first");check(!state.isExpanded());
  check(state.toggle("first")&&state.isExpanded());
  state.bind("first");check(state.isExpanded());
  check(!state.toggle("stale")&&state.isExpanded());
  state.bind("second");check(!state.isExpanded());
  check(state.toggle("second")&&state.isExpanded());
  state.close();check(!state.isExpanded());
  state.bind(null);check(!state.toggle("second"));
 }
 private static void check(boolean value){if(!value)throw new AssertionError();}
}
