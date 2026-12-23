package me.arc.sliver;

import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;

/** Full-size native Sliver scrub, launched on the guarded cover display without a widget. */
public final class DirectCoverHome extends CardScrub implements DisplayManager.DisplayListener {
 private boolean watching;
 private Display here(){return Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();}
 boolean onCover(){
  Display d=here(),outer=DirectCoverDisplay.current(this);
  return DirectCoverService.active()&&d!=null&&outer!=null&&d.getDisplayId()==outer.getDisplayId();
 }
 private void guard(){if(!onCover()&&!isFinishing())finish();}
 @Override protected void onCreate(Bundle b){
  if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
  super.onCreate(b);
  if(isFinishing())return;
  if(Build.VERSION.SDK_INT>=21){getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);}
  DisplayManager dm=getSystemService(DisplayManager.class);
  if(dm!=null){dm.registerDisplayListener(this,new Handler(Looper.getMainLooper()));watching=true;}
 }
 @Override protected void onResume(){super.onResume();guard();if(!isFinishing())DirectCoverService.home(this,true);}
 @Override protected void onPause(){DirectCoverService.home(this,false);super.onPause();}
 @Override public void onWindowFocusChanged(boolean has){super.onWindowFocusChanged(has);if(has)guard();}
 @Override public void onDisplayAdded(int id){guard();}
 @Override public void onDisplayChanged(int id){guard();}
 @Override public void onDisplayRemoved(int id){guard();}
 @Override protected void onDestroy(){
  DisplayManager dm=getSystemService(DisplayManager.class);if(watching&&dm!=null)dm.unregisterDisplayListener(this);
  super.onDestroy();
 }
}
