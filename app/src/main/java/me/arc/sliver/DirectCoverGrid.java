package me.arc.sliver;

import me.arc.sliver.appearance.CoverFrost;
import me.arc.sliver.appearance.CoverGlassContent;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.CoverGridWidgets;
import me.arc.sliver.navigation.GridDrawerState;
import me.arc.sliver.navigation.GridHomeGesture;
import me.arc.sliver.ui.CoverHaptics;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverPress;

import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.ClipData;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.DragEvent;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Grid Home in the same unlocked, cover-only window. The optional host runs only on visible Grid Home. */
final class DirectCoverGrid extends LinearLayout {
 static final class Item {
  final String key,title,pkg;
  Item(String key,String title,String pkg){this.key=key;this.title=title;this.pkg=pkg;}
 }
 interface Icons {void set(Item item,ImageView image,int edgeDp);}
 private final ScrubPalette palette;
 private final Icons icons;
 private final Consumer<Item> launch,details,pin,appNotices;
 private boolean revealNotices;
 private final Runnable search,notices,settings,widgetsSettings,retryApps,bottomChanged;
 private final LinearLayout header,heading,home,widgetCards;
 private final TextView drawerSearch,editorHint,doneEdit;
 private final LinearLayout editTools,pageStrip;
 private final LinearLayout findBar;
 private final View workspaceSpace;
 private int homePage,drawerEdgesAtDown;
 private boolean editing,tracking,held,swipeActive,widgetTouch,outsideTap,tileOwnsHold;
 private CoverFrost frost;
 private View emptyFavoriteAction;
 private final FrameLayout drawerSurface;
 private float startX,startY;
 private final Rect hitBox=new Rect();
 private final int[] origin=new int[2],targetOrigin=new int[2];
 private final Runnable longHome=this::showHomeMenuFromPress;
 private void removeWallpaperHold(){removeCallbacks(longHome);}
 private void showHomeMenuFromPress(){
  if(tracking&&!tileOwnsHold&&!swipeActive&&!drawering&&!editing&&onCover()){
   held=true;CoverHaptics.hold(this);settings.run();
  }
 }
 private final ScrollView homeScroll;
 private final GridView drawer;
 private final LinearLayout favoriteGrid;
 private final TextView headerTitle,drawerHint,drawerStatus,status;
 private final FrameLayout clockArea;
 private GridNativeWidget nativeClock;
 private final ArrayList<Item> favorites=new ArrayList<>(),apps=new ArrayList<>();
 private final DrawerAdapter adapter;
 private final List<Integer> attachedIds=new ArrayList<>();
 private VisibleHost host;
 private GridNativeWidget nativeMedia;
 private final AppWidgetManager manager;
 private boolean active,drawering,hostListening;
 private int drawerState=GridDrawerState.LOADING;
 private int columns=4,drawerScrollState=AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
 private final SharedPreferences widgetState,appearance;
 private final SharedPreferences.OnSharedPreferenceChangeListener widgetChange=(p,key)->{
  if(key==null||CoverGridPolicy.WIDGETS.equals(key))post(this::refreshWidgets);
 };
 DirectCoverGrid(Context c,ScrubPalette palette,Icons icons,Consumer<Item> launch,Consumer<Item> details,
                 Consumer<Item> pin,Consumer<Item> appNotices,Runnable search,Runnable notices,Runnable settings,Runnable widgetsSettings,Runnable openSettings,Runnable retryApps,Runnable bottomChanged){
  super(c);
  this.palette=palette;this.icons=icons;this.launch=launch;this.details=details;this.pin=pin;this.appNotices=appNotices;
  this.search=search;this.notices=notices;this.settings=settings;this.widgetsSettings=widgetsSettings;this.retryApps=retryApps;this.bottomChanged=bottomChanged;
  widgetState=CoverGridWidgets.state(c);appearance=c.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  manager=AppWidgetManager.getInstance(c);
  setOrientation(VERTICAL);setLayoutDirection(LAYOUT_DIRECTION_LTR);
  setAccessibilityPaneTitle("Sliver Grid Home");setPadding(dp(2),0,dp(2),dp(6));
  header=new LinearLayout(c);header.setGravity(Gravity.CENTER_VERTICAL);
  heading=column();heading.setGravity(Gravity.CENTER_VERTICAL);heading.setMinimumHeight(dp(48));
  headerTitle=text("All apps",19,palette.ink,720);headerTitle.setAccessibilityHeading(true);headerTitle.setVisibility(GONE);
  heading.addView(headerTitle,new LayoutParams(-1,-2));
  SliverPress.control(heading,true,v->{if(drawering&&onCover())closeApps();});
  drawerHint=text("Tap here to go Home",12,palette.ink,500);
  drawerHint.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);drawerHint.setVisibility(GONE);
  heading.addView(drawerHint,new LayoutParams(-1,-2));
  clockArea=new FrameLayout(c);
  heading.addView(clockArea,new LayoutParams(-1,-2));
  refreshClock();
  header.addView(heading,new LayoutParams(0,-2,1));
  doneEdit=text("Done",13,palette.accent,700);doneEdit.setGravity(Gravity.CENTER);doneEdit.setVisibility(GONE);
  SliverPress.control(doneEdit,true,v->endEdit());header.addView(doneEdit,new LayoutParams(dp(56),dp(48)));
  header.setMinimumHeight(dp(50));addView(header,new LayoutParams(-1,-2));
  drawerSearch=text("Search apps",14,palette.ink,550);drawerSearch.setPadding(dp(7),0,dp(10),0);
  drawerSearch.setGravity(Gravity.CENTER_VERTICAL);drawerSearch.setVisibility(GONE);
  drawerSearch.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  drawerSearch.setMinHeight(dp(48));drawerSearch.setMaxLines(2);
  drawerSearch.setEllipsize(TextUtils.TruncateAt.END);
  findBar=new LinearLayout(c);findBar.setGravity(Gravity.CENTER_VERTICAL);findBar.setPaddingRelative(dp(9),dp(2),dp(10),dp(2));
  findBar.setVisibility(GONE);findBar.setContentDescription("Search apps");
  SliverPress.control(findBar,true,v->{if(onCover()&&drawering&&!editing)search.run();});
  findBar.setFocusable(true);findBar.setDefaultFocusHighlightEnabled(true);
  findBar.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   @Override public void onInitializeAccessibilityNodeInfo(View v,AccessibilityNodeInfo node){
    super.onInitializeAccessibilityNodeInfo(v,node);node.setClassName(android.widget.Button.class.getName());
   }
  });
  SliverGlyph finder=new SliverGlyph(c,SliverGlyph.SEARCH,palette.dim);
  finder.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  findBar.addView(finder,new LayoutParams(dp(35),dp(48)));
  findBar.addView(drawerSearch,new LayoutParams(0,-2,1));
  editorHint=text("",12,palette.dim,520);editorHint.setPadding(dp(3),dp(3),dp(3),dp(9));
  editorHint.setVisibility(GONE);addView(editorHint,new LayoutParams(-1,-2));
  editTools=new LinearLayout(c);editTools.setGravity(Gravity.CENTER_VERTICAL);editTools.setVisibility(GONE);
  TextView addApps=editAction("Add apps",()->setDrawer(true));
  TextView addWidgets=editAction("Widgets",widgetsSettings);
  TextView editSettings=editAction("Settings",openSettings);
  editTools.addView(addApps,new LayoutParams(0,-2,1));
  LayoutParams addWidgetSlot=new LayoutParams(0,-2,1);addWidgetSlot.setMarginStart(dp(6));
  editTools.addView(addWidgets,addWidgetSlot);
  LayoutParams settingsSlot=new LayoutParams(0,-2,1);settingsSlot.setMarginStart(dp(6));
  editTools.addView(editSettings,settingsSlot);
  status=text("",11,palette.ink,580);status.setPadding(dp(7),dp(3),dp(7),dp(3));
  status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);status.setVisibility(GONE);
  addView(status,new LayoutParams(-1,-2));status.setOnClickListener(v->status.setVisibility(GONE));
  homeScroll=new ScrollView(c);homeScroll.setFillViewport(true);homeScroll.setVerticalScrollBarEnabled(false);
  home=column();homeScroll.addView(home,new ScrollView.LayoutParams(-1,-2));addView(homeScroll,new LayoutParams(-1,0,1));
  widgetCards=column();home.addView(widgetCards,new LayoutParams(-1,-2));
  workspaceSpace=new View(c);workspaceSpace.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  home.addView(workspaceSpace,new LayoutParams(-1,0,1));
  favoriteGrid=column();LayoutParams favoriteLayout=new LayoutParams(-1,-2);favoriteLayout.topMargin=dp(7);home.addView(favoriteGrid,favoriteLayout);
  pageStrip=new LinearLayout(c);pageStrip.setGravity(Gravity.CENTER);pageStrip.setVisibility(GONE);
  addView(pageStrip,new LayoutParams(-1,-2));
  LayoutParams editorDock=new LayoutParams(-1,-2);editorDock.topMargin=dp(8);
  addView(editTools,editorDock);
  drawer=new GridView(c);drawer.setNumColumns(columns);drawer.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
  drawer.setHorizontalSpacing(dp(4));drawer.setVerticalSpacing(dp(4));drawer.setVerticalScrollBarEnabled(false);drawer.setVisibility(GONE);
  drawer.setSelector(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
  adapter=new DrawerAdapter();
  drawer.setAdapter(adapter);drawer.setFastScrollEnabled(false);
  drawer.setOnScrollListener(new AbsListView.OnScrollListener(){
   @Override public void onScrollStateChanged(AbsListView view,int state){drawerScrollState=state;}
   @Override public void onScroll(AbsListView view,int first,int visible,int total){}
  });
  drawerSurface=new FrameLayout(c);drawerSurface.setVisibility(GONE);
  drawerSurface.setPaddingRelative(dp(6),dp(5),dp(6),dp(4));
  drawerSurface.addView(drawer,new FrameLayout.LayoutParams(-1,-1));
  drawerStatus=text("",14,palette.ink,550);
  drawerStatus.setGravity(Gravity.CENTER);drawerStatus.setPadding(dp(16),dp(8),dp(16),dp(8));drawerStatus.setMinHeight(dp(48));
  drawerStatus.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
  drawerStatus.setVisibility(GONE);
  drawerSurface.addView(drawerStatus,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
  addView(drawerSurface,new LayoutParams(-1,0,1));
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  setFocusableInTouchMode(true);
 }
 private final class DrawerAdapter extends BaseAdapter{
  @Override public int getCount(){return drawerApps.size();}
  @Override public Object getItem(int position){return drawerApps.get(position);}
  @Override public long getItemId(int position){return position;}
  @Override public View getView(int position,View old,ViewGroup group){
   Tile v=old instanceof Tile?(Tile)old:new Tile();
   v.bind(drawerApps.get(position),false);v.setLayoutParams(new AbsListView.LayoutParams(-1,tileHeight()));return v;
  }
 }
 private TextView editAction(String label,Runnable run){
  TextView action=text(label,13,palette.ink,650);action.setGravity(Gravity.CENTER);action.setMinHeight(dp(48));
  action.setPadding(dp(6),dp(3),dp(6),dp(3));action.setBackground(ripple(palette.field,12));action.setFocusable(true);
  SliverPress.control(action,true,v->{if(onCover())run.run();});return action;
 }
 View finder(){return findBar;}
 void useFrost(CoverFrost source){frost=source;if(drawering)refreshFrost();}
 void refreshFrost(){
  if(!active||!drawering)return;
  CoverFrost.bind(findBar,frost,palette.field,palette.ink,dp(28),dp(1));
  findBar.setForeground(ripple(android.graphics.Color.TRANSPARENT,28));
 }
 void setApps(List<Item> f,List<Item> all,boolean loading,boolean failed){
  java.util.LinkedHashMap<String,Item> possible=new java.util.LinkedHashMap<>();
  for(Item item:f)possible.put(item.key,item);
  List<Item> arranged=new ArrayList<>();
  for(String key:CoverGridPolicy.orderedPins(new ArrayList<>(possible.keySet()),appearance.getString(CoverGridPolicy.PIN_ORDER,"")))
   arranged.add(possible.get(key));
  if(!same(favorites,arranged)){
   favorites.clear();favorites.addAll(arranged);rebuildFavorites();
  }else if(favoriteGrid.getChildCount()==0)rebuildFavorites();
  if(!same(apps,all)){apps.clear();apps.addAll(all);refreshDrawerApps();}
  boolean addMode=editing&&drawering;
  if(addMode)refreshDrawerApps();
  int state=GridDrawerState.resolve(!apps.isEmpty(),loading,failed);
  if(drawerState!=state||addMode){drawerState=state;renderDrawerState();}
 }
 private int tileHeight(){
  float fontScale=getResources().getConfiguration().fontScale;
  int icon=CoverGridPolicy.iconSize(AppIconSize.initial(appearance));
  // Keep a consistent optical gap even with the largest selected icons or text.
  return dp(Math.max(drawering?62:76,icon+Math.round(18*fontScale)+(drawering?10:15)));
 }
 private final List<Item> drawerApps=new ArrayList<>();
 private void refreshDrawerApps(){
  drawerApps.clear();
  java.util.HashSet<String> pinned=new java.util.HashSet<>();
  if(editing)for(Item item:favorites)pinned.add(item.key);
  for(Item item:apps)if(!pinned.contains(item.key))drawerApps.add(item);
  adapter.notifyDataSetChanged();
 }
 private void renderDrawerState(){
  boolean allPinned=editing&&drawerState==GridDrawerState.READY&&drawerApps.isEmpty();
  boolean ready=drawerState==GridDrawerState.READY&&!allPinned;
  boolean canRetry=drawering&&drawerState==GridDrawerState.ERROR;
  drawer.setVisibility(drawering&&ready?VISIBLE:GONE);
  drawerStatus.setVisibility(drawering&&!ready?VISIBLE:GONE);
  drawerStatus.setText(allPinned?"Every available app is already pinned.":GridDrawerState.copy(drawerState));
  drawerStatus.setOnClickListener(canRetry?v->{if(onCover())retryApps.run();}:null);
  drawerStatus.setClickable(canRetry);drawerStatus.setFocusable(canRetry);
  drawerStatus.setBackground(canRetry?ripple(palette.field,14):null);
 }
 private static boolean same(List<Item> a,List<Item> b){
  if(a.size()!=b.size())return false;
  for(int i=0;i<a.size();i++)if(!a.get(i).key.equals(b.get(i).key)||!a.get(i).title.equals(b.get(i).title))return false;
  return true;
 }
 void setHomeVisible(boolean value){
  if(active==value)return;
  active=value;setVisibility(value?VISIBLE:GONE);updateFinderVisibility();
  refreshNotices();
  if(value){refreshWidgets();GridClockFace.updateBattery(getContext(),clockArea);if(drawering)post(this::refreshFrost);}else{removeCallbacks(longHome);tracking=false;held=false;swipeActive=false;outsideTap=false;stopHost();}
 }
 private boolean canRevealNotices(){
  return active&&!editing&&appearance.getBoolean(WidgetNoticeIndex.ENABLED,false)
   &&LabNotifications.unlocked(getContext())&&LabNotifications.granted(getContext());
 }
 private static String noticeCountLabel(int count){return count+(count==1?" notification":" notifications");}
 void refreshNotices(){
  revealNotices=canRevealNotices();
  for(int i=0;i<drawer.getChildCount();i++)if(drawer.getChildAt(i) instanceof Tile)((Tile)drawer.getChildAt(i)).refreshBadge();
  for(int i=0;i<favoriteGrid.getChildCount();i++){
   View row=favoriteGrid.getChildAt(i);
   if(row instanceof ViewGroup){ViewGroup group=(ViewGroup)row;
    for(int j=0;j<group.getChildCount();j++)if(group.getChildAt(j) instanceof Tile)((Tile)group.getChildAt(j)).refreshBadge();
   }
  }
 }
 void refreshAppearance(){rebuildFavorites();adapter.notifyDataSetChanged();}
 void message(String summary){status.setText(summary);status.setVisibility(VISIBLE);}
 void safeBottom(int px){
  int bottom=Math.max(px,dp(6));
  if(getPaddingBottom()!=bottom)setPadding(getPaddingLeft(),getPaddingTop(),getPaddingRight(),bottom);
 }
 boolean bottomSlotVisible(){return active&&!drawering&&!editing;}
 void refreshClock(){
  clockArea.removeAllViews();
  if(appearance.getBoolean("widget_clock_enabled",true)){
   View face=GridClockFace.create(getContext(),palette,false);
   if(face!=null)clockArea.addView(face,new FrameLayout.LayoutParams(-1,-2));
  }
  if(nativeClock!=null)nativeClock.refreshClock();
  clockArea.setVisibility(!drawering&&!editing?VISIBLE:GONE);
 }
 boolean inDrawer(){return active&&drawering;}
 boolean editing(){return active&&editing;}
 void resetHome(){endEdit();setDrawer(false);changeHomePage(0,0);status.setVisibility(GONE);homeScroll.scrollTo(0,0);}
 void enterEdit(){
  if(!onCover()||editing)return;
  setDrawer(false);editing=true;updateHeader();rebuildFavorites();refreshWidgetsForEdit();
  bottomChanged.run();
  announceForAccessibility("Edit Grid Home. Hold then drag an app or widget handle.");
 }
 void endEdit(){
  if(!editing)return;
  editing=false;setDrawer(false);updateHeader();rebuildFavorites();refreshWidgetsForEdit();bottomChanged.run();
 }
 private void refreshWidgetsForEdit(){stopHost();refreshWidgets();}
 void openApps(){if(onCover())setDrawer(true);}
 void closeApps(){setDrawer(false);}
 private void updateHeader(){
  headerTitle.setText(drawering?(editing?"Add apps":"All apps"):"Edit Home");
  headerTitle.setVisibility(drawering||editing?VISIBLE:GONE);
  boolean goHome=drawering;
  heading.setClickable(goHome);heading.setFocusable(goHome);
  heading.setDefaultFocusHighlightEnabled(true);
  heading.setContentDescription(goHome?(editing?"Add apps. Back to editing Home":"All apps. Return to Grid Home"):null);
  headerTitle.setImportantForAccessibility(goHome?IMPORTANT_FOR_ACCESSIBILITY_NO:IMPORTANT_FOR_ACCESSIBILITY_AUTO);
  heading.setAccessibilityHeading(goHome);
  drawerHint.setVisibility(goHome&&!editing?VISIBLE:GONE);
  clockArea.setVisibility(drawering||editing?GONE:VISIBLE);
  doneEdit.setVisibility(editing?VISIBLE:GONE);
  refreshNotices();
  updateFinderVisibility();
  workspaceSpace.setVisibility(editing?GONE:VISIBLE);
  editorHint.setText(drawering&&editing?"Tap an app to pin it. Tap the heading to return.":"Hold and drag favorites or widgets to reorder.");
  editTools.setVisibility(editing&&!drawering?VISIBLE:GONE);
  editorHint.setVisibility(editing?VISIBLE:GONE);
 }
 private void updateFinderVisibility(){
  boolean visible=active&&drawering&&!editing;
  drawerSearch.setVisibility(visible?VISIBLE:GONE);findBar.setVisibility(visible?VISIBLE:GONE);
 }
 private void setDrawer(boolean show){
  if(drawering==show)return;
  drawering=show;updateHeader();
  homeScroll.setVisibility(show?GONE:VISIBLE);drawerSurface.setVisibility(show?VISIBLE:GONE);renderPages();refreshDrawerApps();renderDrawerState();
  if(show){drawer.setSelection(0);stopHost();refreshFrost();}else refreshWidgets();
  View incoming=show?drawerSurface:homeScroll;
  if(android.animation.ValueAnimator.areAnimatorsEnabled()){
   incoming.animate().cancel();incoming.setAlpha(.89f);incoming.setTranslationY(dp(show?20:-14));
   incoming.animate().translationY(0).alpha(1).setDuration(210)
    .setInterpolator(new android.view.animation.PathInterpolator(.2f,.8f,.24f,1f)).start();
  }
  setAccessibilityPaneTitle(show?(editing?"Add apps":"All apps"):(editing?"Edit Grid Home":"Sliver Grid Home"));bottomChanged.run();
 }
 private boolean onCover(){return active&&isAttachedToWindow()&&InnerSurface.live(getContext());}
 private boolean inside(View view,float x,float y){
  if(!view.isShown()||!view.getLocalVisibleRect(hitBox))return false;
  // ACTION_DOWN arrives in Grid coordinates, not the cover display's raw space.
  // In a scaled/offset Samsung window those spaces do not necessarily agree.
  getLocationInWindow(origin);view.getLocationInWindow(targetOrigin);
  return hitBox.contains((int)Math.floor(x+origin[0]-targetOrigin[0]),(int)Math.floor(y+origin[1]-targetOrigin[1]));
 }
 private boolean onApp(float x,float y){
  for(int n=0;n<favoriteGrid.getChildCount();n++)if(favoriteGrid.getChildAt(n) instanceof LinearLayout){
   LinearLayout row=(LinearLayout)favoriteGrid.getChildAt(n);
   for(int i=0;i<row.getChildCount();i++)if(row.getChildAt(i) instanceof Tile&&inside(row.getChildAt(i),x,y))return true;
  }
  return false;
 }
 private void cancelChildGesture(MotionEvent e){
  MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
  try{super.dispatchTouchEvent(cancel);}finally{cancel.recycle();}
 }
 private boolean outsideDrawer(float x,float y){
  return drawering&&!editing&&!inside(drawerSurface,x,y)&&!inside(findBar,x,y)&&!inside(status,x,y);
 }
 private boolean scrolls(float dy,float x,float y){
  int direction=dy<0?1:-1;
  return drawering?inside(drawer,x,y)&&drawer.canScrollVertically(direction):
   inside(homeScroll,x,y)&&homeScroll.canScrollVertically(direction);
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  int action=e.getActionMasked();float x=e.getX(),y=e.getY();
  if(action==MotionEvent.ACTION_DOWN){
   removeCallbacks(longHome);startX=x;startY=y;held=false;swipeActive=false;tileOwnsHold=false;
   widgetTouch=!drawering&&inside(widgetCards,x,y);
   // Freeze edge eligibility at DOWN; scrolling to that edge is not an exit gesture.
   boolean onDrawer=drawering&&(inside(drawer,x,y)||inside(header,x,y)&&!inside(doneEdit,x,y));
   drawerEdgesAtDown=GridHomeGesture.drawerEdges(onDrawer,drawer.canScrollVertically(-1),
    drawer.canScrollVertically(1),drawerScrollState==AbsListView.OnScrollListener.SCROLL_STATE_FLING);
   outsideTap=active&&outsideDrawer(x,y);
   tracking=active&&e.getY()<=getHeight()-getPaddingBottom()&&(!drawering||drawerEdgesAtDown!=0);
   if(tracking&&!drawering&&!editing&&!widgetTouch&&!onApp(x,y)&&(emptyFavoriteAction==null||!inside(emptyFavoriteAction,x,y))&&!inside(status,x,y))
    postDelayed(longHome,ViewConfiguration.getLongPressTimeout());
   return super.dispatchTouchEvent(e)||tracking||outsideTap;
  }
  float dx=x-startX,dy=y-startY,scale=getResources().getDisplayMetrics().density;
  if(outsideTap){
   int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
   outsideTap=GridHomeGesture.keepOutsideTap(dx,dy,slop,e.getPointerCount(),
    action!=MotionEvent.ACTION_CANCEL&&outsideDrawer(x,y));
   if(outsideTap&&action==MotionEvent.ACTION_UP&&onCover()){
    outsideTap=false;tracking=false;cancelChildGesture(e);
    CoverHaptics.tick(this);closeApps();return true;
   }
  }
  if(Math.abs(dx)>dp(9)||Math.abs(dy)>dp(9)||e.getPointerCount()>1)removeCallbacks(longHome);
  // Once the finger moves into the list, reversing direction is still a scroll.
  if(drawering&&!swipeActive&&(Math.abs(dy)>dp(10)&&!GridHomeGesture.canDismiss(drawerEdgesAtDown,dy)
    ||Math.abs(dx)>dp(16)&&Math.abs(dx)>Math.abs(dy)))tracking=false;
  if(held){
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){cancelChildGesture(e);tracking=false;held=false;}
   return true;
  }
  if(tracking&&action==MotionEvent.ACTION_MOVE&&!swipeActive&&e.getPointerCount()==1&&Math.abs(dy)>dp(17)
    &&Math.abs(dy)>Math.abs(dx)*1.35f&&!widgetTouch&&!scrolls(dy,startX,startY)
    &&(drawering?GridHomeGesture.canDismiss(drawerEdgesAtDown,dy):!editing||dy<0)){
   cancelChildGesture(e);swipeActive=true;
  }
  if(tracking&&!swipeActive&&action==MotionEvent.ACTION_UP&&e.getPointerCount()==1){
   int direction=GridHomeGesture.page(dx/scale,dy/scale,drawering,widgetTouch);
   if(direction!=0&&onCover()&&homePage+direction>=0&&homePage+direction<CoverGridPolicy.pageCount(favorites.size(),columns)){
    cancelChildGesture(e);tracking=false;outsideTap=false;
    changeHomePage(homePage+direction,direction);CoverHaptics.tick(this);return true;
   }
  }
  if(!swipeActive&&tracking&&action==MotionEvent.ACTION_UP&&GridHomeGesture.action(
   dx/scale,dy/scale,drawering,editing,widgetTouch,scrolls(dy,startX,startY),drawerEdgesAtDown)!=GridHomeGesture.NONE){
   cancelChildGesture(e);swipeActive=true;
  }
  if(swipeActive){
   if(action==MotionEvent.ACTION_UP){
    tracking=false;swipeActive=false;
    if(onCover()){
     int gesture=GridHomeGesture.action(dx/scale,dy/scale,drawering,editing,widgetTouch,false,drawerEdgesAtDown);
     gesture=GridHomeGesture.assign(gesture,appearance.getInt(GridHomeGesture.UP,GridHomeGesture.APPS),
      appearance.getInt(GridHomeGesture.DOWN,GridHomeGesture.ALERTS),editing);
     if(gesture!=GridHomeGesture.NONE)CoverHaptics.tick(this);
     if(gesture==GridHomeGesture.APPS)setDrawer(true);
     else if(gesture==GridHomeGesture.SEARCH)search.run();
     else if(gesture==GridHomeGesture.HOME)setDrawer(false);
     else if(gesture==GridHomeGesture.ALERTS)notices.run();
    }
   }else if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){tracking=false;swipeActive=false;}
   return true;
  }
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){
   removeCallbacks(longHome);tracking=false;outsideTap=false;
  }
  return super.dispatchTouchEvent(e);
 }
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
  super.onInitializeAccessibilityNodeInfo(info);
  info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x351010,drawering?"Return to Home":"Browse all apps"));
  if(!drawering&&!editing){info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x351011,"Home menu"));info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x351012,"Notifications"));}
 }
 @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
  if(onCover()){
   if(action==0x351010){setDrawer(!drawering);return true;}
   if(action==0x351011&&!drawering&&!editing){settings.run();return true;}
   if(action==0x351012&&!drawering&&!editing){notices.run();return true;}
  }
  return super.performAccessibilityAction(action,args);
 }
 private boolean drag(View source,DragItem item){
  if(!onCover()||!editing||drawering)return false;
  return source.startDragAndDrop(ClipData.newPlainText("Reorder Grid Home",""),new View.DragShadowBuilder(source),item,0);
 }
 private static final class DragItem {
  final String key; final int widget;
  DragItem(String key,int widget){this.key=key;this.widget=widget;}
 }
 private void acceptDrop(View view,DragItem target){
  view.setOnDragListener((v,e)->{
   Object local=e.getLocalState();if(!(local instanceof DragItem)||!editing)return false;
   DragItem from=(DragItem)local;
   if((from.widget!=0)!=(target.widget!=0))return false;
   switch(e.getAction()){
    case DragEvent.ACTION_DRAG_STARTED:return true;
    case DragEvent.ACTION_DRAG_ENTERED:v.setSelected(true);v.setAlpha(.64f);return true;
    case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:v.setSelected(false);v.setAlpha(1);return true;
    case DragEvent.ACTION_DROP:
     v.setSelected(false);v.setAlpha(1);if(!onCover())return false;
     boolean moved=from.widget!=0?moveWidget(from.widget,target.widget):moveFavorite(from.key,target.key);
     if(moved)CoverHaptics.confirm(this);
     return moved;
    default:return true;
   }
  });
 }
 private boolean moveFavorite(String from,String to){
  List<String> ordered=new ArrayList<>();for(Item item:favorites)ordered.add(item.key);
  if(!CoverGridPolicy.reorder(ordered,from,to))return false;
  List<Item> next=new ArrayList<>();
  for(String key:ordered)for(Item item:favorites)if(key.equals(item.key)){next.add(item);break;}
  favorites.clear();favorites.addAll(next);
  appearance.edit().putString(CoverGridPolicy.PIN_ORDER,String.join("\n",ordered)).apply();
  homePage=CoverGridPolicy.pageFor(ordered.indexOf(from),columns);
  post(this::refreshHomePage);return true;
 }
 private boolean moveWidget(int from,int to){
  List<Integer> ids=CoverGridWidgets.ids(getContext());
  if(!CoverGridPolicy.reorder(ids,from,to))return false;
  widgetState.edit().putString(CoverGridPolicy.WIDGETS,CoverGridPolicy.encode(ids)).apply();return true;
 }
 private void refreshHomePage(){rebuildFavorites();refreshWidgets();}
 private void changeHomePage(int next,int motion){
  int max=CoverGridPolicy.pageCount(favorites.size(),columns)-1;
  next=Math.min(max,Math.max(0,next));
  if(next==homePage)return;
  homePage=next;homeScroll.scrollTo(0,0);refreshHomePage();
  if(motion!=0&&android.animation.ValueAnimator.areAnimatorsEnabled()){
   home.animate().cancel();home.setAlpha(.86f);home.setTranslationX(dp(21)*motion);
   home.animate().translationX(0).alpha(1).setDuration(190)
    .setInterpolator(new android.view.animation.PathInterpolator(.2f,.8f,.24f,1f)).start();
  }
  announceForAccessibility("Home page "+(homePage+1)+" of "+(max+1));
 }
 private void renderPages(){
  pageStrip.removeAllViews();
  int pages=CoverGridPolicy.pageCount(favorites.size(),columns);
  pageStrip.setVisibility(!drawering&&pages>1?VISIBLE:GONE);
  if(pages<=1||drawering)return;
  if(!editing){
   int first=Math.max(0,Math.min(homePage-2,pages-5));
   for(int page=first;page<Math.min(pages,first+5);page++){
    int target=page;
    TextView dot=text(page==homePage?"●":"○",12,page==homePage?palette.ink:palette.dim,600);
    dot.setGravity(Gravity.CENTER);dot.setContentDescription("Home page "+(target+1)+" of "+pages);
    dot.setSelected(target==homePage);dot.setFocusable(true);
    pageStrip.addView(dot,new LayoutParams(dp(48),dp(48)));
    SliverPress.control(dot,true,v->changeHomePage(target,Integer.signum(target-homePage)));
   }
   return;
  }
  for(int direction:new int[]{-1,0,1}){
   if(direction==0){
    TextView index=text("Page "+(homePage+1)+" of "+pages,11,palette.dim,550);
    index.setGravity(Gravity.CENTER);index.setPadding(dp(7),0,dp(7),0);
    pageStrip.addView(index,new LayoutParams(-2,-2));continue;
   }
   int target=CoverGridPolicy.pageTarget(homePage,direction,favorites.size(),columns);
   SliverGlyph step=new SliverGlyph(getContext(),direction<0?SliverGlyph.BACK:SliverGlyph.FORWARD,palette.ink);
   step.action(direction<0?"Previous Home page":"Next Home page",()->changeHomePage(homePage+direction,direction));
   step.setEnabled(target>=0);step.setVisibility(target<0?INVISIBLE:VISIBLE);
   pageStrip.addView(step,new LayoutParams(dp(48),dp(48)));
   if(editing&&target>=0)acceptDrop(step,new DragItem(favorites.get(target).key,0));
  }
 }
 private void rebuildFavorites(){
  homePage=Math.min(homePage,CoverGridPolicy.pageCount(favorites.size(),columns)-1);
  renderPages();favoriteGrid.removeAllViews();
  emptyFavoriteAction=null;
  if(favorites.isEmpty()){
   if(editing){
    TextView empty=text("No favorites yet",13,palette.dim,550);empty.setGravity(Gravity.CENTER);
    empty.setMinHeight(dp(48));favoriteGrid.addView(empty,new LayoutParams(-1,-2));
    for(int r=0;r<2;r++){
     LinearLayout slots=new LinearLayout(getContext());favoriteGrid.addView(slots,new LayoutParams(-1,tileHeight()));
     for(int col=0;col<columns;col++)addEmptyTile(slots,null);
    }
   }else{
    TextView add=text("Add your first favorite",14,palette.ink,650);add.setGravity(Gravity.CENTER);
    add.setMinHeight(dp(48));add.setBackground(ripple(palette.field,15));add.setFocusable(true);
    SliverPress.control(add,true,v->{if(onCover()){enterEdit();openApps();}});
    emptyFavoriteAction=add;
    favoriteGrid.addView(add,new LayoutParams(-1,-2));
   }
   return;
  }
  LinearLayout row=null;int first=homePage*CoverGridPolicy.perPage(columns);
  int last=Math.min(favorites.size(),first+CoverGridPolicy.perPage(columns));
  for(int i=first;i<last;i++){
   if(i%columns==0){row=new LinearLayout(getContext());favoriteGrid.addView(row,new LayoutParams(-1,tileHeight()));}
   Tile tile=new Tile();tile.bind(favorites.get(i),true);row.addView(tile,new LayoutParams(0,-1,1));
  }
  int used=last-first;
  int remaining=editing?CoverGridPolicy.perPage(columns)-used:(columns-used%columns)%columns;
  for(int n=0;n<remaining;n++){
   if((used+n)%columns==0){row=new LinearLayout(getContext());favoriteGrid.addView(row,new LayoutParams(-1,tileHeight()));}
   if(row==null)break;
   if(editing)addEmptyTile(row,favorites.get(last-1).key);
   else row.addView(new View(getContext()),new LayoutParams(0,-1,1));
  }
 }
 private void addEmptyTile(LinearLayout row,String lastKey){
  FrameLayout slot=new FrameLayout(getContext());
  LayoutParams cell=new LayoutParams(0,-1,1);cell.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(slot,cell);
  slot.setBackground(ripple(SliverTheme.blendOver(SliverTheme.hairline(palette.ink),palette.base),14));
  SliverGlyph add=new SliverGlyph(getContext(),SliverGlyph.ADD,palette.dim);
  add.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  slot.addView(add,new FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER));
  slot.setContentDescription(lastKey==null?"Add an app":"Add an app, or drop to move to the end of this page");
  slot.setFocusable(true);slot.setDefaultFocusHighlightEnabled(true);
  SliverPress.control(slot,true,v->{if(onCover())openApps();});
  if(lastKey!=null)acceptDrop(slot,new DragItem(lastKey,0));
 }
 private final class Tile extends LinearLayout {
  final ImageView image;
  final FrameLayout iconFrame;
  final View badge;
  final TextView label;
  Tile(){
   super(DirectCoverGrid.this.getContext());setOrientation(VERTICAL);setGravity(Gravity.CENTER);
   setBackground(ripple(android.graphics.Color.TRANSPARENT,15));setFocusable(true);
   image=new ImageView(getContext());image.setScaleType(ImageView.ScaleType.FIT_CENTER);
   iconFrame=new FrameLayout(getContext());addView(iconFrame,new LayoutParams(dp(40),dp(36)));
   image.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
   iconFrame.addView(image,new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));
   badge=new View(getContext());badge.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);badge.setVisibility(GONE);
   GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);
   dot.setColor(palette.ink);dot.setStroke(dp(1),palette.base);badge.setBackground(dot);
   iconFrame.addView(badge,new FrameLayout.LayoutParams(dp(9),dp(9),Gravity.TOP|Gravity.END));
   label=text("",12,palette.ink,500);label.setGravity(Gravity.CENTER);label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);
   label.setPaddingRelative(dp(3),0,dp(3),0);label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
   label.setShadowLayer(dp(1.5f),0,dp(1),SliverTheme.hairline(palette.base));
   label.setMinHeight(dp(19));LayoutParams caption=new LayoutParams(-1,-2);caption.topMargin=dp(4);
   addView(label,caption);
  }
  private Item bound;
  private boolean pinnedTile;
  private int noticeCount;
  @Override public boolean dispatchTouchEvent(MotionEvent event){
   if(event.getActionMasked()==MotionEvent.ACTION_DOWN&&bound!=null){
    // The real child target has priority even if a cover transform fooled the
    // wallpaper hit-test. Never race two long-press handlers for the same hold.
    tileOwnsHold=true;removeWallpaperHold();
   }
   return super.dispatchTouchEvent(event);
  }
  void refreshBadge(){
   if(bound==null)return;
   int count=revealNotices?WidgetNoticeIndex.count(bound.pkg):0;
   if(count==noticeCount&&getContentDescription()!=null)return;
   noticeCount=count;
   badge.setVisibility(count>0?VISIBLE:GONE);
   setContentDescription(count>0?bound.title+", "+noticeCountLabel(count):bound.title);
  }
  @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
   super.onInitializeAccessibilityNodeInfo(info);
   if(noticeCount>0&&!editing)info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x351015,"Show notifications"));
   if(!editing||!pinnedTile||bound==null)return;
   int index=favorites.indexOf(bound);
   if(index>0)info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x351013,"Move earlier"));
   if(index>=0&&index+1<favorites.size())info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x351014,"Move later"));
  }
  @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
   if(action==0x351015&&noticeCount>0&&bound!=null&&onCover()&&canRevealNotices()&&WidgetNoticeIndex.count(bound.pkg)>0){
    appNotices.accept(bound);return true;
   }
   if((action==0x351013||action==0x351014)&&editing&&pinnedTile&&bound!=null&&onCover()){
    int current=favorites.indexOf(bound),target=current+(action==0x351013?-1:1);
    if(current<0||target<0||target>=favorites.size())return false;
    if(moveFavorite(bound.key,favorites.get(target).key)){
     announceForAccessibility(bound.title+" moved to position "+(target+1));return true;
    }
   }
   return super.performAccessibilityAction(action,args);
  }
  void bind(Item item,boolean favorite){
   bound=item;pinnedTile=favorite;
   setBackground(ripple(editing&&favorite?palette.field:android.graphics.Color.TRANSPARENT,15));
   label.setText(item.title);noticeCount=-1;refreshBadge();
   label.setVisibility(!favorite||appearance.getBoolean("direct_cover_favorite_names",
    appearance.getBoolean("drawer_labels",true))?VISIBLE:GONE);
   int edge=CoverGridPolicy.iconSize(AppIconSize.initial(appearance));
   int size=dp(edge);
   iconFrame.setLayoutParams(new LayoutParams(size+dp(4),size));
   image.setLayoutParams(new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
   image.setTag(item.key);image.setImageDrawable(null);icons.set(item,image,edge);
   SliverPress.control(this,true,v->{
    if(editing){if(!favorite){pin.accept(item);setDrawer(false);}return;}
    launch.accept(item);
   });
   setOnLongClickListener(v->{
    v.setHapticFeedbackEnabled(CoverHaptics.enabled(getContext()));
    if(editing){return favorite&&drag(v,new DragItem(item.key,0));}
    details.accept(item);return true;
   });
   if(editing&&favorite)acceptDrop(this,new DragItem(item.key,0));
   else setOnDragListener(null);
  }
 }
 @Override protected void onSizeChanged(int width,int height,int oldWidth,int oldHeight){
  super.onSizeChanged(width,height,oldWidth,oldHeight);
  int widthDp=Math.round(width/getResources().getDisplayMetrics().density);int next=InnerSurface.is(getContext())?InnerHomeComposition.columns(widthDp):CoverGridPolicy.columns(widthDp);
  if(next!=columns){columns=next;post(()->{drawer.setNumColumns(columns);rebuildFavorites();});}
 }
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();widgetState.registerOnSharedPreferenceChangeListener(widgetChange);
  // Run after the shared cover window attaches and settles its first layout.
  post(this::refreshWidgets);
 }
 @Override protected void onDetachedFromWindow(){
  removeCallbacks(longHome);tracking=false;held=false;swipeActive=false;
  widgetState.unregisterOnSharedPreferenceChangeListener(widgetChange);stopHost();super.onDetachedFromWindow();
 }
 private void refreshWidgets(){
  if(!active||drawering||!isAttachedToWindow())return;
  if(homePage!=0){stopHost();return;}
  if(!InnerSurface.live(getContext())){stopHost();return;}
  List<Integer> ids=CoverGridWidgets.ids(getContext());
  if(ids.equals(attachedIds)&&!ids.isEmpty()){updateNativeMedia();return;}
  stopHost();
  if(ids.isEmpty())return;
  boolean remote=false;for(int id:ids)if(id>0){remote=true;break;}
  if(remote&&manager!=null)try{
   host=new VisibleHost(getContext());
   host.startListening();hostListening=true;
  }catch(RuntimeException failed){if(host!=null)try{host.stopListening();}catch(RuntimeException ignored){}host=null;}
  attachedIds.addAll(ids);
  for(int id:ids)try{mount(id);}
  catch(RuntimeException unavailable){unavailable("Widget unavailable",null);}
  updateNativeMedia();
 }
 void updateNativeMedia(){
  if(active&&!drawering&&nativeMedia!=null)nativeMedia.updateMedia();
 }
 private void mount(int id){
  if(CoverGridPolicy.nativeId(id)){
   FrameLayout holder=widgetHolder(id,CoverGridPolicy.nativeHeight(id));
   GridNativeWidget builtIn=new GridNativeWidget(getContext(),palette,id,false);
   holder.addView(builtIn,0,new FrameLayout.LayoutParams(-1,-1));
   if(id==CoverGridPolicy.NATIVE_CLOCK)nativeClock=builtIn;
   if(id==CoverGridPolicy.NATIVE_MEDIA){nativeMedia=builtIn;nativeMedia.setControlsActive(!editing);}
   return;
  }
  if(host==null){unavailable("Widget unavailable",null);return;}
  AppWidgetProviderInfo info=CoverGridWidgets.info(manager,id);
  if(info==null){unavailable("Widget unavailable",null);return;}
  int minW=CoverGridWidgets.minimumWidth(getContext(),info),minH=CoverGridWidgets.minimumHeight(getContext(),info);
  int size=CoverGridPolicy.widgetHeight(minH,CoverGridWidgets.dp(getContext(),info.minHeight));
  if(size>CoverGridPolicy.MAX_WIDGET_HEIGHT){unavailable("Widget too tall for the cover",null);return;}
  FrameLayout holder=widgetHolder(id,size);
  AppWidgetHostView view=host.createView(getContext(),id,info);
  holder.addView(view,0,new FrameLayout.LayoutParams(-1,-1));
  holder.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
   if(r-l<=0||b-t<=0||r-l==or-ol&&b-t==ob-ot)return;
   int width=CoverGridWidgets.dp(getContext(),r-l),height=CoverGridWidgets.dp(getContext(),b-t);
   View warning=holder.findViewWithTag("widget_width_warning");
   if(width<minW){view.setVisibility(GONE);if(warning==null)unavailable("Widget too wide for the cover",holder);return;}
   if(warning!=null)holder.removeView(warning);
   view.setVisibility(VISIBLE);
   if(!active||drawering||!InnerSurface.live(getContext()))return;
   try{
    android.os.Bundle existing=manager.getAppWidgetOptions(id);
    if(existing.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)!=width||
      existing.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)!=height)
     view.updateAppWidgetSize(CoverGridWidgets.options(width,height),width,height,width,height);
   }catch(RuntimeException ignored){}
  });
 }
 private FrameLayout widgetHolder(int id,int size){
  FrameLayout holder=new FrameLayout(getContext());
  CoverFrost.bind(holder,frost,palette.field,palette.ink,dp(17),dp(1));
  holder.setClipToOutline(true);
  LayoutParams lp=new LayoutParams(-1,dp(size));lp.topMargin=dp(6);widgetCards.addView(holder,lp);
  if(editing){
   TextView handle=text("⠿",19,palette.ink,700);handle.setGravity(Gravity.CENTER);
   handle.setContentDescription("Drag widget to reorder");handle.setTooltipText("Drag widget to reorder");
   handle.setBackground(ripple(CoverGlassContent.tint(palette.field,palette.ink,CoverGlassContent.Role.CONTROL),12));
   FrameLayout.LayoutParams edge=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END|Gravity.TOP);
   holder.addView(handle,edge);
   handle.setOnLongClickListener(v->{v.setHapticFeedbackEnabled(CoverHaptics.enabled(getContext()));return drag(holder,new DragItem(null,id));});
   acceptDrop(holder,new DragItem(null,id));
  }
  return holder;
 }
 private void unavailable(String text,FrameLayout holder){
  TextView hint=text(text,12,palette.dim,540);hint.setGravity(Gravity.CENTER);
  hint.setMinHeight(dp(47));hint.setBackground(ripple(palette.field,15));SliverPress.control(hint,true,v->widgetsSettings.run());
  if(holder==null)widgetCards.addView(hint,new LayoutParams(-1,-2));else{hint.setTag("widget_width_warning");holder.addView(hint,new FrameLayout.LayoutParams(-1,-1));}
 }
 private void stopHost(){
  widgetCards.removeAllViews();attachedIds.clear();nativeMedia=null;nativeClock=null;
  if(host!=null){
   if(hostListening)try{host.stopListening();}catch(RuntimeException ignored){}
   try{host.clearMounted();}catch(RuntimeException ignored){}
  }
  host=null;hostListening=false;
 }
 private static final class VisibleHost extends AppWidgetHost {
  VisibleHost(Context c){super(c,CoverGridPolicy.HOST_ID);}
  @Override protected AppWidgetHostView onCreateView(Context c,int id,AppWidgetProviderInfo info){
   return new AppWidgetHostView(c){
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){
     int a=e.getActionMasked();
     // Reject widget clicks that race the service’s synchronous cover detach.
     if((a==android.view.MotionEvent.ACTION_DOWN||a==android.view.MotionEvent.ACTION_UP||
        a==android.view.MotionEvent.ACTION_POINTER_UP)&&!InnerSurface.live(getContext())){
      android.view.MotionEvent cancel=android.view.MotionEvent.obtain(e);
      cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
      try{super.dispatchTouchEvent(cancel);}finally{cancel.recycle();}
      return true;
     }
     return super.dispatchTouchEvent(e);
    }
   };
  }
  void clearMounted(){clearViews();}
 }
 private LinearLayout column(){LinearLayout box=new LinearLayout(getContext());box.setOrientation(VERTICAL);return box;}
 private int dp(float f){return Math.round(f*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size,int ink,int weight){TextView v=new TextView(getContext());v.setText(s);v.setTextSize(size);v.setTextColor(ink);SliverFonts.apply(v,weight);return v;}
 private GradientDrawable chrome(int fill,int radius){
  GradientDrawable shape=new GradientDrawable();shape.setColor(fill);shape.setCornerRadius(dp(radius));return shape;
 }
 private RippleDrawable ripple(int fill,int radius){
  return new RippleDrawable(ColorStateList.valueOf(SliverTheme.hairline(palette.ink)),chrome(fill,radius),chrome(-1,radius));
 }
}
