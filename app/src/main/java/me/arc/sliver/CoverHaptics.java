package me.arc.sliver;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** Touch feedback is opt-out on Direct Cover and always follows Android’s haptic setting. */
final class CoverHaptics {
 static final String KEY="direct_cover_touch_feedback";
 private CoverHaptics(){}
 static boolean enabled(Context c){return c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(KEY,true);}
 static void tick(View view){perform(view,HapticFeedbackConstants.CLOCK_TICK);}
 static void hold(View view){perform(view,HapticFeedbackConstants.LONG_PRESS);}
 static void confirm(View view){
  perform(view,android.os.Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.VIRTUAL_KEY);
 }
 private static void perform(View view,int effect){
  if(view.isAttachedToWindow()&&enabled(view.getContext()))view.performHapticFeedback(effect);
 }
}
