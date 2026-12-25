package me.arc.sliver.nowbar;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverPress;

/** Compact idle card with inline, thumb-reachable actions, also when no note is pinned. */
public final class PocketListCard {
 private final LinearLayout parent,root,header,actions;
 private final View oldLabels,oldDone;
 private final TextView title,subtitle,quickDone,primary,library,expandedDone;
 private final SliverGlyph chevron;
 private boolean showing,expanded;
 private PocketListPresentation spec=PocketListPresentation.of(false,false,false);
 public PocketListCard(LinearLayout parent,TextView oldTitle,TextView oldSubtitle,TextView oldDone,
                       Runnable toggle,Runnable open,Runnable notes,Runnable complete){
  this.parent=parent;this.oldLabels=(View)oldTitle.getParent();this.oldDone=oldDone;
  Context c=parent.getContext();
  root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER_VERTICAL);
  root.setPadding(dp(2),0,dp(2),0);
  header=new LinearLayout(c);header.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout labels=new LinearLayout(c);labels.setOrientation(LinearLayout.VERTICAL);
  title=copy(oldTitle,12);SliverFonts.apply(title,650);title.setSingleLine(true);
  subtitle=copy(oldSubtitle,11);subtitle.setSingleLine(true);
  labels.addView(title);labels.addView(subtitle);
  header.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  chevron=new SliverGlyph(c,SliverGlyph.FORWARD,oldSubtitle.getCurrentTextColor());
  chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  header.addView(chevron,new LinearLayout.LayoutParams(dp(16),dp(16)));
  root.addView(header,new LinearLayout.LayoutParams(-1,dp(CoverNowBar.HEIGHT_DP)));
  SliverPress.control(header,true,v->toggle.run());
  quickDone=action(oldDone,"Done","Complete the next checklist item",complete);
  header.addView(quickDone,new LinearLayout.LayoutParams(dp(44),dp(40)));
  actions=new LinearLayout(c);actions.setOrientation(LinearLayout.VERTICAL);
  LinearLayout pair=new LinearLayout(c);
  primary=action(oldDone,"New note","Create a new note",open);
  library=action(oldDone,"Notes","Choose a saved note",notes);
  pair.addView(primary,new LinearLayout.LayoutParams(0,dp(48),1));
  LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(0,dp(48),1);second.setMarginStart(dp(4));
  pair.addView(library,second);
  actions.addView(pair,new LinearLayout.LayoutParams(-1,-2));
  expandedDone=action(oldDone,"Done next","Complete the next checklist item",complete);
  LinearLayout.LayoutParams next=new LinearLayout.LayoutParams(-1,dp(48));next.topMargin=dp(4);
  actions.addView(expandedDone,next);
  root.addView(actions,new LinearLayout.LayoutParams(-1,-2));
  parent.addView(root,new LinearLayout.LayoutParams(0,-1,1));root.setVisibility(View.GONE);
 }
 private int dp(int n){return Math.round(parent.getResources().getDisplayMetrics().density*n);}
 private TextView copy(TextView template,int sp){
  TextView t=new TextView(parent.getContext());t.setTextColor(template.getTextColors());t.setTextSize(sp);
  t.setIncludeFontPadding(false);t.setEllipsize(TextUtils.TruncateAt.END);return t;
 }
 private TextView action(TextView template,String label,String description,Runnable run){
  TextView t=copy(template,11);t.setGravity(Gravity.CENTER);t.setText(label);t.setContentDescription(description);
  if(template.getBackground()!=null&&template.getBackground().getConstantState()!=null)t.setBackground(template.getBackground().getConstantState().newDrawable().mutate());
  SliverPress.control(t,true,v->run.run());return t;
 }
 public void bind(CoverIdleChoice.Pocket note,boolean expanded){
  showing=true;this.expanded=expanded;spec=PocketListPresentation.of(note!=null,note!=null&&note.mark>=0,expanded);
  oldLabels.setVisibility(View.GONE);oldDone.setVisibility(View.GONE);root.setVisibility(View.VISIBLE);
  parent.setOnClickListener(null);parent.setClickable(false);
  String line=note==null?"Pocket list":note.line,status=note==null?"No pinned note":note.status;
  if(!TextUtils.equals(title.getText(),line))title.setText(line);
  if(!TextUtils.equals(subtitle.getText(),status))subtitle.setText(status);
  header.setContentDescription(line+", "+status+(expanded?". Collapse actions":". Expand actions"));
  chevron.setRotation(expanded?90:270);quickDone.setVisibility(spec.quickDone?View.VISIBLE:View.GONE);
  primary.setText(spec.primary);primary.setContentDescription(note==null?"Create a new note":"Open and edit the pinned note");
  actions.setVisibility(spec.showActions?View.VISIBLE:View.GONE);
  expandedDone.setVisibility(spec.expandedDone?View.VISIBLE:View.GONE);
 }
 public int expandedHeight(){
  if(!showing||!expanded||root.getVisibility()!=View.VISIBLE)return 0;
  return dp(spec.height);
 }
 public void hide(){
  if(!showing)return;showing=expanded=false;spec=PocketListPresentation.of(false,false,false);title.setText("");subtitle.setText("");
  root.setVisibility(View.GONE);actions.setVisibility(View.GONE);expandedDone.setVisibility(View.GONE);
  oldLabels.setVisibility(View.VISIBLE);
 }
}
