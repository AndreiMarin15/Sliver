package me.arc.sliver;

import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.nowbar.QueueExpansion;
import me.arc.sliver.ui.CoverHaptics;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverPress;

import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.KeyEvent;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Opt-in idle card. Only observes the companion's latest item while this slot can appear. */
public final class PickUpLaterBridge {
 static final int CHOICE=5;
 static final String PKG="me.arc.pickuplater";
 static final Uri URI=Uri.parse("content://me.arc.pickuplater.sliver/latest");
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{
  Thread t=new Thread(r,"Sliver-Queue");t.setDaemon(true);return t;
 });
 private static final WeakHashMap<DirectCoverOverlay,Watch> WATCH=new WeakHashMap<>();
 public static String[] idleLabels(){return new String[]{"Next event","Pocket list / note","Battery","Pocket Pixel","Blank","Pick Up Later"};}
 static String[] idleSummaries(){return new String[]{"Today or tomorrow","A pinned note or the next checklist item","Charge percentage and status","A tiny companion that reacts to taps","Nothing until an activity starts","Swipe to your queue, even when empty"};}
 static int[] idleIcons(){return new int[]{SliverGlyph.CALENDAR,SliverGlyph.NOTES,SliverGlyph.APPS,SliverGlyph.STAR,SliverGlyph.HIDE,SliverGlyph.NOTES};}
 static void watch(DirectCoverOverlay host,Context context,int choice,boolean canShow,int activities){
  if(choice!=CHOICE||!canShow||activities!=0){
   detach(host);
   return;
  }
  if(WATCH.containsKey(host))return;
  Watch w=new Watch(host,context.getApplicationContext());
  WATCH.put(host,w);
  w.attach();
 }
 static void detach(DirectCoverOverlay host){
  Watch old=WATCH.remove(host);
  if(old!=null)old.stop();
 }
 static void bind(DirectCoverOverlay host,View row,TextView title,TextView detail,View done){
  Watch w=WATCH.get(host);
  Entry e=w==null?null:w.entry;
  QueueView existing=view(row);
  if(existing==null){existing=new QueueView((LinearLayout)row,title,detail,done);row.setTag(existing);}
  final QueueView q=existing;
  q.show();q.model.bind(e==null?null:e.id);
  boolean expanded=q.model.isExpanded(),open=w!=null&&w.canOpen;
  String name=e==null?"Pick Up Later":e.title;
  String status=e!=null?"Pick Up Later":w==null||!w.loaded?"Loading saved items…":
      w.unavailable?(open?"Update or open the app":"Install Pick Up Later"):"No saved items";
  q.title.setText(name);q.title.setMaxLines(expanded?2:1);q.subtitle.setText(status);
  q.header.setMinimumHeight(dp(row,expanded?64:48));
  q.chevron.setVisibility(e==null?View.GONE:View.VISIBLE);q.chevron.setRotation(expanded?90:270);
  q.actions.setVisibility(expanded?View.VISIBLE:View.GONE);
  q.share.setVisibility(expanded&&e!=null&&e.options?View.VISIBLE:View.GONE);
  q.header.setContentDescription(name+", "+status+(e!=null?(expanded?". Collapse actions":". Expand actions"):open?". Open app":""));
  q.header.setAccessibilityHeading(false);
  q.header.setOnClickListener(e!=null||open?SliverPress.guarded(v->{
   if(!eligible(host,w,e,row))return;
   if(e==null){Intent i=w.context.getPackageManager().getLaunchIntentForPackage(PKG);
    if(i!=null)host.openQueueCompanion(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
   int height=((View)row.getParent()).getHeight();
   if(q.model.toggle(e.id)){host.refreshQueueCompanion();host.animateQueueCompanion(height);CoverHaptics.tick(row);}
  }):null);
  q.header.setClickable(e!=null||open);
  if(!expanded||e==null)return;
  q.open.setEnabled(!w.completing);q.share.setEnabled(!w.completing);q.done.setEnabled(!w.completing);
  SliverPress.control(q.open,true,v->use(host,w,e,row,q,false));
  SliverPress.control(q.share,true,v->use(host,w,e,row,q,true));
  SliverPress.control(q.done,true,v->{
   if(!eligible(host,w,e,row)||!q.model.isExpanded()||w.completing)return;
   w.completing=true;q.open.setEnabled(false);q.share.setEnabled(false);q.done.setEnabled(false);
   IO.execute(()->{Bundle result=invoke(w.context,"done",e.id);
    MAIN.post(()->{w.completing=false;if(w.stopped)return;
     if(result!=null&&result.getBoolean("saved")){
      if(w.entry!=null&&e.id.equals(w.entry.id)){w.entry=null;q.model.bind(null);host.refreshQueueCompanion();}
      CoverHaptics.confirm(q.done);
     }else if(eligible(host,w,e,row))row.announceForAccessibility("Couldn't mark this item done. Try again.");
     w.invalidateRead();
    });
   });
  });
 }
 private static void use(DirectCoverOverlay host,Watch w,Entry e,View row,QueueView q,boolean options){
  if(!eligible(host,w,e,row)||!q.model.isExpanded()||w.completing||(options&&!e.options))return;
  host.openQueueCompanion(new Intent(options?"me.arc.pickuplater.ITEM_OPTIONS":"me.arc.pickuplater.OPEN_ITEM")
   .setClassName(PKG,"me.arc.pocket.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("queue_item_id",e.id));
 }
 static void placement(View row,int choice){QueueView q=view(row);if(choice!=CHOICE&&q!=null)q.hide();}
 static int expandedHeight(View row){QueueView q=view(row);
  if(q==null||!row.isShown()||!q.root.isShown()||!q.model.isExpanded())return 0;
  return dp(row,(q.share.getVisibility()==View.VISIBLE?168:116)+Math.round(Math.min(2f,Math.max(1f,row.getResources().getConfiguration().fontScale))*12f));
 }
 static boolean back(DirectCoverOverlay host,View row,KeyEvent event){
  if(expandedHeight(row)==0)return false;
  Watch w=WATCH.get(host);QueueView q=view(row);
  if(q==null||w==null||!eligible(host,w,w.entry,row))return false;
  if(event.getAction()==KeyEvent.ACTION_UP){int height=((View)row.getParent()).getHeight();q.model.close();host.refreshQueueCompanion();host.animateQueueCompanion(height);}
  return true;
 }
 private static QueueView view(View row){return row!=null&&row.getTag() instanceof QueueView?(QueueView)row.getTag():null;}
 private static int dp(View row,int value){return Math.round(row.getResources().getDisplayMetrics().density*value);}
    static final class QueueView {
        final LinearLayout actions;
        final SliverGlyph chevron;
        final TextView done;
        final LinearLayout header;
        final QueueExpansion model = new QueueExpansion();
        final View oldDone;
        final View oldLabels;
        final TextView open;
        final LinearLayout root;
        final TextView share;
        final TextView subtitle;
        final TextView title;

        QueueView(LinearLayout linearLayout, TextView textView, TextView textView2, View view) {
            this.oldLabels = (View) textView.getParent();
            this.oldDone = view;
            Context context = linearLayout.getContext();
            LinearLayout linearLayout2 = new LinearLayout(context);
            this.root = linearLayout2;
            linearLayout2.setOrientation(1);
            linearLayout2.setGravity(16);
            linearLayout2.setPadding(dp(linearLayout, 2), 0, dp(linearLayout, 2), 0);
            LinearLayout linearLayout3 = new LinearLayout(context);
            this.header = linearLayout3;
            linearLayout3.setGravity(16);
            LinearLayout linearLayout4 = new LinearLayout(context);
            linearLayout4.setOrientation(1);
            linearLayout4.setImportantForAccessibility(4);
            TextView textView3 = new TextView(context);
            this.title = textView3;
            textView3.setTextColor(textView.getTextColors());
            textView3.setTextSize(12.0f);
            SliverFonts.apply(textView3, 650);
            textView3.setEllipsize(TextUtils.TruncateAt.END);
            textView3.setIncludeFontPadding(false);
            TextView textView4 = new TextView(context);
            this.subtitle = textView4;
            textView4.setTextColor(textView2.getTextColors());
            textView4.setTextSize(11.0f);
            textView4.setIncludeFontPadding(false);
            linearLayout4.addView(textView3);
            linearLayout4.addView(textView4);
            linearLayout3.addView(linearLayout4, new LinearLayout.LayoutParams(0, -2, 1.0f));
            SliverGlyph sliverGlyph = new SliverGlyph(context, 7, textView2.getCurrentTextColor());
            this.chevron = sliverGlyph;
            sliverGlyph.setImportantForAccessibility(2);
            linearLayout3.addView(sliverGlyph, new LinearLayout.LayoutParams(dp(linearLayout, 16), dp(linearLayout, 16)));
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout linearLayout5 = new LinearLayout(context);
            this.actions = linearLayout5;
            linearLayout5.setOrientation(1);
            LinearLayout linearLayout6 = new LinearLayout(context);
            TextView textViewAction = action(context, view, "Open", "Open saved item");
            this.open = textViewAction;
            this.share = action(context, view, "Share & copy", "Share or copy saved item");
            TextView textViewAction2 = action(context, view, "Done", "Mark saved item done");
            this.done = textViewAction2;
            TextView[] textViewArr = {textViewAction, textViewAction2};
            for (int i = 0; i < 2; i++) {
                TextView textView5 = textViewArr[i];
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(linearLayout, 48), 1.0f);
                if (textView5 != this.open) {
                    layoutParams.setMarginStart(dp(linearLayout, 4));
                }
                linearLayout6.addView(textView5, layoutParams);
            }
            this.actions.addView(linearLayout6, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(linearLayout, 48));
            layoutParams2.topMargin = dp(linearLayout, 4);
            this.actions.addView(this.share, layoutParams2);
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams3.topMargin = dp(linearLayout, 4);
            this.root.addView(this.actions, layoutParams3);
            linearLayout.addView(this.root, new LinearLayout.LayoutParams(0, -1, 1.0f));
        }

        private static TextView action(Context context, View view, String str, String str2) {
            TextView textView = new TextView(context);
            textView.setGravity(17);
            textView.setTextSize(11.0f);
            textView.setText(str);
            textView.setContentDescription(str2);
            if (view instanceof TextView) {
                textView.setTextColor(((TextView) view).getTextColors());
            }
            if (view.getBackground() != null && view.getBackground().getConstantState() != null) {
                textView.setBackground(view.getBackground().getConstantState().newDrawable().mutate());
            }
            return textView;
        }

        void show() {
            this.oldLabels.setVisibility(8);
            this.oldDone.setVisibility(8);
            this.root.setVisibility(0);
            View view = (View) this.root.getParent();
            view.setOnClickListener(null);
            view.setClickable(false);
        }

        void hide() {
            if (this.root.getVisibility() == 8) {
                return;
            }
            this.model.bind(null);
            this.title.setText("");
            this.subtitle.setText("");
            this.header.setOnClickListener(null);
            this.header.setContentDescription(null);
            TextView[] textViewArr = {this.open, this.share, this.done};
            for (int i = 0; i < 3; i++) {
                textViewArr[i].setOnClickListener(null);
            }
            this.root.setVisibility(8);
            this.oldLabels.setVisibility(0);
        }
    }

 private static boolean eligible(DirectCoverOverlay host,Watch w,Entry e,View row){
  return w!=null&&!w.stopped&&WATCH.get(host)==w&&w.entry==e&&row.isShown()&&LabNotifications.unlocked(w.context);
 }
 private static Bundle invoke(Context c,String method,String id){
  try{return c.getContentResolver().call(URI,method,id,null);}catch(RuntimeException closed){return null;}
 }
 private static final class Entry {
  final String id,title;
  final boolean options;
  Entry(String id,String title,boolean options){this.id=id;this.title=title;this.options=options;}
  static Entry from(Bundle b){
   if(b==null)return null;
   String id=b.getString("id"),title=b.getString("title");
   if(id==null||id.length()>80||id.isEmpty()||title==null||title.isEmpty())return null;
   return new Entry(id,title.substring(0,Math.min(140,title.length())),b.getBoolean("options"));
  }
 }
 private static final class Watch extends ContentObserver {
  final WeakReference<DirectCoverOverlay> host;
  final Context context;
  Entry entry;
  boolean stopped,registered,completing,loaded,unavailable,canOpen;
  int generation;
  Watch(DirectCoverOverlay host,Context context){super(MAIN);this.host=new WeakReference<>(host);this.context=context;}
  void attach(){
   // Probe off the main thread and don't use package visibility as a gate to the swipe stack.
   try{context.getContentResolver().registerContentObserver(URI,false,this);registered=true;}catch(RuntimeException unsupported){}
   invalidateRead();
  }
  void stop(){
   stopped=true;entry=null;generation++;
   if(registered)try{context.getContentResolver().unregisterContentObserver(this);}catch(RuntimeException ignored){}
  }
  @Override public void onChange(boolean selfChange){invalidateRead();}
  void invalidateRead(){
   DirectCoverOverlay overlay=host.get();
   if(stopped||overlay==null||WATCH.get(overlay)!=this)return;
   int ticket=++generation;
   IO.execute(()->{
    Bundle result=invoke(context,"peek",null);
    Entry latest=Entry.from(result);
    boolean launchable=context.getPackageManager().getLaunchIntentForPackage(PKG)!=null;
    MAIN.post(()->{
     DirectCoverOverlay o=host.get();
     if(stopped||ticket!=generation||o==null||WATCH.get(o)!=this)return;
     entry=latest;loaded=true;unavailable=result==null;canOpen=launchable;o.refreshQueueCompanion();
    });
   });
  }
 }
 private PickUpLaterBridge(){}
}
