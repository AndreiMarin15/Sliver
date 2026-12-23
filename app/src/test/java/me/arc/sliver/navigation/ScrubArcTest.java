package me.arc.sliver.navigation;

public final class ScrubArcTest {
 public static void main(String[] args){
  assert ScrubArc.visibility(0)==0f : "Idle rail must be invisible";
  assert ScrubArc.visibility(.44f)==1f && ScrubArc.curve(.44f)==0f : "Straighten fully before fading";
  assert ScrubArc.visibility(.22f)==.5f && ScrubArc.curve(.22f)==0f;
  assert ScrubArc.curve(1)==1f;
  assert ScrubArc.offset(0,true)==1f;
  assert ScrubArc.offset(1,true)>.55f : "Adjacent letters should bend visibly";
  assert ScrubArc.offset(-1,true)==ScrubArc.offset(1,true);
  assert ScrubArc.offset(2,true)<ScrubArc.offset(1,true);
  assert ScrubArc.offset(4,true)==0f;
  assert ScrubArc.offset(0,false)==0f : "Respect reduced motion";
 }
}
