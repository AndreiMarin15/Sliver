package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPanel;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;

/** Private result panel for launcher relay failures; never steals focus on a successful launch. */
public final class SliverNotice extends Activity {
 static final String MESSAGE="message";
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  String message=getIntent().getStringExtra(MESSAGE);
  if(message==null){finish();return;}
  PopupStyle style=new PopupStyle(this);
  if(style.coverDisplay)getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
  int width=style.dp(style.width());
  FrameLayout frame=new FrameLayout(this);
  final android.view.View card=SliverPanel.card(this,"Can’t open app",message,false,new Runnable(){public void run(){finish();}},
    new SliverPanel.Action("Done",true,null));
  frame.addView(card,new FrameLayout.LayoutParams(width,-2,style.compact?Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL:Gravity.CENTER));
  if(style.compact)frame.setPadding(0,0,0,style.dp(14));
  setContentView(frame);SliverMotion.panel(card);
 }
}
