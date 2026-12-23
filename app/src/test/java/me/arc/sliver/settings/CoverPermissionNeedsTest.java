package me.arc.sliver.settings;
final class CoverPermissionNeedsTest {
 public static void main(String[] args){
  check(CoverPermissionNeeds.missing(false,false,false,false,false,false,false,false)==0);
  check(CoverPermissionNeeds.missing(true,false,false,false,false,false,false,false)==CoverPermissionNeeds.OVERLAY);
  check(CoverPermissionNeeds.missing(true,true,false,false,true,false,true,false)==(CoverPermissionNeeds.NOTIFICATIONS|CoverPermissionNeeds.CALENDAR));
  check(CoverPermissionNeeds.missing(true,true,true,false,true,true,true,true)==CoverPermissionNeeds.OPTIONAL_USAGE);
  check(CoverPermissionNeeds.missing(true,true,true,true,true,true,true,true)==0);
  check(CoverPermissionNeeds.missing(true,false,true,false,false,false,false,false)==CoverPermissionNeeds.OVERLAY);
 }
 private static void check(boolean pass){if(!pass)throw new AssertionError("Permission shortcuts");}
}
