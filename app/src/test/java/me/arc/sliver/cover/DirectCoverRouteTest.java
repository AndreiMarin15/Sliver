package me.arc.sliver.cover;
public final class DirectCoverRouteTest{
 static void check(boolean want,boolean actual,String name){if(want!=actual)throw new AssertionError(name);}
 static boolean route(boolean support,boolean allow,boolean unlock,boolean innerOff,boolean coverOn,int id,boolean ext,int w,int h){
  return DirectCoverRoute.eligible(support,allow,unlock,innerOff,coverOn,id,ext,w,h);
 }
 public static void main(String[] args){
  check(true,DirectCoverRoute.supported("Samsung","SM-F766B"),"Flip");
  check(false,DirectCoverRoute.supported("Samsung","SM-F956B"),"Fold");
  check(false,DirectCoverRoute.supported("Google","SM-F766B"),"non-Samsung");
  check(true,route(true,true,true,true,true,1,false,474,523),"cover");
  check(false,route(true,true,true,true,true,0,false,474,523),"main");
  check(false,route(true,true,true,true,true,2,false,474,523),"unexpected display");
  check(false,route(true,true,true,true,true,1,true,474,523),"presentation");
  check(false,route(true,true,true,false,true,1,false,474,523),"inner display on");
  check(false,route(true,true,true,true,false,1,false,474,523),"screen off");
  check(false,route(true,true,false,true,true,1,false,474,523),"locked");
  check(false,route(true,false,true,true,true,1,false,474,523),"overlay disabled");
  check(false,route(false,true,true,true,true,1,false,474,523),"unsupported");
  check(false,route(true,true,true,true,true,1,false,474,850),"shape");
  check(false,route(true,true,true,true,true,1,false,160,180),"size");
  System.out.println("14 Direct Cover routing checks passed");
 }
}
