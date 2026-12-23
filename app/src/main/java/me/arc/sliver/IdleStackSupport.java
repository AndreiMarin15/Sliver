package me.arc.sliver;

import me.arc.sliver.nowbar.CoverIdleChoice;
import me.arc.sliver.nowbar.IdleStackPolicy;
import me.arc.sliver.ui.CoverHaptics;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.widget.RadioButton;
import android.widget.TextView;
import java.util.WeakHashMap;

/** Shared by the shipped cover and inner launcher; no new timer or second bottom slot. */
final class IdleStackSupport {
 static final String MASK="direct_cover_idle_stack",LAST="direct_cover_idle_stack_last";
 private static final WeakHashMap<DirectCoverOverlay,Integer> AVAILABLE=new WeakHashMap<>();
 static int mask(SharedPreferences p){
  return p.getInt(MASK,IdleStackPolicy.bit(CoverIdleChoice.current(p)))&IdleStackPolicy.MASK;
 }
 static boolean selected(SharedPreferences p,int c){int m=mask(p);return c==IdleStackPolicy.BLANK?m==0:(m&IdleStackPolicy.bit(c))!=0;}
 static int active(SharedPreferences p){
  int m=mask(p);return IdleStackPolicy.choose(m,m,p.getInt(LAST,CoverIdleChoice.current(p)));
 }
 static int queueChoice(SharedPreferences p){return selected(p,IdleStackPolicy.QUEUE)?IdleStackPolicy.QUEUE:IdleStackPolicy.BLANK;}
 static boolean watchesEvent(SharedPreferences p){return selected(p,IdleStackPolicy.EVENT);}
 static void toggle(SharedPreferences p,int choice){
  int current=active(p), next=IdleStackPolicy.toggle(mask(p),choice);
  int favored=current;
  p.edit().putInt(CoverIdleChoice.KEY,IdleStackPolicy.choose(next,next,-1))
    .putInt(LAST,IdleStackPolicy.choose(next,next,favored)).putInt(MASK,next).apply();
 }
 static int resolve(DirectCoverOverlay host,SharedPreferences p,boolean room,int live,boolean event){
  if(!room||live>0){AVAILABLE.remove(host);return IdleStackPolicy.BLANK;}
  int possible=IdleStackPolicy.eligible(mask(p),event);
  AVAILABLE.put(host,possible);
  int chosen=IdleStackPolicy.choose(possible,possible,active(p));
  return chosen;
 }
 static int visible(DirectCoverOverlay host,SharedPreferences p){return IdleStackPolicy.choose(mask(p),AVAILABLE.getOrDefault(host,0),active(p));}
 static int gestureCount(DirectCoverOverlay host,int live){
  if(live>0)return live;
  int n=Integer.bitCount(AVAILABLE.getOrDefault(host,0));
  return n>1?n:0;
 }
 static void step(DirectCoverOverlay host,SharedPreferences p,int direction){
  int m=AVAILABLE.getOrDefault(host,0)&mask(p);
  if(Integer.bitCount(m)<2)return;
  p.edit().putInt(LAST,IdleStackPolicy.step(m,active(p),direction)).apply();
  CoverHaptics.tick(host);host.refreshQueueCompanion();
 }
 static void detach(DirectCoverOverlay host){AVAILABLE.remove(host);}
 static String modeLabel(String title,int option,int current){return option==current?title+" · Selected":title;}
 static void styleMode(RadioButton b,boolean selected){
  b.setTypeface(b.getTypeface(),selected?Typeface.BOLD:Typeface.NORMAL);
  if(selected)b.setContentDescription(b.getText());
 }
 static String checkedLabel(String title,boolean checked){return checked?title+" · On":title;}
 static String paneLabel(DirectCoverOverlay host,String label,int choice){
  int m=AVAILABLE.getOrDefault(host,0),n=Integer.bitCount(m);
  return n>1?label+" · "+IdleStackPolicy.index(m,choice)+"/"+n:label;
 }
 // Position remains in the accessibility pane title, not in visible card copy.
 static void pillDetail(DirectCoverOverlay host,TextView view,int choice){}
 private IdleStackSupport(){}
}
