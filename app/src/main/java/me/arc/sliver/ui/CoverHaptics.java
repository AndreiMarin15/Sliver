package me.arc.sliver.ui;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** Touch feedback is opt-out on Direct Cover and always follows Android’s haptic setting. */
public final class CoverHaptics {
 public static final String KEY="direct_cover_touch_feedback";
 private CoverHaptics(){}
 public static boolean enabled(Context c){return c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(KEY,true);}
 public static void tick(View view){perform(view,HapticFeedbackConstants.CLOCK_TICK);}
 public static void hold(View view){perform(view,HapticFeedbackConstants.LONG_PRESS);}
 public static void confirm(View view){
  perform(view,android.os.Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.VIRTUAL_KEY);
 }
 private static void perform(View view,int effect){
  if(view.isAttachedToWindow()&&enabled(view.getContext()))view.performHapticFeedback(effect);
 }
}
