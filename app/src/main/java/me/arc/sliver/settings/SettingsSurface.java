package me.arc.sliver.settings;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.ui.SliverGlyph;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Consistent header, gutter and typography for settings activities outside the main shell. */
public final class SettingsSurface {
 public final LinearLayout root,content;
 public final ScrollView scroll;
 private final Activity host;
 private final PopupStyle ui;
 public SettingsSurface(Activity host,PopupStyle ui,String title,String detail){
  this(host,ui,title,detail,host::finish);
 }
 public SettingsSurface(Activity host,PopupStyle ui,String title,String detail,Runnable backAction){
  this.host=host;this.ui=ui;
  root=column(host);root.setBackgroundColor(ui.base);
  LinearLayout toolbar=new LinearLayout(host);toolbar.setGravity(Gravity.CENTER_VERTICAL);
  int edge=ui.dp(SettingsRhythm.shellInset(ui.compact)), target=ui.dp(SettingsRhythm.TARGET);
  toolbar.setPaddingRelative(edge,ui.dp(4),edge,ui.dp(3));
  SliverGlyph back=new SliverGlyph(host,SliverGlyph.BACK,ui.ink);
  back.action("Back",backAction);back.setDefaultFocusHighlightEnabled(true);
  toolbar.addView(back,new LinearLayout.LayoutParams(target,target));
  TextView context=ui.text("Sliver settings",14,ui.muted);
  context.setPaddingRelative(ui.dp(8),0,0,0);
  toolbar.addView(context,new LinearLayout.LayoutParams(0,-2,1));root.addView(toolbar);
  scroll=new ScrollView(host);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
  content=column(host);
  int pad=ui.dp(SettingsRhythm.pageInset(ui.compact));
  content.setPaddingRelative(pad,ui.dp(SettingsRhythm.PAGE_TOP),pad,ui.dp(SettingsRhythm.PAGE_BOTTOM));
  scroll.addView(content,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  TextView heading=ui.title(title,ui.compact?25:32);heading.setLetterSpacing(-.025f);
  content.addView(heading);
  TextView copy=ui.text(detail,14,ui.muted);
  copy.setLineSpacing(0,1.16f);copy.setPaddingRelative(0,ui.dp(5),0,ui.dp(14));if(detail!=null&&!detail.isEmpty())content.addView(copy);
  if(android.os.Build.VERSION.SDK_INT>=28)scroll.setAccessibilityPaneTitle(title);
  host.setContentView(root);
 }
 public static TextView footer(LinearLayout root,PopupStyle ui,int side,String cancelLabel,Runnable cancel,String actionLabel,Runnable save){
  View divider=new View(root.getContext());divider.setBackgroundColor(SliverTheme.mix(ui.base,ui.ink,12));
  root.addView(divider,new LinearLayout.LayoutParams(-1,ui.dp(1)));
  LinearLayout row=new LinearLayout(root.getContext());row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPaddingRelative(side,ui.dp(6),side,ui.dp(7));root.addView(row);
  if(cancel!=null){
   TextView dismiss=ui.button(cancelLabel,false,cancel);
   dismiss.setBackground(ui.ripple(ui.base,SettingsRhythm.CORNER));
   LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,2);
   size.setMarginEnd(ui.dp(8));row.addView(dismiss,size);
  }
  TextView action=ui.button(actionLabel,true,save);
  row.addView(action,new LinearLayout.LayoutParams(0,-2,3));return action;
 }
 public LinearLayout group(LinearLayout parent,String label){
  section(parent,label);
  LinearLayout group=column(host);group.setBackground(ui.fill(ui.raised,SettingsRhythm.CORNER));
  group.setPaddingRelative(ui.dp(12),ui.dp(5),ui.dp(12),ui.dp(7));parent.addView(group);
  return group;
 }
 public void section(LinearLayout parent,String label){
  TextView title=ui.eyebrow(label);title.setTextColor(ui.muted);title.setAccessibilityHeading(true);
  title.setPaddingRelative(0,ui.dp(SettingsRhythm.SECTION),0,ui.dp(5));parent.addView(title);
 }
 static LinearLayout column(Activity host){
  LinearLayout view=new LinearLayout(host);view.setOrientation(LinearLayout.VERTICAL);return view;
 }
 public android.widget.RadioButton choice(String label){
  android.widget.RadioButton row=new android.widget.RadioButton(host);
  row.setText(label);row.setTextColor(ui.ink);row.setTextSize(14);
  row.setButtonTintList(new android.content.res.ColorStateList(
   new int[][]{{android.R.attr.state_checked},{}},new int[]{ui.accent,ui.muted}));
  row.setPaddingRelative(ui.dp(6),ui.dp(6),ui.dp(8),ui.dp(6));row.setMinHeight(ui.dp(SettingsRhythm.TARGET));
  row.setBackground(ui.ripple(ui.base,12));row.setDefaultFocusHighlightEnabled(true);
  return row;
 }
}
