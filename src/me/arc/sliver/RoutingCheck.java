package me.arc.sliver;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.View;

final class RoutingCheck {
 private RoutingCheck(){}
 static String report(Activity activity){
  View decor=activity.getWindow().getDecorView();
  Display d=decor.getDisplay();
  Configuration configuration=activity.getResources().getConfiguration();
  boolean secondary=activity.getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS);
  int id=d==null?-1:d.getDisplayId();
  String allowed="Unknown";
  if(id>=0){
   try{
    ActivityManager am=activity.getSystemService(ActivityManager.class);
    if(am!=null)allowed=am.isActivityStartAllowedOnDisplay(activity,id,new Intent(activity,MainActivity.class))?"Yes":"No";
   }catch(RuntimeException ignored){}
  }
  int other=0;
  try{
   DisplayManager dm=activity.getSystemService(DisplayManager.class);
   if(dm!=null) for(Display display:dm.getDisplays())if(display!=null&&display.isValid()&&display.getDisplayId()!=Display.DEFAULT_DISPLAY)other++;
  }catch(RuntimeException ignored){}
  String role="Unknown";
  try{
   android.app.role.RoleManager roles=activity.getSystemService(android.app.role.RoleManager.class);
   if(roles!=null&&roles.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME))role=roles.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)?"Yes":"No";
  }catch(RuntimeException ignored){}
  return "Sliver 6.45\nCurrent display: "+(id<0?"Unknown":id==Display.DEFAULT_DISPLAY?"Default (0)":"Secondary ("+id+")")+
   "\nWindow size: "+configuration.screenWidthDp+" × "+configuration.screenHeightDp+" dp"+
   "\nSecondary displays visible: "+other+
   "\nSecondary activity support: "+(secondary?"Yes":"No")+
   "\nAllow Sliver on this display: "+allowed+
   "\nSliver is the default Home app: "+role;
 }
}
