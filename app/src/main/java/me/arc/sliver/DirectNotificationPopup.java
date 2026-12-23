package me.arc.sliver;

import me.arc.sliver.appearance.CoverFrost;
import me.arc.sliver.appearance.CoverGlassBlend;
import me.arc.sliver.appearance.CoverGlassContent;
import me.arc.sliver.appearance.CoverPopupEdge;
import me.arc.sliver.appearance.PhoneEditions;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.cover.DirectOverlayPolicy;
import me.arc.sliver.notifications.DirectNoticePolicy;
import me.arc.sliver.notifications.HandledNotices;
import me.arc.sliver.notifications.NoticeAnchor;
import me.arc.sliver.notifications.NoticeExpansion;
import me.arc.sliver.notifications.NoticeMessageState;
import me.arc.sliver.notifications.NoticePicture;
import me.arc.sliver.notifications.NoticeRecency;
import me.arc.sliver.nowbar.WidgetMediaNotice;
import me.arc.sliver.ui.CoverHaptics;
import me.arc.sliver.ui.SheetExitMotion;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;

import android.app.Notification;
import android.app.RemoteInput;
import android.graphics.Rect;
import android.graphics.Bitmap;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.function.Consumer;

/** A grouped notification sheet contained in the existing secure Direct Cover window. */
final class DirectNotificationPopup extends FrameLayout {
 private final ScrubPalette palette;
 private final java.util.function.BooleanSupplier surfaceAllowed;
 private final int transparency,sheetCorner;
 private final String pkg;
 private final Runnable close,backHome,openSettings;
 private int showLimit=24;
 private final Consumer<StatusBarNotification> open;
 private final LinearLayout rows;
 private final ScrollView scroll;
 private final LinearLayout surface;
 private final LinearLayout header;
 private final TextView sheetTitle;
 private TextView appShortcut;
 private boolean appPress;
 private final TextView clearAll;
 private final java.util.ArrayList<StatusBarNotification> clearCandidates=new java.util.ArrayList<>();
 private boolean previouslyHadAlerts;
 private final AppNoticeSheet appSheet;
 private int sheetTop;
 private int anchoredRow=-1;
 private float startX,startY,endX,endY,closeX,closeY;
 private long downAt;
 private int pullDirection,exitMotion;
 private boolean leaving,closeReady,closingPull,dismissingCard,blankTap,endReady,hasContent,emptyPending;
 private final Runnable emptyExit=this::exitIfStillEmpty;
 private NoticeCard touchCard;
 private boolean movingCard,refreshPending,composerTouch;
 private final Rect bounds=new Rect();
 private EditText editor;
 private LinearLayout composer;
 private final Runnable observer=this::refresh;
 private StatusBarNotification editing;
 private String expandedNoticeKey;
 private HandledNotices.Revision expandedNoticeRevision;
 private int thumbnailsLeft;

 DirectNotificationPopup(Context context,ScrubPalette palette,String packageName,Runnable close,Runnable backHome,
                         Consumer<StatusBarNotification> open,Runnable openSettings){
  this(context,palette,packageName,close,backHome,open,openSettings,()->DirectCoverDisplay.current(context)!=null);
 }
 DirectNotificationPopup(Context context,ScrubPalette palette,String packageName,Runnable close,Runnable backHome,
                         Consumer<StatusBarNotification> open,Runnable openSettings,java.util.function.BooleanSupplier surfaceAllowed){
  super(context);
  this.surfaceAllowed=surfaceAllowed;
  this.palette=palette;transparency=CoverPopupEdge.transparency(context);sheetCorner=dp(PhoneEditions.sheetRadius(context,22));pkg=packageName;this.close=close;this.backHome=backHome;this.open=open;this.openSettings=openSettings;
  setClickable(true);
  if(android.os.Build.VERSION.SDK_INT>=28)setAccessibilityPaneTitle("Notifications");
  appSheet=pkg==null?null:new AppNoticeSheet(context);
  LinearLayout card=appSheet==null?new LinearLayout(context):appSheet;surface=card;card.setOrientation(LinearLayout.VERTICAL);
  card.setPadding(dp(16),dp(9),dp(16),dp(14));
  if(appSheet==null)card.setBackground(CoverPopupEdge.panel(palette.base,palette.ink,0,0,transparency));
  else{
   GradientDrawable shell=CoverPopupEdge.panel(palette.base,palette.ink,sheetCorner,dp(1),transparency);
   card.setBackground(shell);card.setClipToOutline(true);card.setElevation(dp(9));
  }
  card.setClickable(true);
  LayoutParams cardParams=appSheet==null?new LayoutParams(-1,-1):new LayoutParams(-1,-2,Gravity.BOTTOM);
  if(appSheet!=null)cardParams.setMargins(dp(12),0,dp(12),dp(12));
  addView(card,cardParams);

  header=new LinearLayout(context);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=text(appTitle(pkg),appSheet==null?22:18,palette.ink,650);sheetTitle=title;if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
  title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);
  header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  clearAll=appSheet==null?chip("Clear all",false,this::clearShade):null;
  if(clearAll!=null){
   clearAll.setContentDescription("Clear all dismissible notifications");
   clearAll.setVisibility(GONE);
   header.addView(clearAll,new LinearLayout.LayoutParams(-2,dp(48)));
  }
  SliverGlyph closeButton=new SliverGlyph(context,SliverGlyph.CLOSE,palette.ink);
  closeButton.circle(android.graphics.Color.TRANSPARENT,CoverGlassBlend.argb(palette.ink,28));
  closeButton.action("Close notifications",()->{if(!cancelReply())close.run();});
  header.addView(closeButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
  LinearLayout.LayoutParams headerSpace=new LinearLayout.LayoutParams(-1,-2);
  headerSpace.bottomMargin=dp(6); card.addView(header,headerSpace);
  if(appSheet!=null){
   View divider=new View(context);divider.setBackgroundColor(CoverGlassBlend.argb(palette.ink,30));
   LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(-1,dp(1));line.bottomMargin=dp(8);card.addView(divider,line);
  }
  scroll=new ScrollView(context);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);
  rows=new LinearLayout(context);rows.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(rows,new ScrollView.LayoutParams(-1,-2));
  card.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 }

 /** Adds launcher controls to the app's existing secure notification sheet. */
 void fromAppPress(String appLabel,String shortcutLabel,Runnable shortcut,Runnable appOptions){
  if(appSheet==null||isAttachedToWindow())return;
  appPress=true;showLimit=2;
  sheetTitle.setText(appLabel);
  if(android.os.Build.VERSION.SDK_INT>=28)setAccessibilityPaneTitle(appLabel+" notifications and app actions");
  SliverGlyph options=new SliverGlyph(getContext(),SliverGlyph.MORE,palette.ink);
  options.action("App options",appOptions);
  header.addView(options,header.getChildCount()-1,new LinearLayout.LayoutParams(dp(48),dp(48)));
  appShortcut=chip(shortcutLabel,false,shortcut);
  LinearLayout.LayoutParams footer=new LinearLayout.LayoutParams(-1,dp(48));
  footer.topMargin=dp(6);
  surface.addView(appShortcut,footer);
 }
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  LabNotifications.observe(observer);
  refresh();
  if(!emptyPending&&android.animation.ValueAnimator.areAnimatorsEnabled()){
   surface.setAlpha(.82f);surface.setTranslationY(dp(pkg==null?-32:anchoredRow>=0?9:43));
   if(anchoredRow>=0){surface.setScaleX(.98f);surface.setScaleY(.98f);}
   surface.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
    .setDuration(anchoredRow>=0?175:220).setInterpolator(new android.view.animation.PathInterpolator(.18f,.8f,.22f,1f)).start();
  }
 }
 @Override protected void onDetachedFromWindow(){
  surface.animate().cancel();
  removeCallbacks(emptyExit);touchCard=null;movingCard=false;dismissingCard=false;
  emptyPending=false;hasContent=false;previouslyHadAlerts=false;clearCandidates.clear();resetComposer(false);
  LabNotifications.forget(observer);
  clearExpansion();rows.removeAllViews();
  super.onDetachedFromWindow();
 }
 void useFrost(CoverFrost source){
  int edge=appSheet==null?0:dp(1),radius=appSheet==null?0:sheetCorner;
  CoverFrost.bind(surface,source,palette.base,palette.ink,radius,edge);
 }
 void anchorToRow(int top){if(appSheet!=null)anchoredRow=top;}
 @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
  super.onLayout(changed,left,top,right,bottom);
  if(appSheet==null||anchoredRow<0||editing!=null)return;
  LayoutParams p=(LayoutParams)surface.getLayoutParams();
  int destination=NoticeAnchor.top(anchoredRow,surface.getMeasuredHeight(),bottom-top,sheetTop,p.bottomMargin,dp(7));
  surface.offsetTopAndBottom(destination-surface.getTop());
 }
 void safePadding(int left,int top,int right,int bottom){
  if(appSheet==null){
   surface.setPadding(Math.max(dp(13),left),Math.max(dp(4),top),
    Math.max(dp(13),right),Math.max(dp(6),bottom));return;
  }
  LayoutParams lp=(LayoutParams)surface.getLayoutParams();
  int l=Math.max(dp(12),left),r=Math.max(dp(12),right),b=Math.max(dp(10),bottom);
  int t=Math.max(dp(10),top);
  if(sheetTop!=t||lp.leftMargin!=l||lp.rightMargin!=r||lp.bottomMargin!=b){
   sheetTop=t;lp.setMargins(l,0,r,b);surface.setLayoutParams(lp);
  }
 }
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  if(appSheet!=null){
   LayoutParams lp=(LayoutParams)surface.getLayoutParams();
   int available=Math.max(0,MeasureSpec.getSize(heightSpec)-sheetTop-lp.bottomMargin);
   // ADJUST_RESIZE remeasures the parent for the reply keyboard. On an already
   // short viewport, favor a usable header/composer over the proportion cap.
   int minimum=dp(appPress?210:136);
   float fraction=appPress?.94f:.72f;
   appSheet.maximum=editing!=null?available:Math.min(available,Math.max(minimum,Math.round(available*fraction)));
  }
  super.onMeasure(widthSpec,heightSpec);
 }
 private static final class AppNoticeSheet extends LinearLayout {
  int maximum=Integer.MAX_VALUE;
  AppNoticeSheet(Context c){super(c);}
  @Override protected void onMeasure(int widthSpec,int heightSpec){
   int limit=MeasureSpec.getMode(heightSpec)==MeasureSpec.UNSPECIFIED?maximum:
    Math.min(maximum,MeasureSpec.getSize(heightSpec));
   super.onMeasure(widthSpec,MeasureSpec.makeMeasureSpec(limit,MeasureSpec.AT_MOST));
  }
 }
 private int headerDirection(){return pkg==null?-1:1;}
 private void cancelChildren(MotionEvent e){
  MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
  super.dispatchTouchEvent(cancel);cancel.recycle();
 }
 private boolean hit(View view,float x,float y){
  view.getDrawingRect(bounds);offsetDescendantRectToMyCoords(view,bounds);
  return bounds.contains((int)x,(int)y);
 }
 private NoticeCard cardAt(float x,float y){
  if(!hit(scroll,x,y))return null;
  for(int i=0;i<rows.getChildCount();i++){
   View child=rows.getChildAt(i);
   if(child instanceof NoticeCard&&hit(child,x,y))return (NoticeCard)child;
  }
  return null;
 }
 private boolean blankAt(float x,float y){
  if(hit(header,x,y)||appShortcut!=null&&hit(appShortcut,x,y))return false;
  if(!hit(scroll,x,y))return true;
  for(int i=0;i<rows.getChildCount();i++)if(hit(rows.getChildAt(i),x,y))return false;
  return true;
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  if(leaving||dismissingCard)return true;
  int action=e.getActionMasked();
  float x=e.getX(),y=e.getY();
  if(editing!=null&&composer!=null){
   if(action==MotionEvent.ACTION_DOWN)composerTouch=hit(composer,x,y);
   return !composerTouch||super.dispatchTouchEvent(e);
  }
  if(action==MotionEvent.ACTION_DOWN){
   startX=endX=x;startY=endY=y;downAt=e.getEventTime();movingCard=false;closingPull=false;exitMotion=0;
   closeReady=editing==null&&hit(header,x,y);
   endReady=DirectNoticePolicy.returnsHomeOnDown(pkg==null,editing!=null,scroll.canScrollVertically(1));
   blankTap=editing==null&&blankAt(x,y);
   touchCard=editing==null?cardAt(x,y):null;
   if(touchCard!=null){
    touchCard.animate().cancel();touchCard.setTranslationX(0);touchCard.setAlpha(1);
   }
   return super.dispatchTouchEvent(e)||blankTap||closeReady||endReady||touchCard!=null;
  }
  float dx=x-startX,dy=y-startY;
  if(blankTap&&!DirectOverlayPolicy.stillTap(dx,dy,dp(8),e.getPointerCount()))blankTap=false;
  if(blankTap&&action==MotionEvent.ACTION_UP&&blankAt(x,y)){
   blankTap=false;cancelChildren(e);
   if(pkg==null)backHome.run();
   else if(!cancelReply())close.run();
   return true;
  }
  boolean decision=e.getPointerCount()==1&&(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP);
  if(decision&&!movingCard&&!closingPull){
   // A long list can reach its end during this drag. Count only the pull after that point.
   if(pkg==null&&!endReady&&action==MotionEvent.ACTION_MOVE&&dy<0&&!scroll.canScrollVertically(1)){
    endReady=true;endX=x;endY=y;
   }
   float endDx=x-endX,endDy=y-endY;
   int edgeDirection=DirectNoticePolicy.exitDirection(pkg==null,false,endReady,endDy);
   int headerDirection=DirectNoticePolicy.exitDirection(pkg==null,closeReady,false,dy);
   if(edgeDirection!=0&&DirectOverlayPolicy.closePull(endDx,endDy,dp(14),edgeDirection)){
    cancelChildren(e);closingPull=true;pullDirection=edgeDirection;closeX=endX;closeY=endY;surface.animate().cancel();
   }else if(headerDirection!=0&&DirectOverlayPolicy.closePull(dx,dy,dp(11),headerDirection)){
    cancelChildren(e);closingPull=true;pullDirection=headerDirection;closeX=startX;closeY=startY;surface.animate().cancel();
   }else if(touchCard!=null&&touchCard.entry.isClearable()&&DirectOverlayPolicy.sideSwipe(dx,dy,dp(11))){
    cancelChildren(e);movingCard=true;
   }else if(Math.abs(dy)>dp(12)&&Math.abs(dy)>Math.abs(dx)*1.2f){
    touchCard=null;
   }
  }
  if(closingPull){
   float localX=x-closeX,localY=y-closeY;
   if(action==MotionEvent.ACTION_MOVE&&android.animation.ValueAnimator.areAnimatorsEnabled()){
    float scale=getResources().getDisplayMetrics().density;
    float signed=pullDirection*DirectOverlayPolicy.resistedPull(Math.max(0,pullDirection*localY)/scale)*scale;
    surface.setTranslationY(signed);
   }
   if(end(action)){
    closeReady=false;endReady=false;closingPull=false;touchCard=null;
    if(action==MotionEvent.ACTION_UP&&DirectOverlayPolicy.closePull(localX,localY,dp(34),pullDirection)){
     exitMotion=pullDirection;
     CoverHaptics.tick(this);
     if(pkg==null)backHome.run();else close.run();
    }else{
     SheetExitMotion.settle(surface);
     if(refreshPending)post(this::refresh);
    }
   }
   return true;
  }
  if(movingCard){
   NoticeCard card=touchCard;
   if(action==MotionEvent.ACTION_MOVE&&android.animation.ValueAnimator.areAnimatorsEnabled()){
    card.setTranslationX(dx);card.setAlpha(1-.48f*Math.min(1f,Math.abs(dx)/Math.max(1,card.getWidth())));
   }
   if(end(action)){
    touchCard=null;movingCard=false;
    float d=getResources().getDisplayMetrics().density;
    if(action==MotionEvent.ACTION_UP&&DirectOverlayPolicy.commitNoticeSwipe(dx/d,dy/d,card.getWidth()/d,e.getEventTime()-downAt))
     finishCardSwipe(card,dx);
    else if(android.animation.ValueAnimator.areAnimatorsEnabled())card.animate().translationX(0).alpha(1).setDuration(170).start();
    else{card.setTranslationX(0);card.setAlpha(1);}
    if(refreshPending&&!dismissingCard)post(this::refresh);
   }
   return true;
  }
  boolean reserved=closeReady||endReady||touchCard!=null;
  if(end(action)){
   touchCard=null;closeReady=false;endReady=false;blankTap=false;
   if(refreshPending)post(this::refresh);
  }
  return super.dispatchTouchEvent(e)||reserved;
 }
 private static boolean end(int action){
  return action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN;
 }
 private void finishCardSwipe(NoticeCard card,float dx){
  // Commit on release. An incoming notification can redraw the list before an animation completes.
  if(!allowed()||!LabNotifications.dismiss(getContext(),card.entry)){refresh();return;}
  CoverHaptics.tick(this);
  if(!android.animation.ValueAnimator.areAnimatorsEnabled()||!card.isAttachedToWindow()){refresh();return;}
  dismissingCard=true;
  card.animate().translationX(Math.copySign(card.getWidth(),dx)).alpha(0f).setDuration(112)
   .withEndAction(()->{dismissingCard=false;if(isAttachedToWindow()&&!leaving)refresh();}).start();
 }
 void animateClosed(Runnable finished){
  if(leaving)return;
  if(!isAttachedToWindow()||(!hasContent&&emptyPending)||!android.animation.ValueAnimator.areAnimatorsEnabled()){
   leaving=true;removeCallbacks(emptyExit);finished.run();return;
  }
  leaving=true;removeCallbacks(emptyExit);
  if(editor!=null)hideIme(editor);
  int direction=exitMotion!=0?exitMotion:headerDirection();
  SheetExitMotion.finish(surface,direction,pkg==null?54:anchoredRow>=0?28:68,exitMotion!=0,finished);
 }
 private boolean matchesPackage(StatusBarNotification notice){
  if(pkg==null)return true;
  if(!pkg.equals(notice.getPackageName()))return false;
  if(!appPress)return true;
  return appPressVisible(notice,pkg);
 }
 private static boolean appPressVisible(StatusBarNotification notice,String packageName){
  if(notice==null||!packageName.equals(notice.getPackageName()))return false;
  Notification n=notice.getNotification();
  return android.os.Process.myUserHandle().equals(notice.getUser())&&n!=null
   &&n.visibility!=Notification.VISIBILITY_SECRET&&!WidgetMediaNotice.isMedia(n);
 }
 static boolean hasAppPressAlerts(Context c,String packageName){
  if(packageName==null||packageName.isEmpty()||!c.getSharedPreferences("sliver",Context.MODE_PRIVATE)
   .getBoolean(SliverLab.WIDGET_NOTICES,false))return false;
  StatusBarNotification[] active=LabNotifications.readVisible(c);
  if(active==null)return false;
  for(StatusBarNotification n:active)if(appPressVisible(n,packageName)&&!summary(n))return true;
  return false;
 }
 private void exitIfStillEmpty(){
  if(!emptyPending||leaving||!isAttachedToWindow())return;
  if(touchCard!=null||closingPull||movingCard||dismissingCard){refreshPending=true;return;}
  StatusBarNotification[] live=allowed()?LabNotifications.readVisible(getContext()):null;
  if(live==null){emptyPending=false;refresh();return;}
  for(StatusBarNotification n:live)if(matchesPackage(n)){emptyPending=false;refresh();return;}
  if(pkg==null)backHome.run();else close.run();
 }
 private void clearShade(){
  if(pkg!=null||editing!=null||leaving||clearCandidates.isEmpty()||!allowed()||
    DirectCoverDisplay.current(getContext())==null)return;
  if(LabNotifications.dismissBatch(getContext(),new ArrayList<>(clearCandidates))>0)CoverHaptics.confirm(this);
  refresh();
 }
 private void refresh(){
  if(leaving||!isAttachedToWindow())return;
  if(touchCard!=null||closingPull||movingCard||dismissingCard){refreshPending=true;return;}
  removeCallbacks(emptyExit);emptyPending=false;refreshPending=false;
  int position=scroll.getScrollY();
  if(editing!=null){
   if(allowed()&&LabNotifications.fresh(getContext(),editing)!=null)return;
   resetComposer(true);
  }
  if(clearAll!=null)clearAll.setVisibility(GONE);clearCandidates.clear();
  rows.removeAllViews();
  if(!allowed()){
   clearExpansion();
   Context c=getContext();if(!LabNotifications.unlocked(c))return;
   boolean access=LabNotifications.granted(c);
   rows.addView(text(access?"Cover notifications are turned off.":"Notification Access isn’t allowed yet.",15,palette.dim,400));
   TextView setup=action("Notification settings",openSettings);
   rows.addView(setup,new LinearLayout.LayoutParams(-2,dp(48)));return;
  }
  StatusBarNotification[] live=LabNotifications.readVisible(getContext());
  if(live==null){
   clearExpansion();
   hasContent=true;
   rows.addView(text("Waiting for Android to reconnect notifications.",15,palette.dim,400));return;
  }
  ArrayList<StatusBarNotification> all=new ArrayList<>();
  HashSet<String> childGroups=new HashSet<>();
  for(StatusBarNotification notice:live){
   if(!matchesPackage(notice))continue;
   all.add(notice);
   if(!summary(notice)&&notice.getGroupKey()!=null)childGroups.add(notice.getGroupKey());
  }
  boolean privateSurface=surfaceAllowed.getAsBoolean();
  thumbnailsLeft=privateSurface?NoticePicture.THUMB_LIMIT:0;
  if(expandedNoticeKey!=null){
   boolean keep=false;
   if(privateSurface)for(StatusBarNotification item:all){
    if(isExpanded(item)){keep=true;break;}
   }
   if(!keep)clearExpansion();
  }
  if(!appPress&&DirectNoticePolicy.shouldCloseEmpty(true,all.size(),pkg==null,previouslyHadAlerts)){
   emptyPending=true;postDelayed(emptyExit,hasContent?65:0);return;
  }
  hasContent=true;
  if(all.isEmpty()){
   if(appPress){
    TextView caughtUp=text("No active notifications",14,palette.dim,500);
    caughtUp.setPaddingRelative(dp(4),dp(12),dp(4),dp(12));
    rows.addView(caughtUp,new LinearLayout.LayoutParams(-1,-2));return;
   }
   LinearLayout empty=new LinearLayout(getContext());empty.setOrientation(LinearLayout.VERTICAL);
   empty.setGravity(Gravity.CENTER_HORIZONTAL);empty.setPaddingRelative(dp(12),dp(28),dp(12),dp(16));
   SliverGlyph bell=new SliverGlyph(getContext(),SliverGlyph.BELL,palette.dim);
   bell.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
   empty.addView(bell,new LinearLayout.LayoutParams(dp(36),dp(36)));
   TextView headline=text("You’re caught up",18,palette.ink,600);headline.setGravity(Gravity.CENTER);
   empty.addView(headline,new LinearLayout.LayoutParams(-1,-2));
   TextView hint=text("New notifications will appear here.",13,palette.dim,400);
   hint.setGravity(Gravity.CENTER);hint.setPadding(0,dp(5),0,0);
   empty.addView(hint,new LinearLayout.LayoutParams(-1,-2));
   rows.addView(empty,new LinearLayout.LayoutParams(-1,-2));return;
  }
  previouslyHadAlerts=true;
  if(clearAll!=null){
   java.util.HashSet<String> protectedGroups=new java.util.HashSet<>();
   for(StatusBarNotification n:all)if(!summary(n)&&!n.isClearable()&&n.getGroupKey()!=null)protectedGroups.add(n.getGroupKey());
   for(StatusBarNotification n:all)
    if(DirectNoticePolicy.bulkEligible(n.isClearable(),summary(n),protectedGroups.contains(n.getGroupKey())))clearCandidates.add(n);
   clearAll.setVisibility(clearCandidates.isEmpty()?GONE:VISIBLE);
  }
  // Per-app sheets rank by content time, not by an older alert's repost.
  java.util.Map<String,Long> eventTimes=new java.util.HashMap<>();
  if(pkg!=null)for(StatusBarNotification n:all)eventTimes.put(n.getKey(),NoticeMessageState.eventTime(n));
  all.sort((a,b)->NoticeRecency.newestFirst(eventTimes.getOrDefault(a.getKey(),a.getPostTime()),a.getPostTime(),
   eventTimes.getOrDefault(b.getKey(),b.getPostTime()),b.getPostTime()));
  LinkedHashMap<String,ArrayList<StatusBarNotification>> groups=new LinkedHashMap<>();
  for(StatusBarNotification notice:all){
   if(summary(notice)&&childGroups.contains(notice.getGroupKey()))continue;
   groups.computeIfAbsent(notice.getPackageName(),key->new ArrayList<>()).add(notice);
  }
  int count=0,total=0;
  for(java.util.List<StatusBarNotification> group:groups.values())total+=group.size();
  for(java.util.Map.Entry<String,ArrayList<StatusBarNotification>> group:groups.entrySet()){
   if(count>=showLimit)break;
   if(pkg==null){
    TextView label=text(appTitle(group.getKey()),14,palette.dim,650);
    if(android.os.Build.VERSION.SDK_INT>=28)label.setAccessibilityHeading(true);
    label.setPaddingRelative(dp(6),dp(14),dp(6),dp(6));rows.addView(label);
   }
   for(StatusBarNotification notice:group.getValue()){
    if(count>=showLimit)break;
    try{addNotice(notice,privateSurface,eventTimes.getOrDefault(notice.getKey(),notice.getPostTime()));count++;}catch(RuntimeException malformed){/* Ignore invalid OEM/app payloads. */}
   }
  }
  if(count>=showLimit&&total>showLimit){
   TextView more=action("Show more notifications",()->{showLimit+=24;refresh();});
   rows.addView(more,new LinearLayout.LayoutParams(-2,dp(48)));
  }
  if(count==0){
   TextView empty=text("These alerts can’t be shown here.",15,palette.dim,500);
   empty.setPadding(dp(5),dp(10),dp(5),dp(10));rows.addView(empty);
  } else if(position>0) {
   scroll.post(()->scroll.scrollTo(0,position));
  }
 }
 private boolean allowed(){
  Context c=getContext();
  return (pkg==null||!pkg.isEmpty())&&LabNotifications.unlocked(c)&&LabNotifications.granted(c)
    &&c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(SliverLab.WIDGET_NOTICES,false);
 }
 private static boolean summary(StatusBarNotification n){
  return (n.getNotification().flags&Notification.FLAG_GROUP_SUMMARY)!=0;
 }
 private void addNotice(StatusBarNotification notice,boolean privateSurface,long posted){
  Bundle extras=notice.getNotification().extras;
  CharSequence title=read(extras,Notification.EXTRA_TITLE);
  String big=NoticeExpansion.plain(extras==null?null:extras.getCharSequence(Notification.EXTRA_BIG_TEXT),NoticeExpansion.MAX);
  String preview=NoticeExpansion.plain(extras==null?null:extras.getCharSequence(Notification.EXTRA_TEXT),NoticeExpansion.MAX);
  if(preview.isEmpty())preview=big;
  boolean expanded=isExpanded(notice);
  boolean sameProfile=android.os.Process.myUserHandle().equals(notice.getUser());
  ExpandedText detailText=privateSurface?expandedText(extras,preview,big,sameProfile):new ExpandedText(preview,preview);
  boolean moreText=NoticeExpansion.exposesAdditionalText(preview,detailText.plain);
  String body=expanded&&moreText?detailText.formatted:preview;
  Bitmap picture=null;
  if(sameProfile&&(expanded||thumbnailsLeft>0)){
   picture=NoticePicture.bitmap(getContext(),notice.getNotification(),expanded?NoticePicture.FULL_EDGE:NoticePicture.THUMB_EDGE);
   if(picture!=null&&!expanded)thumbnailsLeft--;
  }
  LinearLayout card=new NoticeCard(notice);card.setOrientation(LinearLayout.VERTICAL);
  card.setPaddingRelative(dp(13),dp(11),dp(13),dp(6));
  card.setBackground(shape(glass(CoverGlassContent.Role.CARD),15));

  NoticeLine line=new NoticeLine(getContext());line.setGravity(Gravity.TOP);
  LinearLayout content=new LinearLayout(getContext());content.setOrientation(LinearLayout.VERTICAL);
  content.setMinimumHeight(dp(48));
  TextView heading=text(TextUtils.isEmpty(title)?appTitle(notice.getPackageName()):title,15,palette.ink,600);
  if(!expanded){heading.setMaxLines(2);heading.setEllipsize(TextUtils.TruncateAt.END);}
  LinearLayout labelLine=new LinearLayout(getContext());labelLine.setGravity(Gravity.CENTER_VERTICAL);
  labelLine.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  if(posted>0){
   long mins=Math.max(0,(System.currentTimeMillis()-posted)/60000);
   String brief=mins==0?"Now":mins<60?mins+"m":mins<1440?mins/60+"h":mins/1440+"d";
   TextView age=text(brief,11,palette.dim,500);age.setSingleLine(true);age.setFontFeatureSettings("tnum");age.setPadding(dp(8),0,0,0);
   labelLine.addView(age,new LinearLayout.LayoutParams(-2,-2));
  }
  content.addView(labelLine,new LinearLayout.LayoutParams(-1,-2));
  TextView bodyView=null;
  if(!TextUtils.isEmpty(body)){
   TextView detail=text(body,14,palette.dim,400);bodyView=detail;
   if(!expanded){detail.setMaxLines(2);detail.setEllipsize(TextUtils.TruncateAt.END);}
   detail.setPadding(0,dp(3),0,dp(4));content.addView(detail);
  }
  content.setOnClickListener(v->{
   StatusBarNotification fresh=allowed()?LabNotifications.fresh(getContext(),notice):null;
   if(fresh!=null)open.accept(fresh);else refresh();
  });
  content.setFocusable(true);
  line.addView(content,new LinearLayout.LayoutParams(0,-2,1));
  if(notice.isClearable())content.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
    super.onInitializeAccessibilityNodeInfo(host,info);
    info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS);
   }
   @Override public boolean performAccessibilityAction(View host,int action,Bundle args){
    if(action==AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS.getId()){dismissItem(notice);return true;}
    return super.performAccessibilityAction(host,action,args);
   }
  });
  if(privateSurface){
   SliverGlyph disclosure=new SliverGlyph(getContext(),SliverGlyph.FORWARD,palette.dim);
   disclosure.setRotation(expanded?-90f:90f);disclosure.setTag("notification_disclosure");
   disclosure.circle(android.graphics.Color.TRANSPARENT,CoverGlassBlend.argb(palette.ink,28));
   disclosure.action(expanded?"Collapse notification":"Expand notification",()->toggleExpansion(notice,expanded));
   LinearLayout.LayoutParams toggleSize=new LinearLayout.LayoutParams(dp(48),dp(48));
   line.addView(disclosure,toggleSize);
   line.disclosure(disclosure,content,heading,bodyView,expanded||picture!=null||moreText);
  }
  card.addView(line,new LinearLayout.LayoutParams(-1,-2));
  if(picture!=null&&!expanded){
   ImageView thumbnail=pictureView(picture,false);
   thumbnail.setContentDescription("Expand notification image");
   thumbnail.setOnClickListener(v->toggleExpansion(notice,false));
   thumbnail.setFocusable(true);
   LinearLayout.LayoutParams thumb=new LinearLayout.LayoutParams(dp(52),dp(52));
   thumb.topMargin=dp(4);thumb.bottomMargin=dp(4);card.addView(thumbnail,thumb);
  }
  if(picture!=null&&expanded){
   LinearLayout.LayoutParams imageParams=new LinearLayout.LayoutParams(-1,-2);
   imageParams.topMargin=dp(5);card.addView(pictureView(picture,true),imageParams);
  }
  addActions(card,notice);
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
  params.bottomMargin=dp(8);rows.addView(card,params);
 }
 private static final class NoticeLine extends LinearLayout {
  private View toggle,content;
  private TextView title,body;
  private boolean extra;
  NoticeLine(Context context){super(context);}
  void disclosure(View toggle,View content,TextView title,TextView body,boolean extra){
   this.toggle=toggle;this.content=content;this.title=title;this.body=body;this.extra=extra;
  }
  @Override protected void onMeasure(int w,int h){
   if(toggle!=null){
    boolean show=extra;
    if(!show&&MeasureSpec.getMode(w)!=MeasureSpec.UNSPECIFIED){
     // Use the full row width first, so the chevron cannot create its own truncation.
     content.measure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w),MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
     show=ellipsized(title)||ellipsized(body);
    }
    int visibility=show?VISIBLE:GONE;
    if(toggle.getVisibility()!=visibility)toggle.setVisibility(visibility);
   }
   super.onMeasure(w,h);
  }
  private static boolean ellipsized(TextView text){
   android.text.Layout layout=text==null?null:text.getLayout();
   if(layout==null)return false;
   for(int i=0;i<layout.getLineCount();i++)if(layout.getEllipsisCount(i)>0)return true;
   return false;
  }
 }
 private static final class ExpandedText {
  final String plain,formatted;
  ExpandedText(String plain,String formatted){this.plain=plain;this.formatted=formatted;}
 }
 private ExpandedText expandedText(Bundle extras,String preview,String big,boolean sameProfile){
  if(extras==null||!sameProfile){
   String text=big.isEmpty()?preview:big;return new ExpandedText(text,text);
  }
  ArrayList<String> messages=new ArrayList<>(),plainMessages=new ArrayList<>(),inbox=new ArrayList<>();
  try{
   android.os.Parcelable[] bundled=android.os.Build.VERSION.SDK_INT>=33
    ?extras.getParcelableArray(Notification.EXTRA_MESSAGES,android.os.Parcelable.class)
    :extras.getParcelableArray(Notification.EXTRA_MESSAGES);
   if(bundled!=null){
    Boolean advertised=extras.containsKey(Notification.EXTRA_IS_GROUP_CONVERSATION)
     ?extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION):null;
    NoticeExpansion.Conversation conversation=new NoticeExpansion.Conversation(
     NoticeExpansion.group(advertised,extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)));
    java.util.List<Notification.MessagingStyle.Message> items=Notification.MessagingStyle.Message.getMessagesFromBundleArray(bundled);
    for(int i=Math.max(0,items.size()-NoticeExpansion.MAX_LINES);i<items.size();i++){
     Notification.MessagingStyle.Message m=items.get(i);
     String value=NoticeExpansion.plain(m.getText(),NoticeExpansion.MAX);
     if(value.isEmpty())continue;
     String sender=NoticeExpansion.plain(m.getSender(),80);
     messages.add(conversation.line(sender,value));plainMessages.add(value);
    }
   }
  }catch(RuntimeException malformed){messages.clear();plainMessages.clear();}
  try{
   CharSequence[] lines=extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
   if(lines!=null)for(int i=Math.max(0,lines.length-NoticeExpansion.MAX_LINES);i<lines.length;i++)
    inbox.add(NoticeExpansion.plain(lines[i],NoticeExpansion.MAX));
  }catch(RuntimeException malformed){inbox.clear();}
  String plain=NoticeExpansion.body(preview,big,plainMessages,inbox);
  if(!NoticeExpansion.exposesAdditionalText(preview,plain)&&NoticeExpansion.exposesAdditionalText(preview,big))
   return new ExpandedText(big,big);
  return new ExpandedText(plain,NoticeExpansion.body(preview,big,messages,inbox));
 }
 private ImageView pictureView(Bitmap picture,boolean expanded){
  ImageView image=new ImageView(getContext()){
   @Override public CharSequence getAccessibilityClassName(){
    return expanded?super.getAccessibilityClassName():android.widget.Button.class.getName();
   }
  };
  image.setImageBitmap(picture);
  image.setBackground(shape(palette.base,9));image.setClipToOutline(true);
  if(expanded){
   image.setContentDescription("Notification image");
   image.setAdjustViewBounds(true);
   image.setMaxHeight(dp(238));
   image.setScaleType(ImageView.ScaleType.FIT_CENTER);
  }else image.setScaleType(ImageView.ScaleType.CENTER_CROP);
  return image;
 }
 private boolean isExpanded(StatusBarNotification notice){
  return expandedNoticeKey!=null&&expandedNoticeKey.equals(notice.getKey())&&
   expandedNoticeRevision.stillSame(NoticeMessageState.revision(notice));
 }
 private void clearExpansion(){expandedNoticeKey=null;expandedNoticeRevision=null;}
 private void toggleExpansion(StatusBarNotification notice,boolean collapse){
  if(leaving||editing!=null)return;
  StatusBarNotification live=currentActionNotice(notice);
  if(live==null){
   clearExpansion();refresh();return;
  }
  if(collapse)clearExpansion();
  else{
   expandedNoticeKey=live.getKey();expandedNoticeRevision=NoticeMessageState.revision(live);
  }
  View focus=findFocus();
  boolean restoreFocus=focus!=null&&"notification_disclosure".equals(focus.getTag());
  CoverHaptics.tick(this);refresh();
  for(int index=0;index<rows.getChildCount();index++){
   View card=rows.getChildAt(index);
   if(card instanceof NoticeCard&&live.getKey().equals(((NoticeCard)card).entry.getKey())){
    SliverMotion.content(card);
    View control=card.findViewWithTag("notification_disclosure");
    if(restoreFocus&&control!=null&&control.getVisibility()==VISIBLE)control.requestFocus();
    break;
   }
  }
  announceForAccessibility(collapse?"Notification collapsed":"Notification expanded");
 }
 private void dismissItem(StatusBarNotification notice){
  if(editing!=null)return;
  StatusBarNotification fresh=allowed()?LabNotifications.fresh(getContext(),notice):null;
  if(fresh!=null&&fresh.isClearable()&&LabNotifications.dismiss(getContext(),fresh))CoverHaptics.tick(this);
  refresh();
 }
 private final class NoticeCard extends LinearLayout {
  final StatusBarNotification entry;
  NoticeCard(StatusBarNotification notice){super(DirectNotificationPopup.this.getContext());entry=notice;}
  @Override protected void onDetachedFromWindow(){animate().cancel();super.onDetachedFromWindow();}
 }
 private boolean sameApp(StatusBarNotification notice,Notification.Action action){
  return action!=null&&action.actionIntent!=null&&!action.actionIntent.isActivity()&&
   notice.getPackageName().equals(action.actionIntent.getCreatorPackage());
 }
 private RemoteInput input(StatusBarNotification notice,Notification.Action action){
  if(!sameApp(notice,action)||action.getRemoteInputs()==null||
   android.os.Build.VERSION.SDK_INT>=31&&action.actionIntent.isImmutable())return null;
  for(RemoteInput i:action.getRemoteInputs())
   if(i!=null&&(i.getAllowFreeFormInput()||i.getChoices()!=null&&i.getChoices().length>0))return i;
  return null;
 }
 private DirectNoticePolicy.Action quickAction(StatusBarNotification notice,Notification.Action a){
  if(!sameApp(notice,a)||a.getRemoteInputs()!=null||a.getDataOnlyRemoteInputs()!=null)return null;
  switch(a.getSemanticAction()){
   case Notification.Action.SEMANTIC_ACTION_MARK_AS_READ:return DirectNoticePolicy.Action.READ;
   case Notification.Action.SEMANTIC_ACTION_MARK_AS_UNREAD:return DirectNoticePolicy.Action.UNREAD;
   case Notification.Action.SEMANTIC_ACTION_ARCHIVE:return DirectNoticePolicy.Action.ARCHIVE;
   case Notification.Action.SEMANTIC_ACTION_MUTE:return DirectNoticePolicy.Action.MUTE;
   case Notification.Action.SEMANTIC_ACTION_UNMUTE:return DirectNoticePolicy.Action.UNMUTE;
   // Some apps set just the action title, without Android's optional semantic tag.
   case Notification.Action.SEMANTIC_ACTION_NONE:return DirectNoticePolicy.untypedAction(a.title);
   default:return null;
  }
 }
 private StatusBarNotification currentActionNotice(StatusBarNotification shown){
  if(!allowed()||!surfaceAllowed.getAsBoolean())return null;
  StatusBarNotification live=LabNotifications.fresh(getContext(),shown);
  return live!=null&&matchesPackage(live)&&NoticeMessageState.revision(shown).stillSame(NoticeMessageState.revision(live))?live:null;
 }
 private void addActions(LinearLayout card,StatusBarNotification notice){
  Notification.Action[] choices=notice.getNotification().actions;
  if(choices==null)return;
  java.util.ArrayList<TextView> buttons=new java.util.ArrayList<>();
  boolean replyOffered=false;
  java.util.HashSet<String> labels=new java.util.HashSet<>();
  for(Notification.Action candidate:choices){
   if(input(notice,candidate)!=null){
    if(!replyOffered){buttons.add(chip("Reply",false,()->compose(notice,candidate)));replyOffered=true;}
   }else{
    DirectNoticePolicy.Action command=quickAction(notice,candidate);
    if(command!=null&&labels.add(command.label))buttons.add(chip(command.label,false,()->sendQuickAction(notice,candidate,command)));
   }
  }
  for(int i=0;i<buttons.size();i+=2){
   LinearLayout strip=new LinearLayout(getContext());strip.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
   strip.addView(buttons.get(i),new LinearLayout.LayoutParams(-2,dp(appPress?48:44)));
   if(i+1<buttons.size()){
    LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(-2,dp(appPress?48:44));second.setMarginStart(dp(6));
    strip.addView(buttons.get(i+1),second);
   }
   strip.setPadding(0,0,0,0);
   card.addView(strip,new LinearLayout.LayoutParams(-1,-2));
  }
 }
 private void sendQuickAction(StatusBarNotification notice,Notification.Action displayed,DirectNoticePolicy.Action command){
  if(editing!=null)return;
  StatusBarNotification live=currentActionNotice(notice);
  if(live!=null&&live.getNotification().actions!=null)for(Notification.Action fresh:live.getNotification().actions){
   if(command!=quickAction(live,fresh)||!fresh.actionIntent.equals(displayed.actionIntent))continue;
   try{
    fresh.actionIntent.send();
    CoverHaptics.confirm(this);
    if(command.clears)LabNotifications.acknowledge(live);
    else LabNotifications.reconcile();
    refresh();return;
   }catch(android.app.PendingIntent.CanceledException|RuntimeException failure){break;}
  }
  announceForAccessibility("This notification action is no longer available.");refresh();
 }
 private void resetComposer(boolean keyboard){
  if(editor!=null&&keyboard)hideIme(editor);
  editing=null;editor=null;
  if(composer!=null){surface.removeView(composer);composer=null;}
  if(header!=null)header.setVisibility(VISIBLE);
  if(scroll!=null){scroll.setVisibility(VISIBLE);scroll.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);}
  for(int i=0;i<surface.getChildCount();i++)if(surface.getChildAt(i)!=header&&surface.getChildAt(i)!=scroll)
   surface.getChildAt(i).setVisibility(VISIBLE);
 }
 boolean cancelReply(){
  if(editing==null)return false;
  resetComposer(true);refresh();return true;
 }
 private void compose(StatusBarNotification notice,Notification.Action original){
  if(editing!=null||currentActionNotice(notice)==null)return;
  RemoteInput initial=input(notice,original);
  if(initial==null)return;
  editing=notice;
  Context context=getContext();
  LinearLayout block=new LinearLayout(context);composer=block;block.setOrientation(LinearLayout.VERTICAL);
  block.setAccessibilityPaneTitle("Reply");
  block.setPadding(dp(1),dp(2),dp(1),dp(4));
  if(appSheet!=null){
   for(int i=0;i<surface.getChildCount();i++)surface.getChildAt(i).setVisibility(GONE);
  }else{
   scroll.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  }
  CharSequence who=read(notice.getNotification().extras,Notification.EXTRA_TITLE);
  if(TextUtils.isEmpty(who))who=appTitle(notice.getPackageName());
  LinearLayout toolbar=new LinearLayout(context);toolbar.setGravity(Gravity.CENTER_VERTICAL);
  SliverGlyph back=new SliverGlyph(context,SliverGlyph.BACK,palette.accent);back.action("Cancel reply",this::cancelReply);
  toolbar.addView(back,new LinearLayout.LayoutParams(dp(42),dp(44)));
  TextView to=text("Reply to "+who,15,palette.ink,650);to.setSingleLine(true);to.setEllipsize(TextUtils.TruncateAt.END);
  toolbar.addView(to,new LinearLayout.LayoutParams(0,dp(44),1));block.addView(toolbar);
  EditText draft=new EditText(context);editor=draft;
  draft.setHint("Write a reply");draft.setTextColor(palette.ink);draft.setHintTextColor(palette.dim);
  draft.setTextSize(15);SliverFonts.apply(draft,400);
  draft.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  draft.setMaxLines(2);draft.setMinHeight(dp(46));draft.setPadding(dp(10),dp(7),dp(10),dp(7));
  draft.setBackground(shape(glass(CoverGlassContent.Role.FIELD),16));
  draft.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  draft.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1800)});
  final String[] selected={""};
  TextView feedback=text("",12,palette.dim,500);feedback.setVisibility(GONE);
  feedback.setPadding(dp(4),0,0,dp(3));feedback.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
  TextView send=chip("Send",true,()->{
   String message=initial.getAllowFreeFormInput()?draft.getText().toString().trim():selected[0];
   if(message.isEmpty())return;
   StatusBarNotification current=currentActionNotice(notice);
   if(current!=null&&current.getNotification().actions!=null)for(Notification.Action next:current.getNotification().actions){
    RemoteInput verified=input(current,next);
    if(verified==null||!next.actionIntent.equals(original.actionIntent)||!initial.getResultKey().equals(verified.getResultKey()))continue;
    boolean choice=false;
    if(verified.getChoices()!=null)for(CharSequence value:verified.getChoices())if(value!=null&&message.contentEquals(value))choice=true;
    if(!choice&&!verified.getAllowFreeFormInput())continue;
    try{
     Bundle result=new Bundle();result.putCharSequence(verified.getResultKey(),message);
     android.content.Intent fill=new android.content.Intent();
     RemoteInput.addResultsToIntent(new RemoteInput[]{verified},fill,result);
     RemoteInput.setResultsSource(fill,choice?RemoteInput.SOURCE_CHOICE:RemoteInput.SOURCE_FREE_FORM_INPUT);
     next.actionIntent.send(context,0,fill);
     CoverHaptics.confirm(this);
     LabNotifications.acknowledge(current);cancelReply();return;
    }catch(android.app.PendingIntent.CanceledException|RuntimeException failure){break;}
   }
   feedback.setText(current==null?"This notification changed.":"Couldn’t send. Try again.");
   feedback.setVisibility(VISIBLE);
  });
  send.setEnabled(false);send.setAlpha(.36f);
  Runnable update=()->{
   boolean hasText=!(initial.getAllowFreeFormInput()?draft.getText().toString().trim():selected[0]).isEmpty();
   send.setEnabled(hasText);send.setAlpha(hasText?1f:.36f);
  };
  if(initial.getChoices()!=null&&initial.getChoices().length>0){
   android.widget.HorizontalScrollView options=new android.widget.HorizontalScrollView(context);
   options.setHorizontalScrollBarEnabled(false);
   LinearLayout choices=new LinearLayout(context);choices.setPadding(0,0,0,dp(5));
   java.util.ArrayList<TextView> chips=new java.util.ArrayList<>();
   for(CharSequence value:initial.getChoices()){
    if(value==null||value.length()==0||value.length()>1800)continue;
    final String choice=value.toString();
    TextView option=chip(choice,false,()->{selected[0]=choice;if(initial.getAllowFreeFormInput()){
     draft.setText(choice);draft.setSelection(draft.length());
    }update.run();for(TextView v:chips){
     boolean chosen=choice.contentEquals(v.getText());v.setSelected(chosen);styleChip(v,chosen);
     v.setTextColor(chosen?palette.base:palette.ink);
    }});
    chips.add(option);option.setMaxWidth(dp(190));option.setSingleLine(true);option.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams optionSize=new LinearLayout.LayoutParams(-2,dp(44));optionSize.setMarginEnd(dp(6));
    choices.addView(option,optionSize);
   }
   options.addView(choices);block.addView(options,new LinearLayout.LayoutParams(-1,-2));
  }
  block.addView(feedback,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout toolbarBottom=new LinearLayout(context);toolbarBottom.setGravity(Gravity.END|Gravity.BOTTOM);
  if(initial.getAllowFreeFormInput()){
   toolbarBottom.addView(draft,new LinearLayout.LayoutParams(0,-2,1));
   draft.addTextChangedListener(new android.text.TextWatcher(){
    public void beforeTextChanged(CharSequence s,int start,int count,int after){}
    public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}
    public void afterTextChanged(android.text.Editable e){}
   });
  }
  LinearLayout.LayoutParams button=new LinearLayout.LayoutParams(dp(64),dp(46));button.setMarginStart(dp(6));
  toolbarBottom.addView(send,button);
  block.addView(toolbarBottom,new LinearLayout.LayoutParams(-1,-2));surface.addView(block,new LinearLayout.LayoutParams(-1,-2));
  SliverMotion.content(block);
  if(initial.getAllowFreeFormInput()){
   draft.requestFocus();
   android.view.inputmethod.InputMethodManager ime=context.getSystemService(android.view.inputmethod.InputMethodManager.class);
   if(ime!=null)draft.post(()->{if(editor==draft&&isAttachedToWindow())ime.showSoftInput(draft,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);});
  }
 }
 private void hideIme(View editor){
  android.view.inputmethod.InputMethodManager ime=getContext().getSystemService(android.view.inputmethod.InputMethodManager.class);
  if(ime!=null)ime.hideSoftInputFromWindow(editor.getWindowToken(),0);
 }
 private static CharSequence read(Bundle extras,String key){
  if(extras==null)return "";
  CharSequence value=extras.getCharSequence(key);
  if(value==null)return "";
  return value.subSequence(0,Math.min(value.length(),2048)).toString().trim();
 }
 private CharSequence appTitle(String packageName){
  if(packageName==null||packageName.isEmpty())return "Notifications";
  try{return getContext().getPackageManager().getApplicationLabel(getContext().getPackageManager().getApplicationInfo(packageName,0));}
  catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException missing){return "Notifications";}
 }
 private TextView chip(String label,boolean primary,Runnable callback){
  TextView v=text(label,12,primary?palette.base:palette.ink,650);
  v.setGravity(Gravity.CENTER);styleChip(v,primary);
  v.setOnClickListener(button->callback.run());v.setFocusable(true);
  return v;
 }
 private TextView action(String label,Runnable callback){
  TextView v=text(label,13,palette.accent,600);
  v.setGravity(Gravity.CENTER);v.setPadding(dp(10),0,dp(10),0);
  v.setOnClickListener(button->callback.run());v.setFocusable(true);
  return v;
 }
 private TextView text(CharSequence value,int size,int color,int weight){
  TextView v=new TextView(getContext());
  v.setText(value);v.setTextSize(size);v.setTextColor(color);SliverFonts.apply(v,weight);
  return v;
 }
 private int glass(CoverGlassContent.Role role){return CoverGlassContent.tint(palette.base,palette.ink,role);}
 private void styleChip(TextView view,boolean selected){
  view.setBackground(chipBackground(selected));
  view.setPadding(dp(10),0,dp(10),0);
 }
 private android.graphics.drawable.Drawable chipBackground(boolean selected){
  // A slimmer visible pill without shrinking the actual 44 dp tap target.
  android.graphics.drawable.RippleDrawable pill=new android.graphics.drawable.RippleDrawable(
   android.content.res.ColorStateList.valueOf(CoverGlassBlend.argb(selected?palette.base:palette.ink,32)),
   shape(selected?palette.accent:glass(CoverGlassContent.Role.CONTROL),14),shape(-1,14));
  return new android.graphics.drawable.InsetDrawable(pill,0,dp(7),0,dp(7));
 }
 private GradientDrawable shape(int color,int dpRadius){
  GradientDrawable d=new GradientDrawable();
  d.setColor(color);d.setCornerRadius(dp(dpRadius));return d;
 }
 private int dp(int d){return Math.round(getResources().getDisplayMetrics().density*d);}
}
