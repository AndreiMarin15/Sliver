package me.arc.sliver.navigation;
public final class CoverDockPolicyTest{
 public static void main(String[] args){
  if(!CoverDockPolicy.show(true,true,365,144))throw new AssertionError("enabled Favorites dock");
  if(CoverDockPolicy.show(false,true,365,144))throw new AssertionError("respects opt-out");
  if(CoverDockPolicy.show(true,false,365,144))throw new AssertionError("no dock outside Favorites");
  if(CoverDockPolicy.show(true,true,142,144))throw new AssertionError("don't clip the side");
  if(CoverDockPolicy.fitMinimum(230,6,38,32)!=38)throw new AssertionError("standard height if ample");
  if(CoverDockPolicy.fitMinimum(214,6,38,32)!=35)throw new AssertionError("slightly tighten instead of dropping dock");
  if(CoverDockPolicy.fitMinimum(130,9,38,32)!=32)throw new AssertionError("keep tappable rows");
  if(CoverDockPolicy.overlaps(32,176,220,395))throw new AssertionError("right camera does not lift left dock");
  if(!CoverDockPolicy.overlaps(32,176,150,230))throw new AssertionError("camera overlapping any shortcut is protected");
  if(CoverDockPolicy.overlaps(32,176,176,210))throw new AssertionError("adjacent is not overlapping");
  if(CoverDockPolicy.bottom(3,15,0,0,0)!=15)throw new AssertionError("gesture strip remains clear");
  if(CoverDockPolicy.bottom(3,0,42,0,0)!=42)throw new AssertionError("tappable Android controls protected");
  if(CoverDockPolicy.bottom(3,11,0,51,0)!=51)throw new AssertionError("left camera bounds protected");
  if(CoverDockPolicy.bottom(3,11,0,0,121)!=121)throw new AssertionError("keyboard remains separate");
  if(CoverDockPolicy.bottom(3,0,0,0,0)!=3)throw new AssertionError("go to bottom edge when nothing reserves it");
  if(!CoverDockPolicy.launcherSurface(true,false,false))throw new AssertionError("Favorites");
  if(!CoverDockPolicy.launcherSurface(false,true,false))throw new AssertionError("A-Z preview and released drawer");
  if(CoverDockPolicy.launcherSurface(false,true,true))throw new AssertionError("make room for IME");
  if(CoverDockPolicy.launcherSurface(false,false,false))throw new AssertionError("no dock in separate tool pages");
  if(CoverDockPolicy.railBottom(380,400,18,4,44,7)!=327)throw new AssertionError("end rail above dock");
  CoverDockPolicy.Shortcut[] slots=CoverDockPolicy.defaults();
  CoverDockPolicy.assign(slots,0,CoverDockPolicy.Shortcut.APPS);
  if(!CoverDockPolicy.encode(slots).equals("APPS,NOTIFICATIONS,SEARCH"))throw new AssertionError("swapped slots");
  CoverDockPolicy.assign(slots,1,CoverDockPolicy.Shortcut.NONE);
  if(!java.util.Arrays.equals(CoverDockPolicy.read(CoverDockPolicy.encode(slots)),slots))throw new AssertionError("saved empty slot");
  if(CoverDockPolicy.read("SEARCH,SEARCH,INVALID")[1]!=CoverDockPolicy.Shortcut.NONE)throw new AssertionError("reject duplicates");
  if(CoverDockPolicy.read("SEARCH,SEARCH,INVALID")[2]!=CoverDockPolicy.Shortcut.NONE)throw new AssertionError("unknown safe");
  if(CoverDockPolicy.read("")[1]!=CoverDockPolicy.Shortcut.NOTIFICATIONS)throw new AssertionError("old installations retain defaults");
  System.out.println("Cover shortcut bottom geometry, scrub persistence and slot preferences passed.");
 }
}
