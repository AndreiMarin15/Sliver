package me.arc.sliver;

import me.arc.sliver.cover.DirectCoverRoute;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Display;

final class DirectCoverDisplay {
 static boolean supported(){return DirectCoverRoute.supported(Build.MANUFACTURER,Build.MODEL);}
 static Display current(Context c){
  try{return find(c);}catch(RuntimeException e){return null;}
 }
 static boolean coverAwake(Context c){
  try{
   if(!supported())return false;
   DisplayManager dm=c.getSystemService(DisplayManager.class);
   if(dm==null)return false;
   Display inner=dm.getDisplay(Display.DEFAULT_DISPLAY),cover=dm.getDisplay(1);
   return inner!=null&&cover!=null&&cover.isValid()&&inner.getState()==Display.STATE_OFF&&cover.getState()==Display.STATE_ON;
  }catch(RuntimeException unavailable){return false;}
 }
 private static Display find(Context c){
  if(!supported())return null;
  DisplayManager dm=c.getSystemService(DisplayManager.class);
  if(dm==null)return null;
  Display inner=dm.getDisplay(Display.DEFAULT_DISPLAY), cover=dm.getDisplay(1);
  if(inner==null||cover==null||!cover.isValid())return null;
  // Ordinary inner-screen use and screen-off retries cannot attach a cover window.
  // Reject those states before checking permissions, keyguard, routing and geometry.
  boolean innerOff=inner.getState()==Display.STATE_OFF,coverOn=cover.getState()==Display.STATE_ON;
  if(!innerOff||!coverOn||!Settings.canDrawOverlays(c)||!LabNotifications.unlocked(c))return null;
  for(Display d:dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION))
   if(d.getDisplayId()==cover.getDisplayId())return null;
  if(Build.VERSION.SDK_INT>=31&&cover.getDeviceProductInfo()!=null&&cover.getDeviceProductInfo().getConnectionToSinkType()>=2)return null;
  if((cover.getFlags()&Display.FLAG_SECURE)==0)return null;
  Point size=new Point();cover.getRealSize(size);
  DisplayMetrics metrics=new DisplayMetrics();cover.getRealMetrics(metrics);
  return metrics.density>0&&DirectCoverRoute.eligible(true,true,true,innerOff,
   coverOn,cover.getDisplayId(),false,
   Math.round(size.x/metrics.density),Math.round(size.y/metrics.density))?cover:null;
 }
 static boolean canLaunch(Context c,Intent i,int id){
  try {
   ActivityManager am=c.getSystemService(ActivityManager.class);
   return id==1&&am!=null&&am.isActivityStartAllowedOnDisplay(c,id,i);
  }catch(RuntimeException e){return false;}
 }
 static boolean launch(Context c,Intent i,int id){
  try {
   Display outer=current(c);
   if(outer==null||outer.getDisplayId()!=id||!canLaunch(c,i,id))return false;
   ActivityOptions o=ActivityOptions.makeBasic();o.setLaunchDisplayId(id);
   c.startActivity(i,o.toBundle());return true;
  }catch(RuntimeException e){return false;}
 }
 private DirectCoverDisplay(){}
}
