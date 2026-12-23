package me.arc.sliver.navigation;
final class ScrubPreferencesTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(ScrubPreferences.maxBend(96,-1)==0);
  check(ScrubPreferences.maxBend(96,ScrubPreferences.DEFAULT_CURVE)>49);
  check(ScrubPreferences.maxBend(96,101)==72);
  check(ScrubPreferences.maxBend(37,100)==13);
  check(ScrubArc.offset(2,true,72)>ScrubArc.offset(2,true,0));
  check(ScrubArc.offset(-2,true,72)==ScrubArc.offset(2,true,72));
  check(ScrubArc.offset(5,false,100)==0);
  check(ScrubArc.curve(.43f)==0&&ScrubArc.visibility(.43f)>0);
 }
}
