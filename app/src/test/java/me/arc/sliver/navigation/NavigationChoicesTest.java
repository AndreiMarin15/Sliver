package me.arc.sliver.navigation;
final class NavigationChoicesTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  check(NavigationChoices.LABELS.length==3);
  for(int from:new int[]{0,2,4})for(int to:new int[]{0,2,4}){
   int old=NavigationChoices.coverCollectionId(from,12,0,-1);
   int applied=NavigationChoices.coverCollectionId(to,13,0,-1);
   check(old!=applied);
   check(applied==NavigationChoices.coverCollectionId(to,13,0,-1));
   if(from!=to)check(old!=NavigationChoices.coverCollectionId(to,12,0,-1));
   check(NavigationChoices.coverCollectionId(from,12,0,1)!=old);
  }
  check(NavigationChoices.coverCollectionId(4,12,1,-1)!=NavigationChoices.coverCollectionId(4,12,0,-1));
  check(NavigationChoices.mode(0)==0&&NavigationChoices.mode(1)==2&&NavigationChoices.mode(2)==4);
  check(NavigationChoices.row(1)==1&&NavigationChoices.row(3)==1);
  check(NavigationChoices.fromFlags(false,false,true,false)==2);
  check(NavigationChoices.fromFlags(false,false,false,true)==2);
  check(NavigationChoices.fromFlags(true,true,true,true)==4);
  check(NavigationChoices.fromFlags(false,false,false,false)==0);
 }
}
