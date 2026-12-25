package me.arc.sliver;

import me.arc.sliver.appearance.CoverFrost;
import me.arc.sliver.appearance.DesignEditions;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.appearance.WallpaperHalo;
import me.arc.sliver.calendar.CoverEvent;
import me.arc.sliver.calendar.CoverEventActions;
import me.arc.sliver.calendar.CoverIdleEvent;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.cover.CoverEntranceMotion;
import me.arc.sliver.cover.DirectCoverEnergy;
import me.arc.sliver.cover.DirectOverlayPolicy;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.favorites.CoverAppMatch;
import me.arc.sliver.favorites.CoverAppNames;
import me.arc.sliver.favorites.CoverFavoriteActions;
import me.arc.sliver.favorites.FavoriteGroups;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.icons.FavoriteIcons;
import me.arc.sliver.navigation.CoverCards;
import me.arc.sliver.navigation.CoverDockPolicy;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.CoverSearchMath;
import me.arc.sliver.navigation.ScrubArc;
import me.arc.sliver.navigation.ScrubKeyboard;
import me.arc.sliver.navigation.ScrubLanding;
import me.arc.sliver.navigation.ScrubPreferences;
import me.arc.sliver.navigation.ThumbArc;
import me.arc.sliver.navigation.WidgetViewport;
import me.arc.sliver.notifications.NoticeAnchor;
import me.arc.sliver.nowbar.CoverBottomSlot;
import me.arc.sliver.nowbar.CoverIdleChoice;
import me.arc.sliver.nowbar.PocketListCard;
import me.arc.sliver.nowbar.CoverNowBar;
import me.arc.sliver.nowbar.CoverPlaybackPriority;
import me.arc.sliver.nowbar.WidgetLiveMedia;
import me.arc.sliver.nowbar.WidgetMediaNotice;
import me.arc.sliver.ui.CoverHaptics;
import me.arc.sliver.ui.SheetExitMotion;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPress;
import me.arc.sliver.widget.WidgetStatus;

import android.animation.ValueAnimator;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.text.Collator;
import java.util.*;
import java.util.concurrent.*;

/** A real cover-sized WindowManager view. No widget payload or activity required to scrub. */
final class DirectCoverOverlay extends FrameLayout {
 interface Actions {
  void settings();void samsungCover();void focusLost();void open(Intent intent,String pkg);
  boolean privacy(boolean secure);
  void openNotice(android.service.notification.StatusBarNotification n);
  void openEvent(Intent i);
  default void presentationChanged(){}
 }
 private final Context ctx;
 private final boolean inner;
 private FrameLayout innerPlayerSlot;
 private boolean shownInline;
 private final CoverFrost frost=new CoverFrost(this);
 private final Actions actions;
 private final SharedPreferences prefs;
 private final ScrubPalette palette;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final ArrayList<Entry> apps=new ArrayList<>(),rows=new ArrayList<>();
 private final LinkedHashMap<Character,Integer> starts=new LinkedHashMap<>();
 private final Set<String> pending=new HashSet<>();
 private final android.util.LruCache<String,Drawable> icons=new android.util.LruCache<>(48);
 private SystemIcons iconSource;
 private final ListView list;
 private View drawerTail;
 private final EditText search;
 private final LinearLayout searchChrome;
 private final SliverGlyph clearSearch;
 private boolean resultFrostShown;
 private final TextView status,glance;
 private TextView coverNote,agendaClock;
 private View agendaClockClip;
 private String pinnedMeta;
 private boolean coverSecondaryNotices;
 private View drawerSearch,favoriteHeader;
 private LinearLayout emptyHome,coverDock,coverContent,coverBody;
 private DirectCoverGrid gridHome;
 private static final int DOCK_HEIGHT=44,DOCK_WIDTH=144;
 private String dockSlots;
 private boolean dockModelDrawn,dockHasSearch,dockHasActions;
 private final SharedPreferences.OnSharedPreferenceChangeListener onDockChanged=(p,key)->{
  if(CoverDockPolicy.KEY.equals(key)||CoverDockPolicy.SLOTS.equals(key)||CoverBottomSlot.KEY.equals(key)||CoverBottomSlot.PLAYBACK.equals(key)||
     CoverIdleEvent.KEY.equals(key)||CoverIdleChoice.KEY.equals(key)||WidgetStatus.AGENDA_TITLE.equals(key)||"widget_agenda".equals(key)||
     QuickCapture.NOTES.equals(key)||GlanceSlot.PIN.equals(key))
   post(this::refreshDockSettings);
  if(CoverGridPolicy.ENABLED.equals(key)||CoverGridPolicy.PIN_ORDER.equals(key))post(this::refreshGridMode);
  if(CoverWidget.CLOCK_SKIN.equals(key)||"widget_clock_enabled".equals(key)||DynamicClockDetails.PREF.equals(key)||
     DynamicClockDetails.SOLAR_DOTS.equals(key)||DynamicClockDetails.SOLAR_SPLIT_SIZE.equals(key)||
     "widget_battery_mode".equals(key)||"widget_battery_inline".equals(key)||"widget_battery_details".equals(key))
   post(()->{if(gridHome!=null)gridHome.refreshClock();});
  if(ScrubPreferences.CURVE.equals(key)||ScrubPreferences.HAPTICS.equals(key)||
     ScrubPreferences.EMPHASIS.equals(key)||CoverExtras.LEFT_RAIL.equals(key))
   post(this::refreshScrubStyle);
  if(AppIconSize.KEY.equals(key)||FavoriteIcons.KEY.equals(key)||"direct_cover_favorite_names".equals(key)||"drawer_labels".equals(key))
   post(this::refreshGridAppearance);
  if(GlanceSlot.DIRECT_NOTICES.equals(key))post(this::drawCoverSecondary);
  if(SliverLab.COVER_ARTWORK.equals(key))post(this::refreshPlayerArtwork);
  if(key==null||SliverLab.WIDGET_NOTICES.equals(key)||SmartGlance.LIVE.equals(key)){
   requestNoticeSettingsRefresh();
  }
 };
 private TextView emptyHeading,emptyDetail;
 private static final int A11Y_APPS=0x001ad581,A11Y_FIND=0x001ad582,A11Y_NOTICES=0x001ad583,A11Y_HOME=0x001ad584;
 private FrameLayout agendaPopup;
 private DirectCoverQuickSettings quickSettings;
 private Character scrubPreview,drawerAnchor;
 private boolean drawerFallback;
 private int drawerOffset,drawerLeadPx;
 private static final char LANDING_SPACE=0;
 private static final int PREVIEW_INSET=83;
 private android.view.ViewTreeObserver.OnPreDrawListener anchorVerifier;
 private int drawerPositionGeneration;
 private int leftCameraGap,rightCameraGap,dockBottomPx,mediaBottomPx,mediaLeftPx,mediaRightInset;
 private boolean railOwnsTouch;
 private static final char TOOLS=DirectOverlayPolicy.TOOLS;
 private android.animation.ValueAnimator swipeSpring;
 private TextView agendaTime;
 private View glanceTarget;
 private LinearLayout headerTools;
 private int favoriteHeightPx;
 private final LinearLayout media,groups,actionsRow,playerCard;
 private TextView activityCard,eventTitle,eventTime,eventDetail,eventCalendar,eventJoin,eventMap;
 private LinearLayout eventCard,eventActionsRow,idleExtra;
 private TextView extraTitle,extraDetail,extraDone;
 private PocketListCard pocketCard;
 private boolean pocketExpanded;
 private CoverPocketPixel pocketPixel;
 private int pixelPose,extraMode=CoverIdleChoice.BLANK;
 private String cachedPocketPin,cachedPocketNotes;
 private CoverIdleChoice.Pocket cachedPocket;
 private BatteryDisplay coverIdleBattery;
 private boolean idleBatteryWatching;
 private Boolean idleCharging;
 private ValueAnimator eventSizer;
 private int animatedEventHeight,eventResizeTarget;
 private final BroadcastReceiver idleBatteryChanges=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent i){
   boolean sticky=isInitialStickyBroadcast();
   boolean charging=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0&&
    i.getIntExtra(BatteryManager.EXTRA_STATUS,0)==BatteryManager.BATTERY_STATUS_CHARGING;
   post(()->{
    if(!idleBatteryWatching||!connected||closed||!LabNotifications.unlocked(ctx))return;
    boolean pulse=!sticky&&Boolean.FALSE.equals(idleCharging)&&charging;
    idleCharging=charging;
    if(IdleStackSupport.visible(DirectCoverOverlay.this,prefs)==CoverIdleChoice.BATTERY)coverIdleBattery=WidgetStatus.battery(ctx);
    syncPlayerPlacement();updateDockBounds();
    if(pulse&&bottomCount()==0&&media.isShown()&&eventSizer==null)SliverMotion.charge(media);
   });
  }
 };
 private SliverGlyph eventChevron;
 private boolean eventExpanded;
 private long eventDetailGeneration;
 private CoverInlineEvent inlineEvent;
 private WidgetStatus.NextEvent idleCalendarEvent;
 private List<SliverLiveActivity.Item> bottomActivities=Collections.emptyList();
 private int bottomCard;
 private String selectedBottomKey;
 private List<WidgetLiveMedia.Snapshot> bottomPlayers=Collections.emptyList();
 private boolean mediaPress,mediaDismissing;
 private int mediaAxis;
 private static final CoverNowBar.Dismissed dismissedNowCards=new CoverNowBar.Dismissed();
 private static final CoverNowBar.Dismissed dismissedMediaRuns=new CoverNowBar.Dismissed();
 private float mediaStartX,mediaStartY;
 private final FavoriteGroups folders;
 private CoverSearchTags tags;
 private int page,folder=-1,searchFrom=HOME,searchRow,searchOffset;
 private static final int HOME=0,INBOX=2,DRAWER=3;
 private boolean swiping,gestureReady,connected;
 private final boolean safeStart;
 private float startX,startY;
 private final Rect touchBounds=new Rect();
 private DirectNotificationPopup noticePopup;
 private Entry editing;
 private final Adapter adapter=new Adapter();
 private Rail rail;
 private final boolean labels;
 private boolean left,haptics,emphasis;
 private int curve;
 private boolean closed,searching,searchImeWasVisible,loading=true,appListFailed;
 private final Runnable noticesChanged=this::refreshNotices;
 private final Runnable noticeSettingsChanged=()->{syncNoticeObserver();refreshNoticeRows();updateGlance(true);};
 private void requestNoticeSettingsRefresh(){main.removeCallbacks(noticeSettingsChanged);main.post(noticeSettingsChanged);}
 private boolean noticing;
 private void syncNoticeObserver(){
  boolean wanted=!safeStart&&connected&&!closed&&DirectCoverEnergy.observeNoticeChanges(
   prefs.getBoolean(SliverLab.WIDGET_NOTICES,false),prefs.getBoolean(SmartGlance.LIVE,false));
  if(wanted==noticing)return;
  if(wanted)LabNotifications.observe(noticesChanged);
  else LabNotifications.forget(noticesChanged);
  noticing=wanted;
 }
 private void refreshNoticeRows(){
  if(!connected||closed||safeStart)return;
  if(page==INBOX)render();else adapter.notifyDataSetChanged();
  if(gridShowing())gridHome.refreshNotices();
  drawCoverSecondary();
 }
 private void refreshNotices(){
  if(!connected||closed)return;
  try{
   if(page==INBOX)render();
   else if(prefs.getBoolean(SliverLab.WIDGET_NOTICES,false))adapter.notifyDataSetChanged();
   if(gridShowing())gridHome.refreshNotices();
   if(showAgendaNotices())drawCoverSecondary();
   if(DirectCoverEnergy.glanceForNotification(prefs.getBoolean(SmartGlance.LIVE,false))&&!main.hasCallbacks(refreshLiveCards))
    main.postDelayed(refreshLiveCards,230);
  }
  catch(RuntimeException ignored){}
 }

 private Character active;
 private final class Entry{
  final String title,key;
  final ComponentName component;
  final ResolveInfo info;
  final char group;
  final CoverAppMatch match;
  Entry(String title,char group,ComponentName component,ResolveInfo info){
   this.title=title;this.group=group;this.component=component;this.info=info;key=component==null?"":component.flattenToString();
   match=new CoverAppMatch(title);
  }
 }
 DirectCoverOverlay(Context context,Actions a,boolean safeStart){
  super(context);this.safeStart=safeStart;ctx=context;inner=InnerSurface.is(context);actions=a;prefs=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  left=prefs.getBoolean(CoverExtras.LEFT_RAIL,false);labels=prefs.getBoolean("drawer_labels",true);
  haptics=prefs.getBoolean(ScrubPreferences.HAPTICS,true);emphasis=prefs.getBoolean(ScrubPreferences.EMPHASIS,true);
  curve=ScrubPreferences.clampCurve(prefs.getInt(ScrubPreferences.CURVE,ScrubPreferences.DEFAULT_CURVE));
  tags=new CoverSearchTags(ctx);folders=FavoriteGroups.read(prefs);
  int surface=SliverTheme.surface(prefs.getInt(SliverTheme.SURFACE_KEY,0));
  palette=ScrubPalette.resolve(surface,prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),
   prefs.getInt(SliverTheme.COVER_KEY,0),prefs.getInt(SliverTheme.OPACITY_KEY,100),true);
  setBackgroundColor(palette.base);
  if(!safeStart){
   reloadWallpaper();
   try{addHalo(surface);}catch(RuntimeException unavailable){}
  }
  setFocusableInTouchMode(true);setAccessibilityPaneTitle(inner?"Sliver Home":"Sliver Direct Cover");
  setClipToPadding(false);
  dockBottomPx=0;mediaBottomPx=dp(CoverNowBar.BOTTOM_DP);mediaLeftPx=dp(CoverNowBar.LEFT_DP);setPadding(dp(32),dp(18),dp(26),dp(3));
  if(Build.VERSION.SDK_INT>=30)setOnApplyWindowInsetsListener((v,w)->{
   Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   Insets ime=w.getInsets(WindowInsets.Type.ime());
   if(searching){
    if(w.isVisible(WindowInsets.Type.ime()))searchImeWasVisible=true;
    else if(searchImeWasVisible){
     searchImeWasVisible=false;
     post(()->{if(searching&&connected&&!closed&&!searchImeWasVisible)toggleSearch(false);});
    }
   }
   Insets bars=w.getInsets(WindowInsets.Type.systemBars());
   DisplayCutout cutout=w.getDisplayCutout();
   int leftBottom=0,rightBottom=0,dockCamera=0,mediaCamera=0;
   int dockLeft=i.left+dp(32),dockRight=dockLeft+dp(DOCK_WIDTH);
   int windowWidth=v.getWidth()>0?v.getWidth():getResources().getDisplayMetrics().widthPixels;
   int windowHeight=v.getHeight()>0?v.getHeight():getResources().getDisplayMetrics().heightPixels;
   mediaLeftPx=i.left+dp(CoverNowBar.LEFT_DP);mediaRightInset=i.right+dp(12);
   int mediaRight=mediaLeftPx+CoverNowBar.width(windowWidth,mediaLeftPx,mediaRightInset,dp(inner?InnerHomeComposition.nowWidth(getResources().getConfiguration().screenWidthDp):CoverNowBar.WIDTH_DP));
   if(cutout!=null&&cutout.getSafeInsetBottom()>0){
    int width=Math.max(v.getWidth(),getResources().getDisplayMetrics().widthPixels);
    for(Rect bound:cutout.getBoundingRects()){
     if(bound.bottom<=getResources().getDisplayMetrics().heightPixels/2)continue;
     mediaCamera=Math.max(mediaCamera,CoverNowBar.cutoutBottom(windowHeight,mediaLeftPx,mediaRight,
      bound.left,bound.right,bound.top,bound.bottom,dp(3)));
     if(CoverDockPolicy.overlaps(dockLeft,dockRight,bound.left,bound.right))
      dockCamera=Math.max(dockCamera,cutout.getSafeInsetBottom());
     if(DirectOverlayPolicy.cutoutTouchesLeft(bound.left,width))leftBottom=Math.max(leftBottom,cutout.getSafeInsetBottom());
     if(bound.right>width*.46f)rightBottom=Math.max(rightBottom,cutout.getSafeInsetBottom());
    }
   }
   int bottom=Math.max(ime.bottom,Math.max(leftBottom,Math.max(dp(3),bars.bottom-dp(7))));
   int widthDp=screenDp(windowWidth),gutter=inner?InnerHomeComposition.gutter(widthDp):32;
   int padTop=i.top+dp(inner?InnerHomeComposition.topSpace(widthDp):18);
   v.setPadding(i.left+dp(gutter),padTop,i.right+dp(inner?gutter:26),bottom);
   // Keep the rest of the interface inset normally. Only the Favorites lane can
   // extend down into the part of the cover that has no camera or system controls.
   Insets nav=w.getInsets(WindowInsets.Type.mandatorySystemGestures()|WindowInsets.Type.tappableElement());
   dockBottomPx=CoverDockPolicy.bottom(0,nav.bottom,0,dockCamera,ime.bottom);
   mediaBottomPx=CoverDockPolicy.bottom(dp(CoverNowBar.BOTTOM_DP),nav.bottom,0,mediaCamera,ime.bottom);
   updateDockBounds();
   if(drawerSearch!=null)updateDrawerSearch();
   leftCameraGap=Math.max(0,leftBottom-bottom);
   rightCameraGap=Math.max(0,rightBottom-bottom);
   retainGridInset();
   if(rail!=null){layoutRail();rail.invalidate();}
   if(noticePopup!=null)layoutNotices(noticePopup);
   return w;
  });
  LinearLayout content=new LinearLayout(ctx);coverContent=content;content.setOrientation(1);
  addView(content,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout header=new LinearLayout(ctx);header.setOrientation(1);
  favoriteHeader=header;content.addView(header,new LinearLayout.LayoutParams(-1,-2));
  View clock=safeStart?null:clock(surface);
  if(clock!=null)header.addView(clock,new LinearLayout.LayoutParams(-1,-2));
  if(clock==null){
   View top=new View(ctx);header.addView(top,new LinearLayout.LayoutParams(-1,dp(33)));
   coverActionsTarget(top);top.setOnClickListener(v->showAgenda());
  }else{
   coverActionsTarget(clock);clock.setOnClickListener(v->showAgenda());
   for(int id:new int[]{R.id.widget_clock,R.id.widget_date,R.id.widget_day_top,R.id.widget_day_bottom}){
    View part=clock.findViewById(id);if(part!=null){coverActionsTarget(part);part.setOnClickListener(v->showAgenda());}
   }
  }
  TextView stock=clock==null?null:clock.findViewById(R.id.widget_agenda_title);
  if(stock!=null&&glanceTarget!=null){
   glance=stock;agendaTime=clock.findViewById(R.id.widget_agenda_time);
   glance.setTextColor(palette.ink);
   // The empty right-hand toolbar no longer needs width. Let the event use its space.
   glance.setMaxWidth(dp(86));
   if(agendaTime!=null){agendaTime.setTextColor(palette.ink);agendaTime.setMaxWidth(dp(108));}
   coverActionsTarget(glanceTarget);
   // The widget’s toolbar is above Agenda for its controls. On Direct Cover,
   // give the event that upper slot and keep the secondary note beneath it.
   if(glanceTarget.getParent() instanceof LinearLayout&&((LinearLayout)glanceTarget.getParent()).getOrientation()==LinearLayout.VERTICAL){
    LinearLayout right=(LinearLayout)glanceTarget.getParent();
    ViewGroup.LayoutParams eventSize=glanceTarget.getLayoutParams();
    right.removeView(glanceTarget);right.addView(glanceTarget,0,eventSize);
    installCoverNote(right,1);
    View splitTop=clock.findViewById(R.id.widget_day_top_text);
    View time=splitTop instanceof TextView?splitTop:clock.findViewById(R.id.widget_clock);
    agendaClockClip=splitTop instanceof TextView?clock.findViewById(R.id.widget_day_top):null;
    if(time instanceof TextView){
     agendaClock=(TextView)time;
     clock.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.post(this::levelAgenda));
     glance.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.post(this::levelAgenda));
    }
   }else installCoverNote(header,-1);
  }else{
   glance=text("",11,palette.ink);glance.setMaxLines(1);glance.setEllipsize(TextUtils.TruncateAt.END);
   glance.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);glance.setMinHeight(dp(28));
   glanceTarget=glance;header.addView(glance);coverActionsTarget(glanceTarget);installCoverNote(header,-1);
  }
  glanceTarget.setVisibility(GONE);
  media=new LinearLayout(ctx);media.setGravity(Gravity.CENTER_VERTICAL);media.setVisibility(GONE);media.setAccessibilityPaneTitle("Now Playing");
  groups=new LinearLayout(ctx);groups.setGravity(Gravity.CENTER_VERTICAL);groups.setVisibility(GONE);header.addView(groups);
  if(inner){innerPlayerSlot=new FrameLayout(ctx);innerPlayerSlot.setVisibility(GONE);innerPlayerSlot.setClipChildren(false);LinearLayout.LayoutParams slot=new LinearLayout.LayoutParams(-1,-2);slot.topMargin=dp(14);header.addView(innerPlayerSlot,slot);}
  actionsRow=new LinearLayout(ctx);actionsRow.setGravity(Gravity.CENTER_VERTICAL);actionsRow.setVisibility(GONE);content.addView(actionsRow);

  search=new EditText(ctx);search.setHint("Search apps");search.setSingleLine(true);
  search.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  search.setTextColor(palette.ink);search.setHintTextColor(palette.dim);search.setTextSize(16);SliverFonts.apply(search,400);
  search.setPadding(dp(6),0,dp(5),0);search.setBackgroundColor(Color.TRANSPARENT);
  search.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  searchChrome=new LinearLayout(ctx);searchChrome.setGravity(Gravity.CENTER_VERTICAL);
  searchChrome.setPadding(dp(6),0,dp(3),0);
  SliverGlyph searchMark=new SliverGlyph(ctx,SliverGlyph.SEARCH,palette.dim);
  searchMark.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  searchChrome.addView(searchMark,new LinearLayout.LayoutParams(dp(34),dp(38)));
  searchChrome.addView(search,new LinearLayout.LayoutParams(0,-1,1));
  clearSearch=new SliverGlyph(ctx,SliverGlyph.CLOSE,palette.dim);
  clearSearch.action("Clear search",()->search.setText(""));
  clearSearch.setVisibility(INVISIBLE);
  searchChrome.addView(clearSearch,new LinearLayout.LayoutParams(dp(48),-1));
  LinearLayout.LayoutParams searchSize=new LinearLayout.LayoutParams(-1,dp(48));searchSize.bottomMargin=dp(7);
  searchChrome.setVisibility(GONE);content.addView(searchChrome,searchSize);
  status=text("",13,palette.dim);status.setVisibility(GONE);
  status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);

  content.addView(status,new LinearLayout.LayoutParams(-1,-2));
  emptyHome=new LinearLayout(ctx);emptyHome.setOrientation(1);emptyHome.setVisibility(GONE);
  emptyHome.setPadding(dp(4),dp(12),dp(37),dp(1));
  emptyHeading=text("",19,palette.ink);emptyHeading.setAccessibilityHeading(true);
  emptyHome.addView(emptyHeading,new LinearLayout.LayoutParams(-1,-2));
  emptyDetail=text("",13,palette.dim);emptyDetail.setPadding(0,dp(4),0,dp(7));
  emptyHome.addView(emptyDetail,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout emptyActions=new LinearLayout(ctx);emptyActions.setOrientation(1);
  TextView choose=pill("Choose Favorites","Choose apps to pin on the cover",this::chooseFavorites);
  TextView browse=pill("Browse apps","Open the alphabetical app list",this::browseApps);
  choose.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);browse.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  emptyActions.addView(choose,new LinearLayout.LayoutParams(-1,dp(46)));
  LinearLayout.LayoutParams below=new LinearLayout.LayoutParams(-1,dp(46));below.topMargin=dp(5);
  emptyActions.addView(browse,below);
  emptyHome.addView(emptyActions,new LinearLayout.LayoutParams(-1,-2));
  content.addView(emptyHome,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout body=new LinearLayout(ctx);coverBody=body;content.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  list=new ListView(ctx);list.setDivider(null);list.setClipToPadding(true);
  list.setSelector(roundedListSelector());
  Space anchorSpace=new Space(ctx);anchorSpace.setLayoutParams(new AbsListView.LayoutParams(-1,0));
  list.addFooterView(anchorSpace,null,false);drawerTail=anchorSpace;
  list.setPadding(left?dp(21):0,0,left?0:dp(20),0);list.setVerticalScrollBarEnabled(false);
  if(prefs.getBoolean(CoverCards.GENTLE_FLING,false))list.setFriction(ViewConfiguration.getScrollFriction()*1.85f);
  list.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->list.post(this::updateFavoriteHeight));
  list.setAdapter(adapter);list.setOnItemClickListener((p,v,n,id)->{
   if(n>=rows.size())return;Entry e=rows.get(n);
   if(e.component!=null)go(e);
   else if(e.group==TOOLS&&e.title.equals("Sliver Settings"))actions.settings();
  });
  list.setOnItemLongClickListener((p,v,n,id)->{
   if(n>=rows.size()||page==INBOX)return false;
   Entry e=rows.get(n);if(e.component==null)return false;
   p.setHapticFeedbackEnabled(CoverHaptics.enabled(ctx));showActions(e);return true;
  });
  list.setOnScrollListener(new AbsListView.OnScrollListener(){
   public void onScrollStateChanged(AbsListView view,int state){
    if(state==SCROLL_STATE_TOUCH_SCROLL&&page==DRAWER&&rail!=null&&!rail.dragging){
     drawerAnchor=null;++drawerPositionGeneration;stopAnchorVerifier();
    }
   }
   public void onScroll(AbsListView view,int first,int visible,int count){
    if(searching||page!=DRAWER||rail==null||rail.dragging||scrubPreview!=null||drawerAnchor!=null||first>=rows.size())return;
    int at=first;
    if(rows.get(at).group==LANDING_SPACE&&at+1<rows.size())at++;
    char section=rows.get(at).group;
    for(Map.Entry<Character,Integer> entry:starts.entrySet()){
     if(entry.getValue()<=first)section=entry.getKey();else break;
    }
    if(active==null||active!=section){active=section;rail.invalidate();}
   }
  });
  body.addView(list,new LinearLayout.LayoutParams(-1,-1));
  coverDock=new LinearLayout(ctx);coverDock.setOrientation(LinearLayout.HORIZONTAL);
  coverDock.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  coverDock.setGravity(Gravity.LEFT|Gravity.BOTTOM);coverDock.setPadding(dp(1),0,0,0);
  coverDock.setAccessibilityPaneTitle("Cover shortcuts");coverDock.setVisibility(GONE);
  FrameLayout.LayoutParams mediaPosition=new FrameLayout.LayoutParams(dp(inner?InnerHomeComposition.nowWidth(getResources().getConfiguration().screenWidthDp):CoverNowBar.WIDTH_DP),
   dp(CoverNowBar.HEIGHT_DP),Gravity.BOTTOM|Gravity.LEFT);
  addView(media,mediaPosition);
  media.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
    super.onInitializeAccessibilityNodeInfo(host,info);
    if(bottomCount()>0)info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS);
    if(bottomCount()>1){
     info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
     info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
   }
   @Override public boolean performAccessibilityAction(View host,int action,Bundle args){
    if(action==1048576&&bottomCount()>0){dismissBottomCard(1);return true;}
    if(bottomCount()>1&&(action==4096||action==8192)){stepBottomCard(action==4096?1:-1);return true;}
    return super.performAccessibilityAction(host,action,args);
   }
  });
  playerCard=new LinearLayout(ctx);playerCard.setOrientation(LinearLayout.VERTICAL);
  media.addView(playerCard,new LinearLayout.LayoutParams(-1,-2));
  rebuildDock();
  LinearLayout.LayoutParams dockPosition=new LinearLayout.LayoutParams(dp(DOCK_WIDTH),dp(DOCK_HEIGHT));
  dockPosition.gravity=Gravity.LEFT;content.addView(coverDock,dockPosition);
  rail=new Rail();
  addView(rail,new FrameLayout.LayoutParams(dp(164),-1,Gravity.TOP|(left?Gravity.LEFT:Gravity.RIGHT)));
  layoutRail();
  addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)layoutRail();if(inner){syncInnerComposition();syncPlayerPlacement();}});
  SliverGlyph magnify=new SliverGlyph(ctx,SliverGlyph.SEARCH,palette.ink);
  magnify.circle(palette.field,0x16ffffff);magnify.action("Search apps",()->toggleSearch(true));
  drawerSearch=magnify;
  FrameLayout.LayoutParams find=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|(left?Gravity.LEFT:Gravity.RIGHT));
  find.bottomMargin=dp(6);find.leftMargin=left?dp(39):0;find.rightMargin=left?0:dp(39);
  addView(drawerSearch,find);drawerSearch.setVisibility(GONE);
  installAccessibilityActions();

  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){
    clearSearch.setVisibility(s.length()>0?VISIBLE:INVISIBLE);
    if(searching)render();
   }
   public void afterTextChanged(Editable e){}
  });
  search.setOnEditorActionListener((v,id,event)->{
   if(id!=EditorInfo.IME_ACTION_SEARCH)return false;
   if(!search.getText().toString().trim().isEmpty()&&rows.size()==1&&rows.get(0).component!=null)go(rows.get(0));
   else hideKeys();return true;
  });
  requestFocus();
  List<DirectCoverCatalog.App> raw=DirectCoverCatalog.ready();
  List<DirectCoverCatalog.App> known=allCoverApps()?raw:DirectCoverCatalog.coverReady();
  if(known!=null){apps.addAll(entries(known,false));loading=false;}
  else if(raw!=null)apps.addAll(entries(raw,true));
  render();if(known==null||!allCoverApps())worker.submit(this::load);rebuildGroups();

 }
 private void chooseFavorites(){actions.open(panelIntent(WidgetSettings.class)
  .putExtra(WidgetSettings.PICK_FAVORITES,true).putExtra(WidgetSettings.FROM_COVER,!inner),null);}
 private void browseApps(){if(!loading||!apps.isEmpty())showPage(DRAWER);}
 private void refreshGridMode(){if(connected&&!closed){render();updateMedia();updateGlance(true);}}
 private void refreshGridAppearance(){if(gridShowing())gridHome.refreshAppearance();}
 private boolean gridShowing(){return gridHome!=null&&gridHome.getVisibility()==VISIBLE;}
 private void syncGrid(){
  boolean show=!safeStart&&!closed&&page==HOME&&!searching&&folder<0&&prefs.getBoolean(CoverGridPolicy.ENABLED,false);
  if(show&&gridHome==null){
   gridHome=new DirectCoverGrid(ctx,palette,this::loadGridIcon,item->{
    Entry e=gridEntry(item.key);if(e!=null)go(e);
   },item->{
    Entry e=gridEntry(item.key);if(e!=null)showActions(e);
   },this::addGridFavorite,item->{
    if(gridShowing()&&LabNotifications.unlocked(ctx)&&LabNotifications.granted(ctx)&&WidgetNoticeIndex.count(item.pkg)>0)showNotices(item.pkg);
   },()->toggleSearch(true),()->showNotices(null),this::showGridHomeMenu,this::openGridWidgetPicker,actions::settings,this::retryCoverApps,this::updateGridBottomSlot);
   gridHome.useFrost(frost);gridHome.setVisibility(GONE);
   addView(gridHome,indexOfChild(inlinePlayer()?rail:media),new FrameLayout.LayoutParams(-1,-1));
   View finder=gridHome.finder();
   addView(finder,indexOfChild(inlinePlayer()?rail:media),new FrameLayout.LayoutParams(dp(inner?InnerHomeComposition.nowWidth(getResources().getConfiguration().screenWidthDp):CoverNowBar.WIDTH_DP),-2,Gravity.LEFT|Gravity.BOTTOM));
   finder.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(b-t!=ob-ot)retainGridInset();});
   retainGridInset();
   if(quickSettings!=null)quickSettings.bringToFront();
  }
  if(gridHome!=null)gridHome.setHomeVisible(show);
  coverContent.setVisibility(show?GONE:VISIBLE);
  updateGridBottomSlot();
  if(!show)return;
  rail.setVisibility(GONE);drawerSearch.setVisibility(GONE);
  List<DirectCoverGrid.Item> favorites=new ArrayList<>(),all=new ArrayList<>();
  for(Entry e:rows)if(e.component!=null)favorites.add(new DirectCoverGrid.Item(e.key,e.title,e.component.getPackageName()));
  for(Entry e:apps)if(!hiddenFromDrawer(e.component.getPackageName()))all.add(new DirectCoverGrid.Item(e.key,e.title,e.component.getPackageName()));
  gridHome.setApps(favorites,all,loading,appListFailed);
 }
 private void updateGridBottomSlot(){
  if(!closed)updateCoverDock();
 }
 private void retainGridInset(){
  if(gridHome==null)return;
  int cameraGap=Math.max(leftCameraGap,rightCameraGap);
  int reserve=gridShowing()&&media.getVisibility()==VISIBLE?
   CoverNowBar.contentReserve(mediaBottomPx,nowBarHeight(),dp(CoverNowBar.GAP_DP),getPaddingBottom()):0;
  View finder=gridHome.finder();
  int finderReserve=0;
  if(finder.getVisibility()==VISIBLE){
   FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)finder.getLayoutParams();
   int width=CoverNowBar.width(getWidth(),mediaLeftPx,mediaRightInset,dp(inner?InnerHomeComposition.nowWidth(getResources().getConfiguration().screenWidthDp):CoverNowBar.WIDTH_DP));
   int left=mediaLeftPx-getPaddingLeft(),bottom=mediaBottomPx-getPaddingBottom();
   if(lp.width!=width||lp.leftMargin!=left||lp.bottomMargin!=bottom){
    lp.width=width;lp.leftMargin=left;lp.bottomMargin=bottom;finder.setLayoutParams(lp);
   }
   int measured=finder.getHeight();
   finderReserve=CoverNowBar.contentReserve(mediaBottomPx,measured>0?measured:dp(CoverNowBar.HEIGHT_DP),dp(CoverNowBar.GAP_DP),getPaddingBottom());
  }
  gridHome.safeBottom(Math.max(cameraGap,Math.max(reserve,finderReserve)));
 }
 private Entry gridEntry(String key){for(Entry e:apps)if(key.equals(e.key))return e;return null;}
 private void addGridFavorite(DirectCoverGrid.Item item){
  Entry e=gridEntry(item.key);if(e==null||closed||!connected||!surfaceAvailable())return;
  ArrayList<String> keys=CoverFavoriteActions.read(prefs.getString("pins",""));
  int change=CoverFavoriteActions.action(keys,e.key);
  if(change!=CoverFavoriteActions.PIN&&change!=CoverFavoriteActions.RESTORE)return;
  if(!CoverFavoriteActions.apply(keys,e.key,change))return;
  prefs.edit().putString("pins",String.join("\n",keys)).apply();
  render();CoverWidget.refreshAll(ctx);
  if(gridShowing()){gridHome.message(item.title+" added to Favorites");CoverHaptics.confirm(gridHome);}
 }
 private void openGridWidgetPicker(){
  if(!closed&&connected&&surfaceAvailable())
   actions.open(panelIntent(CoverGridWidgetSettings.class).putExtra(CoverGridWidgetSettings.EXTRA_ADD,true),null);
 }
 private void showGridHomeMenu(){
  if(!gridShowing()||quickSettings!=null||noticePopup!=null||agendaPopup!=null||!connected||closed||!surfaceAvailable())return;
  DirectCoverQuickSettings menu=new DirectCoverQuickSettings(ctx,palette,"Grid Home",null,null,null,()->dismissQuick(null));
  quickSettings=menu;launcherAccessibility(false);
  LinearLayout edit=menu.group();
  menu.item(edit,SliverGlyph.WRITE,"Edit Home",()->dismissQuick(()->{if(gridShowing())gridHome.enterEdit();}));
  menu.item(edit,SliverGlyph.APPS,"Add widgets",()->dismissQuick(this::openGridWidgetPicker));
  menu.item(edit,SliverGlyph.WALLPAPER,"Wallpaper",()->dismissQuick(()->openPanel(DirectCoverWallpaperSettings.class)));
  LinearLayout tools=menu.group();
  menu.item(tools,SliverGlyph.APPS,"All apps",()->dismissQuick(()->{if(gridShowing())gridHome.openApps();}));
  menu.item(tools,SliverGlyph.SETTINGS,"Sliver Settings",()->dismissQuick(actions::settings));
  attachAppMenu(menu);
 }
 private void loadGridIcon(DirectCoverGrid.Item item,ImageView image,int size){
  String key=item.key+":"+size;
  Drawable cached=icons.get(key);if(cached!=null){setIcon(image,cached);return;}
  Entry e=gridEntry(item.key);if(e==null||closed)return;
  java.lang.ref.WeakReference<ImageView> target=new java.lang.ref.WeakReference<>(image);
  worker.submit(()->{
   Drawable result=coverIcon(e,size);
   main.post(()->{
    if(result==null||closed)return;
    icons.put(key,result);
    ImageView v=target.get();if(v!=null&&item.key.equals(v.getTag()))setIcon(v,result);
   });
  });
 }
 private void launcherAccessibility(boolean visible){
  for(int i=0;i<getChildCount();i++){
   View child=getChildAt(i);
   if(child==agendaPopup||child==noticePopup||child==quickSettings)continue;
   child.setImportantForAccessibility(visible?IMPORTANT_FOR_ACCESSIBILITY_AUTO:IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  }
 }
 private void installAccessibilityActions(){
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  setAccessibilityDelegate(new View.AccessibilityDelegate(){
   @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
    super.onInitializeAccessibilityNodeInfo(host,info);
    if(noticePopup!=null||agendaPopup!=null||quickSettings!=null)return;
    if(searching||page!=HOME||folder>=0)add(info,A11Y_HOME,"Back to Favorites");
    if(!searching){
     if(page!=DRAWER)add(info,A11Y_APPS,"Browse apps");
     add(info,A11Y_FIND,"Search apps");add(info,A11Y_NOTICES,"Open notifications");
    }
   }
   private void add(android.view.accessibility.AccessibilityNodeInfo info,int id,String label){
    info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(id,label));
   }
   @Override public boolean performAccessibilityAction(View host,int id,Bundle arguments){
    if(noticePopup==null&&agendaPopup==null&&quickSettings==null&&connected&&!closed){
     if(id==A11Y_HOME){showPage(HOME);return true;}
     if(id==A11Y_APPS){if(gridShowing())gridHome.openApps();else browseApps();return true;}
     if(id==A11Y_FIND){toggleSearch(true);return true;}
     if(id==A11Y_NOTICES){showNotices(null);return true;}
    }
    return super.performAccessibilityAction(host,id,arguments);
   }
  });
 }
 private boolean isFavoriteRow(int position){
  if(!starts.containsKey('*')||position<0)return false;
  for(Map.Entry<Character,Integer> section:starts.entrySet()){
   if(section.getKey()!='*')return position<section.getValue();
  }
  return true;
 }
 private int favoriteCount(){
  if(!starts.containsKey('*')||folder>=0||searching||page!=HOME)return 0;
  for(Map.Entry<Character,Integer> start:starts.entrySet())if(start.getKey()!='*')return start.getValue();
  return rows.size();
 }
 private Drawable roundedListSelector(){
  StateListDrawable states=new StateListDrawable();
  int ink=palette.ink&0xffffff;
  states.addState(new int[]{android.R.attr.state_pressed},rowHighlight(ink|0x24000000));
  states.addState(new int[]{android.R.attr.state_selected,android.R.attr.state_focused},rowHighlight(ink|0x1c000000));
  states.addState(new int[0],new ColorDrawable(Color.TRANSPARENT));
  return states;
 }
 private Drawable rowHighlight(int color){
  GradientDrawable face=new GradientDrawable();face.setColor(color);face.setCornerRadius(dp(15));
  // Inset only the paint, not the row's hit target or its measured height.
  return new InsetDrawable(face,dp(1),dp(2),dp(3),dp(2)){
   @Override public boolean getPadding(Rect padding){padding.setEmpty();return false;}
  };
 }
 private void addDockIcon(int glyph,String label,Runnable run){
  SliverGlyph icon=new SliverGlyph(ctx,glyph,palette.ink);
  int fill=SliverTheme.mix(palette.base,palette.field,38);
  icon.circle((fill&0x00ffffff)|0x9f000000,0x1affffff);icon.action(label,run);
  icon.setOnLongClickListener(v->{v.setHapticFeedbackEnabled(CoverHaptics.enabled(ctx));openPanel(CoverShortcutsSettings.class);return true;});
  LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(dp(44),dp(44));
  if(coverDock.getChildCount()>0)cell.leftMargin=dp(5);
  coverDock.addView(icon,cell);
 }
 private int bottomMode(){
  return CoverBottomSlot.mode(prefs.getInt(CoverBottomSlot.KEY,-1),prefs.getBoolean(SliverLab.WIDGET_MEDIA,false),
   prefs.getBoolean(CoverDockPolicy.KEY,CoverDockPolicy.DEFAULT));
 }
 private boolean dockEnabled(){return bottomMode()==CoverBottomSlot.SHORTCUTS;}
 private boolean dockSurface(){return !gridShowing()&&CoverDockPolicy.launcherSurface(page==HOME,page==DRAWER,searching);}
 private void refreshScrubStyle(){
  if(closed||!connected||rail==null)return;
  boolean newLeft=prefs.getBoolean(CoverExtras.LEFT_RAIL,false);
  curve=ScrubPreferences.clampCurve(prefs.getInt(ScrubPreferences.CURVE,ScrubPreferences.DEFAULT_CURVE));
  haptics=prefs.getBoolean(ScrubPreferences.HAPTICS,true);
  emphasis=prefs.getBoolean(ScrubPreferences.EMPHASIS,true);
  if(newLeft!=left){
   left=newLeft;
   if(!rail.dragging)rail.useSide(left);
   updateCoverDock();
   if(!rail.dragging)refreshAfterAppEdit();
  }
  rail.invalidate();
 }
 private void refreshDockSettings(){
  if(connected&&!closed){updateFavoriteHeight();updateMedia();updateGlance(true);}
 }
 private void rebuildDock(){
  String stored=prefs.getString(CoverDockPolicy.SLOTS,null);
  if(dockModelDrawn&&java.util.Objects.equals(dockSlots,stored))return;
  dockModelDrawn=true;dockSlots=stored;dockHasSearch=false;dockHasActions=false;coverDock.removeAllViews();
  for(CoverDockPolicy.Shortcut shortcut:CoverDockPolicy.read(stored)){
   Runnable action;
   switch(shortcut){
    case SEARCH:dockHasSearch=true;action=()->toggleSearch(true);break;
    case NOTIFICATIONS:action=()->showNotices(null);break;
    case APPS:action=this::browseApps;break;
    case FAVORITES:action=()->showPage(HOME);break;
    case AGENDA:action=this::showAgenda;break;
    case NOTE:action=()->openPanel(QuickCapture.class);break;
    case WALLPAPER:action=()->openPanel(DirectCoverWallpaperSettings.class);break;
    case SETTINGS:action=actions::settings;break;
    default:
     Space empty=new Space(ctx);
     LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(dp(44),dp(44));
     if(coverDock.getChildCount()>0)space.leftMargin=dp(5);
     coverDock.addView(empty,space);continue;
   }
   dockHasActions=true;
   addDockIcon(CoverShortcutsSettings.glyph(shortcut),CoverShortcutsSettings.label(shortcut),action);
  }
 }
 private void updateDrawerSearch(){
  boolean hasDock=coverDock.getVisibility()==VISIBLE;
  boolean searchInDock=hasDock&&dockHasSearch;
  FrameLayout.LayoutParams searchFrame=(FrameLayout.LayoutParams)drawerSearch.getLayoutParams();
  int bottom=dp(6)+(left&&hasDock?Math.max(0,dp(DOCK_HEIGHT)+dockBottomPx-getPaddingBottom()):0);
  if(searchFrame.bottomMargin!=bottom){searchFrame.bottomMargin=bottom;drawerSearch.setLayoutParams(searchFrame);}
  drawerSearch.setVisibility(!searchInDock&&!searching&&page==DRAWER&&scrubPreview==null&&!rail.dragging?VISIBLE:GONE);
 }
 private boolean updateCoverDock(){
  rebuildDock();
  int screenWidth=getWidth()-getPaddingLeft()-getPaddingRight();
  boolean show=dockHasActions&&CoverDockPolicy.show(dockEnabled(),dockSurface(),
   Math.max(screenWidth,coverContent.getWidth()),dp(DOCK_WIDTH));
  int visibility=show?VISIBLE:GONE;
  boolean changed=coverDock.getVisibility()!=visibility;
  if(changed){coverDock.setVisibility(visibility);rail.invalidate();}
  syncPlayerPlacement();
  updateDrawerSearch();
  return updateDockBounds()||changed;
 }
 private boolean updateDockBounds(){
  if(coverContent==null||coverDock==null)return false;
  FrameLayout.LayoutParams frame=(FrameLayout.LayoutParams)coverContent.getLayoutParams();
  boolean dock=coverDock.getVisibility()==VISIBLE;
  boolean player=media!=null&&media.getVisibility()==VISIBLE&&!inlinePlayer();
  if(player){
   FrameLayout.LayoutParams mediaFrame=(FrameLayout.LayoutParams)media.getLayoutParams();
   int size=CoverNowBar.width(getWidth(),mediaLeftPx,mediaRightInset,dp(inner?InnerHomeComposition.nowWidth(getResources().getConfiguration().screenWidthDp):CoverNowBar.WIDTH_DP));
   int left=mediaLeftPx-getPaddingLeft(),bottom=mediaBottomPx-getPaddingBottom();
   int height=animatedEventHeight>0?animatedEventHeight:nowBarHeight();
   if(mediaFrame.bottomMargin!=bottom||mediaFrame.leftMargin!=left||mediaFrame.width!=size||mediaFrame.height!=height){
    mediaFrame.bottomMargin=bottom;mediaFrame.leftMargin=left;mediaFrame.width=size;mediaFrame.height=height;media.setLayoutParams(mediaFrame);
   }
  }
  int bottomMargin=dock?dockBottomPx-getPaddingBottom():player?
   CoverNowBar.contentReserve(mediaBottomPx,nowBarHeight(),dp(CoverNowBar.GAP_DP),getPaddingBottom()):0;
  retainGridInset();
  if(frame.bottomMargin==bottomMargin)return false;
  frame.bottomMargin=bottomMargin;coverContent.setLayoutParams(frame);return true;
 }
 private void updateFavoriteHeight(){
  if(closed)return;
  if(updateCoverDock())return; // Layout resizes the weighted list; fit rows using its next measured height.
  int count=favoriteCount();
  boolean compact=prefs.getBoolean("compact_rows",false);
  int stock=dp(inner?InnerHomeComposition.favoriteRow(compact):compact?WidgetViewport.COMPACT_ROW:WidgetViewport.STANDARD_ROW);
  int viewport=list.getHeight()-list.getPaddingTop()-list.getPaddingBottom();
  int min=dp(inner?48:WidgetViewport.COMPACT_ROW);
  if(coverDock.getVisibility()==VISIBLE||media.getVisibility()==VISIBLE)min=CoverDockPolicy.fitMinimum(viewport,count,min,dp(inner?48:32));
  int next=DirectOverlayPolicy.fitLeftFavorites(viewport,count,min,stock,dp(8));
  if(next!=favoriteHeightPx){favoriteHeightPx=next;if(count>0)adapter.notifyDataSetChanged();}
 }
 private boolean rowNameVisible(int position){
  if(searching||page==INBOX)return true;
  return page==HOME&&folder<0?favoriteNames():page==DRAWER||labels;
 }
 private boolean favoriteNames(){return prefs.getBoolean("direct_cover_favorite_names",labels);}
 private void toggleFavoriteNames(){
  prefs.edit().putBoolean("direct_cover_favorite_names",!favoriteNames()).apply();
  actionsRow.setVisibility(GONE);adapter.notifyDataSetChanged();
 }
 private void showPage(int target){
  closeNotices();
  closeAgenda();closeQuick();
  scrubPreview=null;drawerAnchor=null;drawerFallback=false;drawerOffset=0;++drawerPositionGeneration;stopAnchorVerifier();
  if(searching)toggleSearch(false);
  page=target;folder=-1;editing=null;actionsRow.setVisibility(GONE);
  if(rail!=null&&target==HOME&&!rail.dragging)rail.useSide(left);
  rebuildGroups();render();
 }
 private Entry find(String pkg){
  for(Entry e:apps)if(e.component.getPackageName().equals(pkg))return e;
  return null;
 }
 private String notice(Entry e){
  if(e.component==null||!LabNotifications.unlocked(ctx))return null;
  return WidgetNoticeIndex.preview(ctx,e.component.getPackageName());
 }
 private Intent panelIntent(Class<?> cls){
  Intent intent=new Intent(ctx,cls);return inner?intent.putExtra(InnerSurface.EXTRA,true):intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_NO_ANIMATION);
 }
 private void openPanel(Class<?> cls){actions.open(panelIntent(cls),null);}
 private void expandNotice(Entry e,View from){
  if(notice(e)==null||!LabNotifications.granted(ctx)||!from.isAttachedToWindow())return;
  Rect r=new Rect();from.getDrawingRect(r);offsetDescendantRectToMyCoords(from,r);
  showNotices(e.component.getPackageName(),r.top);
 }
 private void tapNoticePreview(Entry e,String rendered,View from){
  if(e.component==null||!LabNotifications.granted(ctx)||!surfaceAvailable())return;
  String current=notice(e);if(current==null)return;
  String pkg=e.component.getPackageName();
  android.service.notification.StatusBarNotification only=null;int count=0;
  for(android.service.notification.StatusBarNotification n:LabNotifications.snapshot(ctx)){
   if(!pkg.equals(n.getPackageName())||!android.os.Process.myUserHandle().equals(n.getUser()))continue;
   android.app.Notification candidate=n.getNotification();
   if(candidate==null||WidgetMediaNotice.isMedia(candidate)||candidate.visibility==android.app.Notification.VISIBILITY_SECRET||
    (candidate.flags&android.app.Notification.FLAG_GROUP_SUMMARY)!=0)continue;
   only=n;if(++count>1)break;
  }
  if(NoticeAnchor.opensDirectly(current.equals(rendered),count)){
   android.service.notification.StatusBarNotification fresh=LabNotifications.fresh(ctx,only);
   if(fresh!=null){actions.openNotice(fresh);return;}
  }
  expandNotice(e,from);
 }
 private void showNotices(String pkg){showNotices(pkg,-1);}
 private void showNotices(String pkg,int rowTop){showNotices(pkg,rowTop,null);}
 private boolean showNotices(String pkg,int rowTop,Entry appPress){
  if(closed||!surfaceAvailable())return false;
  closeAgenda();closeNotices();
  if(!actions.privacy(true)){
   if(appPress==null)blocked("Couldn’t open the private notification popup.");
   return false;
  }
  try{
   DirectNotificationPopup popup=new DirectNotificationPopup(ctx,palette,pkg,this::dismissNotices,this::dismissNoticesToHome,n->{
    if(n!=null&&LabNotifications.unlocked(ctx))actions.openNotice(n);
   },()->openPanel(SliverLab.class),this::surfaceAvailable);
   if(appPress!=null){
    boolean grid=gridShowing();
    boolean pinned=grid&&CoverFavoriteActions.read(prefs.getString("pins","")).contains(appPress.key);
    popup.fromAppPress(appPress.title,grid?(pinned?"Remove from Home":"Add to Home"):"Edit Favorites",
     ()->dismissAppNotices(()->{
      if(grid&&gridShowing())changeGridPin(appPress,pinned);
      else if(!grid)editFavoriteMenu(appPress);
     }),()->dismissAppNotices(()->showAppOptions(appPress)));
   }
   popup.useFrost(frost);popup.anchorToRow(rowTop);
   noticePopup=popup;
   launcherAccessibility(false);layoutNotices(popup);addView(popup);
   popup.requestFocus();return true;
  }catch(RuntimeException unavailable){
   closeNotices();if(appPress==null)blocked("Notifications couldn't open here.");
   return false;
  }
 }
 private void layoutNotices(DirectNotificationPopup popup){
  FrameLayout.LayoutParams frame=(FrameLayout.LayoutParams)popup.getLayoutParams();
  if(frame==null)frame=new FrameLayout.LayoutParams(-1,-1);
  int l=getPaddingLeft(),t=getPaddingTop(),r=getPaddingRight(),b=getPaddingBottom();
  if(frame.leftMargin!=-l||frame.topMargin!=-t||frame.rightMargin!=-r||frame.bottomMargin!=-b||popup.getLayoutParams()==null){
   frame.setMargins(-l,-t,-r,-b);popup.setLayoutParams(frame);
  }
  popup.safePadding(l-dp(14),t,r-dp(10),b+Math.max(leftCameraGap,rightCameraGap)+dp(8));
 }
 private void showAgenda(){
  if(closed||!connected||agendaPopup!=null||!surfaceAvailable())return;
  closeNotices();
  if(!actions.privacy(true)){blocked("Couldn’t open the private Agenda.");return;}
  agendaClosing=false;
  FrameLayout box=new FrameLayout(ctx){
   @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){return agendaClosing||super.dispatchTouchEvent(e);}
  };agendaPopup=box;launcherAccessibility(false);box.setClickable(true);
  box.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  box.setAccessibilityPaneTitle("Your agenda");box.setFocusableInTouchMode(true);
  box.setOnClickListener(v->dismissAgenda());
  LinearLayout sheet=new LinearLayout(ctx);sheet.setOrientation(1);sheet.setClickable(true);
  CoverFrost.bind(sheet,frost,palette.base,palette.ink,dp(22),dp(1));sheet.setElevation(dp(6));sheet.setPadding(dp(15),dp(9),dp(15),dp(8));
  FrameLayout.LayoutParams frame=new FrameLayout.LayoutParams(-1,Math.max(dp(140),Math.round((getHeight()-getPaddingTop()-getPaddingBottom())*.74f)),Gravity.BOTTOM);
  box.addView(sheet,frame);
  LinearLayout titleRow=new LinearLayout(ctx);titleRow.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=text("Your agenda",20,palette.ink);title.setAccessibilityHeading(true);
  titleRow.addView(title,new LinearLayout.LayoutParams(0,dp(44),1));
  SliverGlyph done=new SliverGlyph(ctx,SliverGlyph.CLOSE,palette.ink);done.action("Close agenda",this::dismissAgenda);
  titleRow.addView(done,new LinearLayout.LayoutParams(dp(46),dp(46)));sheet.addView(titleRow);
  ScrollView scroll=new ScrollView(ctx);scroll.setFillViewport(false);
  LinearLayout days=new LinearLayout(ctx);days.setOrientation(1);
  scroll.addView(days,new ScrollView.LayoutParams(-1,-2));sheet.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  TextView loading=text("Loading events…",14,palette.dim);days.addView(loading);
  addView(box,new FrameLayout.LayoutParams(-1,-1));box.requestFocus();
  if(android.animation.ValueAnimator.areAnimatorsEnabled()){
   sheet.setTranslationY(dp(42));
   sheet.animate().translationY(0).setDuration(228).setInterpolator(new android.view.animation.PathInterpolator(.18f,.83f,.24f,1f)).start();
  }
  boolean titles=WidgetStatus.agendaTitles(ctx);
  worker.submit(()->{
   ArrayList<CoverEvent> events=DirectCoverAgenda.read(ctx,titles);
   main.post(()->{
    if(agendaPopup!=box||agendaClosing||!connected||closed)return;
    if(!surfaceAvailable()){closeAgenda();return;}
    days.removeAllViews();
    if(events==null||events.isEmpty()){
     days.addView(text(events==null?"Turn on calendar access and Next event in Sliver Settings.":"No events in the next seven days.",14,palette.dim));return;
    }
    boolean reveal=titles&&WidgetStatus.agendaTitles(ctx);
    java.time.ZoneId zone=java.time.ZoneId.systemDefault();
    java.time.LocalDate now=java.time.LocalDate.now(zone),last=null;
    java.time.format.DateTimeFormatter day=java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d",Locale.getDefault());
    java.time.format.DateTimeFormatter time=java.time.format.DateTimeFormatter.ofPattern(
     android.text.format.DateFormat.is24HourFormat(ctx)?"HH:mm":"h:mm a",Locale.getDefault());
    for(CoverEvent e:events){
     java.time.LocalDate d=e.start(zone).toLocalDate();if(d.isBefore(now))d=now;
     if(!d.equals(last)){
      TextView date=text(d.equals(now)?"Today":day.format(d),13,palette.dim);
      date.setPadding(0,dp(9),0,dp(3));date.setAccessibilityHeading(true);days.addView(date);last=d;
     }
     TextView row=text(e.heading(reveal)+"\n"+e.timeLine(zone,time),14,palette.ink);
     row.setMaxLines(3);row.setMinHeight(dp(47));row.setPadding(dp(8),dp(4),dp(5),dp(4));
     days.addView(row,new LinearLayout.LayoutParams(-1,-2));
     if(reveal&&e.id>0)SliverPress.control(row,true,v->{
      if(agendaPopup!=box||!surfaceAvailable()||!WidgetStatus.agendaTitles(ctx))return;
      closeAgenda();actions.open(panelIntent(CoverTools.class).putExtra(CoverTools.EXTRA_EVENT_ID,e.id)
       .putExtra(CoverTools.EXTRA_EVENT_START,e.begin),null);
     });
    }
   });
  });
 }
 private boolean agendaClosing;
 private void dismissAgenda(){
  FrameLayout box=agendaPopup;if(box==null||agendaClosing)return;
  agendaClosing=true;
  SheetExitMotion.finish(box.getChildAt(0),1,64,false,()->{if(agendaPopup==box)closeAgenda();});
 }
 private void closeAgenda(){
  FrameLayout box=agendaPopup;agendaPopup=null;
  if(box==null)return;
  for(int i=0;i<box.getChildCount();i++)box.getChildAt(i).animate().cancel();
  removeView(box);launcherAccessibility(true);restoreScreenshotAccess();
  if(connected)requestFocus();
 }
 private void dismissNoticesToHome(){
  DirectNotificationPopup box=noticePopup;
  if(box!=null)box.animateClosed(()->{if(noticePopup==box){closeNotices();showPage(HOME);}});
 }
 private void dismissNotices(){dismissAppNotices(null);}
 private void dismissAppNotices(Runnable next){
  DirectNotificationPopup box=noticePopup;
  if(box!=null)box.animateClosed(()->{if(noticePopup==box){
   closeNotices();
   if(next!=null&&connected&&!closed&&LabNotifications.unlocked(ctx)&&surfaceAvailable())next.run();
  }});
 }
 void closeNotices(){
  DirectNotificationPopup p=noticePopup;noticePopup=null;
  if(p!=null){removeView(p);launcherAccessibility(true);requestFocus();}
  restoreScreenshotAccess();
 }
 boolean hasPrivatePanel(){return noticePopup!=null||agendaPopup!=null;}
 void closePrivatePanels(){closeNotices();closeAgenda();}
 private void restoreScreenshotAccess(){if(!hasPrivatePanel())actions.privacy(false);
 }
 private TextView pill(String title,String description,Runnable tap){
  TextView b=text(title,13,palette.accent);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(43));b.setPadding(dp(6),0,dp(6),0);
  b.setContentDescription(description);b.setMaxLines(1);b.setEllipsize(TextUtils.TruncateAt.END);
  b.setBackground(round(palette.field,11));SliverPress.control(b,true,v->tap.run());return b;
 }
 private void addPill(LinearLayout parent,String title,String description,Runnable tap){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMarginEnd(dp(3));
  parent.addView(pill(title,description,tap),lp);
 }
 private void coverActionsTarget(View v){
  v.setOnLongClickListener(view->{view.setHapticFeedbackEnabled(CoverHaptics.enabled(ctx));showCoverActions();return true;});
  v.setLongClickable(true);
 }
 private void showCoverActions(){
  if(quickSettings!=null){dismissQuick(null);return;}
  if(closed||!connected||noticePopup!=null||agendaPopup!=null||!surfaceAvailable())return;
  DirectCoverQuickSettings view=new DirectCoverQuickSettings(ctx,palette,()->dismissQuick(null));
  quickSettings=view;launcherAccessibility(false);
  LinearLayout glance=view.group("CLOCK & WALLPAPER");
  view.item(glance,SliverGlyph.NOTES,"Clock style",()->dismissQuick(()->actions.open(panelIntent(WidgetSettings.class)
   .putExtra(WidgetSettings.PICK_CLOCK,true).putExtra(WidgetSettings.FROM_COVER,!inner),null)));
  view.item(glance,SliverGlyph.NOTES,"Agenda",()->dismissQuick(this::showAgenda));
  view.item(glance,SliverGlyph.MORE,"Wallpaper",()->dismissQuick(()->openPanel(DirectCoverWallpaperSettings.class)));
  LinearLayout live=view.group("AT A GLANCE");
  view.toggle(live,SliverGlyph.NOTES,"Pinned note under Agenda",coverNoteEnabled(),on->{
   prefs.edit().putBoolean(GlanceSlot.DIRECT_NOTE,on).apply();
   drawCoverSecondary();updateGlance(true);
  });
  view.toggle(live,SliverGlyph.BELL,GlanceSlot.NOTICE_BUTTON_LABEL,showAgendaNotices(),on->{
   prefs.edit().putBoolean(GlanceSlot.DIRECT_NOTICES,on).apply();drawCoverSecondary();
  });
  view.toggle(live,SliverGlyph.BELL,"Show Now Playing",prefs.getBoolean(CoverBottomSlot.PLAYBACK,true),on->{
   prefs.edit().putBoolean(CoverBottomSlot.PLAYBACK,on).apply();WidgetLiveMedia.coverHostChanged();
   if(on&&!LabNotifications.granted(ctx)){dismissQuick(()->openPanel(SliverLab.class));return;}
   try{updateMedia();}catch(RuntimeException ignored){}
  });
  LinearLayout tools=view.group("COVER HOME");
  view.toggle(tools,SliverGlyph.APPS,"Use Grid Home",prefs.getBoolean(CoverGridPolicy.ENABLED,false),on->{
   prefs.edit().putBoolean(CoverGridPolicy.ENABLED,on).apply();
   dismissQuick(()->showPage(HOME));
  });
  view.toggle(tools,SliverGlyph.FORWARD,"Show Favorite names",favoriteNames(),on->{
   prefs.edit().putBoolean("direct_cover_favorite_names",on).apply();adapter.notifyDataSetChanged();
  });
  view.item(tools,SliverGlyph.MORE,"Bottom slot",()->dismissQuick(()->openPanel(CoverShortcutsSettings.class)));
  if(prefs.getBoolean(QuickCapture.ENABLED,false))view.item(tools,SliverGlyph.WRITE,"Quick Capture",()->dismissQuick(()->openPanel(QuickCapture.class)));
  view.item(tools,SliverGlyph.BELL,"Show Samsung cover",()->dismissQuick(actions::samsungCover));
  view.item(tools,SliverGlyph.SETTINGS,"Sliver Settings",()->dismissQuick(actions::settings));
  view.useFrost(frost);addView(view,new FrameLayout.LayoutParams(-1,-1));view.requestFocus();
 }
 private void dismissQuick(Runnable then){
  DirectCoverQuickSettings box=quickSettings;
  if(box!=null)box.dismiss(()->{if(quickSettings==box){closeQuick();if(then!=null&&connected&&!closed)then.run();}});
 }
 private void closeQuick(){
  DirectCoverQuickSettings box=quickSettings;quickSettings=null;
  if(box!=null){removeView(box);launcherAccessibility(true);if(connected)requestFocus();}
 }
 private void rebuildGroups(){
  groups.removeAllViews();
  if(folders.any()&&prefs.getBoolean(FavoriteGroups.ENABLED,false)){
   if(folder>=0)addPill(groups,"All","Back to all apps",()->showPage(HOME));
   else for(int i=0;i<FavoriteGroups.LIMIT;i++)if(folders.active(i)){
    final int index=i;addPill(groups,folders.names[i],"Open "+folders.names[i],()->{folder=index;rebuildGroups();render();});
   }
  }
  groups.setVisibility(groups.getChildCount()>0&&!searching&&page==HOME?VISIBLE:GONE);
 }
 private void quickTool(int tool){
  List<String> recent=Recents.read(prefs);
  LinkedHashSet<String> eligible=new LinkedHashSet<>();for(Entry e:apps)eligible.add(e.component.getPackageName());
  String target=null;
  if(tool==CoverExtras.SWITCH)target=CoverExtras.previous(recent,eligible);
  else{
   ArrayList<String> pins=new ArrayList<>();
   for(String pin:CoverFavoriteActions.read(prefs.getString("pins",""))){
    ComponentName c=ComponentName.unflattenFromString(pin);if(c!=null)pins.add(c.getPackageName());
   }
   ArrayList<String> pool=CoverExtras.shufflePool(pins,eligible,recent.isEmpty()?null:recent.get(0));
   if(!pool.isEmpty())target=pool.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool.size()));
  }
  Entry entry=find(target);if(entry!=null)go(entry);else blocked("No available app for this shortcut.");
 }
 private boolean canMenu(Entry e){
  return e!=null&&e.component!=null&&!closed&&connected&&quickSettings==null&&agendaPopup==null&&noticePopup==null
   &&surfaceAvailable();
 }
 private DirectCoverQuickSettings appMenu(Entry e,String title,boolean root){
  if(!canMenu(e))return null;
  Drawable icon=icons.get(e.key+":"+AppIconSize.view(prefs,28));
  if(icon==null)icon=icons.get(e.key+":"+AppIconSize.favorite(prefs));
  if(icon==null&&e.info!=null&&e.info.activityInfo!=null){
   try{icon=e.info.activityInfo.loadIcon(ctx.getPackageManager());}catch(RuntimeException ignored){}
  }
  if(icon!=null&&icon.getConstantState()!=null)icon=icon.getConstantState().newDrawable(getResources()).mutate();
  DirectCoverQuickSettings view=new DirectCoverQuickSettings(ctx,palette,title,icon,
   root?()->dismissQuick(()->appAppearance(e)):null,root?()->dismissQuick(()->appInfo(e)):null,()->dismissQuick(null));
  quickSettings=view;launcherAccessibility(false);return view;
 }
 private void attachAppMenu(DirectCoverQuickSettings view){
  view.useFrost(frost);addView(view,new FrameLayout.LayoutParams(-1,-1));view.requestFocus();
 }
 private void appInfo(Entry e){
  Intent info=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
   android.net.Uri.fromParts("package",e.component.getPackageName(),null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  actions.open(info,null);
 }
 private void showActions(Entry e){
  if(!canMenu(e))return;
  String pkg=e.component.getPackageName();
  if(DirectNotificationPopup.hasAppPressAlerts(ctx,pkg)){
   hideKeys();
   if(showNotices(pkg,-1,e))return;
  }
  showAppOptions(e);
 }
 private void changeGridPin(Entry e,boolean pinned){
  if(pinned){pin(e,true);if(gridShowing())gridHome.message(e.title+" removed from Home");}
  else addGridFavorite(new DirectCoverGrid.Item(e.key,e.title,e.component.getPackageName()));
 }
 private void showAppOptions(Entry e){
  DirectCoverQuickSettings menu=appMenu(e,e.title,true);if(menu==null)return;
  LinearLayout primary=menu.group(),more=menu.group();
  more.setVisibility(GONE);
  if(gridShowing()){
   boolean pinned=CoverFavoriteActions.read(prefs.getString("pins","")).contains(e.key);
   menu.item(primary,SliverGlyph.STAR,pinned?"Remove from Home":"Add to Home",()->dismissQuick(()->changeGridPin(e,pinned)));
   menu.item(more,SliverGlyph.SETTINGS,"Edit Grid Home",()->dismissQuick(()->{if(gridShowing())gridHome.enterEdit();}));
  }else{
   menu.item(primary,SliverGlyph.STAR,"Edit Favorites",()->dismissQuick(()->editFavoriteMenu(e)));
   menu.item(primary,SliverGlyph.FOLDER,"Add to folder",()->dismissQuick(()->folderMenu(e)));
  }
  // Native App info owns confirmation for destructive actions; never uninstall directly.
  if(e.info!=null&&e.info.activityInfo!=null&&e.info.activityInfo.applicationInfo!=null&&
   (e.info.activityInfo.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)==0)
   menu.item(primary,SliverGlyph.CLOSE,"Manage or uninstall in Android",()->dismissQuick(()->appInfo(e)));
  if(notice(e)!=null)menu.item(gridShowing()?primary:more,SliverGlyph.BELL,"Notifications",()->dismissQuick(()->{
   if(notice(e)!=null&&LabNotifications.granted(ctx))showNotices(e.component.getPackageName());
  }));
  menu.disclosure(primary,"More",more);
  menu.item(more,SliverGlyph.WRITE,"Edit search tags",()->dismissQuick(()->appEditor(e,false)));
  if(!coverFilter()){
   String pkg=e.component.getPackageName();boolean hidden=hiddenFromDrawer(pkg);
   menu.item(more,SliverGlyph.HIDE,hidden?"Show in app list":"Hide from app list",()->dismissQuick(()->setHidden(e,!hidden)));
  }
  LinearLayout settings=menu.group();
  menu.item(settings,SliverGlyph.SETTINGS,"Sliver Settings",()->dismissQuick(actions::settings));
  attachAppMenu(menu);
 }
 private boolean hiddenFromDrawer(String pkg){
  return !coverFilter()&&prefs.getStringSet("hidden_cover_packages",Collections.emptySet()).contains(pkg);
 }
 private void refreshAfterAppEdit(){
  int first=list.getFirstVisiblePosition();
  boolean keep=page==DRAWER&&!searching&&drawerAnchor==null&&first<rows.size();
  Entry saved=keep?rows.get(first):null;
  View row=keep?list.getChildAt(0):null;
  int offset=row==null?0:row.getTop()-list.getPaddingTop();
  render();
  if(saved==null||rows.isEmpty())return;
  int restore=Math.min(first,rows.size()-1);
  for(int i=0;i<rows.size();i++){
   Entry candidate=rows.get(i);
   if(!saved.key.isEmpty()?saved.key.equals(candidate.key):
      candidate.component==null&&saved.group==candidate.group&&saved.title.equals(candidate.title)){restore=i;break;}
  }
  list.setSelectionFromTop(restore,offset);
 }
 private void setHidden(Entry e,boolean hidden){
  Set<String> set=new HashSet<>(prefs.getStringSet("hidden_cover_packages",Collections.emptySet()));
  if(hidden)set.add(e.component.getPackageName());else set.remove(e.component.getPackageName());
  prefs.edit().putStringSet("hidden_cover_packages",set).apply();
  refreshAfterAppEdit();CoverWidget.refreshAll(ctx);worker.submit(this::load);
 }
 private void editFavoriteMenu(Entry e){
  DirectCoverQuickSettings menu=appMenu(e,"Edit Favorites",false);if(menu==null)return;
  LinearLayout rows=menu.group();
  boolean pinned=CoverFavoriteActions.read(prefs.getString("pins","")).contains(e.key);
  menu.item(rows,SliverGlyph.DONE,pinned?"Remove from Favorites":"Add to Favorites",()->dismissQuick(()->pin(e,pinned)));
  if(pinned)menu.item(rows,SliverGlyph.FORWARD,"Move to top",()->dismissQuick(()->pin(e,false)));
  menu.item(rows,SliverGlyph.SETTINGS,"Choose Favorites",()->dismissQuick(this::chooseFavorites));
  attachAppMenu(menu);
 }
 private void folderMenu(Entry e){
  DirectCoverQuickSettings menu=appMenu(e,"Add to folder",false);if(menu==null)return;
  LinearLayout rows=menu.group();String pkg=e.component.getPackageName();
  for(int i=0;i<FavoriteGroups.LIMIT;i++){
   final int slot=i;
   menu.toggle(rows,SliverGlyph.FOLDER,folders.names[slot],folders.members.get(slot).contains(pkg),on->{
    Set<String> members=folders.members.get(slot);
    if(on){if(members.size()>=200)return;members.add(pkg);}else members.remove(pkg);
    if(folders.save(prefs,true)){rebuildGroups();CoverWidget.refreshAll(ctx);}
   });
  }
  attachAppMenu(menu);
 }
 private void appAppearance(Entry e){
  DirectCoverQuickSettings menu=appMenu(e,e.title,false);if(menu==null)return;
  LinearLayout rows=menu.group();
  menu.item(rows,SliverGlyph.WRITE,"Rename on cover",()->dismissQuick(()->appEditor(e,true)));
  menu.item(rows,SliverGlyph.MORE,"Change icon",()->dismissQuick(()->actions.open(panelIntent(WidgetSettings.class)
    .putExtra(WidgetSettings.PICK_APP_ICON,e.key).putExtra(WidgetSettings.FROM_COVER,!inner),null)));
  attachAppMenu(menu);
 }
 private void appEditor(Entry e,boolean rename){
  DirectCoverQuickSettings menu=appMenu(e,rename?"Rename on cover":"Edit search tags",false);if(menu==null)return;
  String value="";
  if(rename)value=CoverAppNames.read(prefs).optString(e.key,"");
  else try{value=new org.json.JSONObject(prefs.getString(CoverSearchTags.KEY,"{}")).optString(e.component.getPackageName());}
   catch(org.json.JSONException ignored){}
  LinearLayout section=menu.group();
  menu.editor(section,rename?"App name (blank uses original)":"Comma-separated tags",value,rename?68:160,input->{
   if(rename){
    if(!CoverAppNames.save(prefs,e.key,input))return false;
    dismissQuick(()->worker.submit(this::load));return true;
   }
   try{
    org.json.JSONObject data=new org.json.JSONObject(prefs.getString(CoverSearchTags.KEY,"{}"));
    String pkg=e.component.getPackageName(),text=input.trim();
    if(text.isEmpty())data.remove(pkg);else data.put(pkg,text);
    String encoded=data.toString();if(encoded.length()>24000)return false;
    prefs.edit().putString(CoverSearchTags.KEY,encoded).apply();
    tags=new CoverSearchTags(ctx);dismissQuick(this::refreshAfterAppEdit);return true;
   }catch(org.json.JSONException failure){return false;}
  });
  attachAppMenu(menu);
 }
 private void pin(Entry e,boolean remove){
  ArrayList<String> pins=CoverFavoriteActions.read(prefs.getString("pins",""));pins.remove(e.key);
  if(!remove)pins.add(0,e.key);
  prefs.edit().putString("pins",TextUtils.join("\n",pins)).apply();
  editing=null;actionsRow.setVisibility(GONE);refreshAfterAppEdit();
  CoverWidget.refreshAll(ctx);
 }
 private boolean hits(View view,MotionEvent event){
  if(view.getVisibility()!=VISIBLE)return false;
  view.getDrawingRect(touchBounds);
  offsetDescendantRectToMyCoords(view,touchBounds);
  return touchBounds.contains((int)event.getX(),(int)event.getY());
 }
 private int stackGestureCount(){return IdleStackSupport.gestureCount(this,bottomCount());}
 private void stepBottomGesture(int direction){
  if(bottomCount()>0)stepBottomCard(direction);
  else{IdleStackSupport.step(this,prefs,direction);settleNowBar();}
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  if(noticePopup!=null||agendaPopup!=null||quickSettings!=null)return super.dispatchTouchEvent(e);
  int action=e.getActionMasked();
  float x=e.getX(),y=e.getY();
  if(action==MotionEvent.ACTION_DOWN){
   mediaPress=hits(media,e)&&stackGestureCount()>0;mediaAxis=0;
   mediaStartX=x;mediaStartY=y;
  }
  if(mediaPress){
   if(mediaDismissing)return true;
   float dx=x-mediaStartX,dy=y-mediaStartY;
   if(action==MotionEvent.ACTION_MOVE&&mediaAxis==0){
    if(bottomCount()>0&&Math.abs(dx)>dp(11)&&Math.abs(dx)>Math.abs(dy)*1.25f)mediaAxis=1;
    else if(stackGestureCount()>1&&Math.abs(dy)>dp(12)&&Math.abs(dy)>Math.abs(dx)*1.25f)mediaAxis=2;
    if(mediaAxis!=0){
     media.animate().cancel();
     MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
     super.dispatchTouchEvent(cancel);cancel.recycle();
    }
   }
   if(action==MotionEvent.ACTION_MOVE&&mediaAxis!=0){
    if(!SliverMotion.enabled())return true;
    if(mediaAxis==1){
     media.setTranslationX(dx*.86f);media.setAlpha(1f-Math.min(.55f,Math.abs(dx)/Math.max(1,media.getWidth())));
    }else media.setTranslationY(Math.max(-dp(10),Math.min(dp(10),dy*.21f)));
    return true;
   }
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
    mediaPress=false;
    if(mediaAxis!=0){
     boolean commit=action==MotionEvent.ACTION_UP;
     if(commit&&mediaAxis==1&&Math.abs(dx)>=dp(34))dismissBottomCard(dx<0?-1:1);
     else if(commit&&mediaAxis==2&&Math.abs(dy)>=dp(18))stepBottomGesture(dy<0?1:-1);
     else settleNowBar();
     return true;
    }
   }
  }
  if(gridShowing())return super.dispatchTouchEvent(e);
  if(action==MotionEvent.ACTION_DOWN){
   railOwnsTouch=false;
   if(rail!=null&&rail.getVisibility()==VISIBLE&&!hits(drawerSearch,e)&&!hits(coverDock,e)&&!hits(favoriteHeader,e)&&!hits(actionsRow,e)&&!hits(media,e)){
    float localY=y-rail.getTop();
    boolean fromLeft=rail.beginsAt(x,localY,true);
    boolean fromRight=rail.beginsAt(x,localY,false);
    if(fromLeft||fromRight){
     rail.stopMotion();
     rail.useSide(left);
     railOwnsTouch=true;
    }
   }
  }
  if(railOwnsTouch){
   rail.handle(e,y-rail.getTop());
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)railOwnsTouch=false;
   if(action!=MotionEvent.ACTION_MOVE){syncPlayerPlacement();updateDockBounds();}
   return true;
  }
  if(action==MotionEvent.ACTION_DOWN){
   cancelSwipeSpring();swiping=false;startX=x;startY=y;
   gestureReady=!searching&&folder<0&&page==HOME&&hits(list,e)&&!hits(drawerSearch,e);
   // A blank patch of Favorites may have no child willing to consume DOWN.
   // Keep the stream at the root without stealing presses from rows or the rail.
   return super.dispatchTouchEvent(e)||gestureReady||mediaPress;
  }
  float dy=y-startY,dx=x-startX,density=getResources().getDisplayMetrics().density;
  if(!swiping&&gestureReady&&(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP)&&e.getPointerCount()==1){
   float ax=Math.abs(dx),ay=Math.abs(dy);
   boolean vertical=page==HOME&&ay>dp(14)&&ay>ax*1.25f;
   if(vertical){
    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();
    swiping=true;
   }
  }
  if(swiping){
   if(action==MotionEvent.ACTION_MOVE&&android.animation.ValueAnimator.areAnimatorsEnabled())
    pull(DirectOverlayPolicy.resistedPull(dy/density)*density);
   if(action==MotionEvent.ACTION_UP){
    swiping=false;gestureReady=false;
    int target=DirectOverlayPolicy.verticalAction(dy/density);
    if(target!=0)CoverHaptics.tick(this);
    if(target<0){cancelSwipeSpring();toggleSearch(true);}
    else if(target>0){settleSwipe();showNotices(null);}
    else settleSwipe();
   }else if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){swiping=false;gestureReady=false;settleSwipe();}
   return true;
  }
  boolean reserved=gestureReady;
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN)gestureReady=false;
  return super.dispatchTouchEvent(e)||reserved;
 }
 private void settleSwipe(){
  float start=list.getTranslationY();
  if(swipeSpring!=null)swipeSpring.cancel();
  if(start==0||!android.animation.ValueAnimator.areAnimatorsEnabled()){pull(0);return;}
  swipeSpring=android.animation.ValueAnimator.ofFloat(0,1);
  swipeSpring.setDuration(310);
  swipeSpring.setInterpolator(new android.view.animation.LinearInterpolator());
  swipeSpring.addUpdateListener(value->pull(start*DirectOverlayPolicy.spring((Float)value.getAnimatedValue())));
  swipeSpring.start();
 }
 private void pull(float offset){if(list!=null)list.setTranslationY(offset);if(favoriteHeader!=null)favoriteHeader.setTranslationY(offset);}
 private void cancelSwipeSpring(){if(swipeSpring!=null){swipeSpring.cancel();swipeSpring=null;}pull(0);}
 void reloadWallpaper(){
  if(closed||safeStart)return;
  if(inner&&InnerSurface.systemWallpaper(prefs)){setBackgroundColor(Color.TRANSPARENT);return;}
  try{DirectCoverWallpaper.apply(ctx,this,palette);}
  catch(RuntimeException unavailable){setBackgroundColor(palette.base|0xff000000);}
  if(searching)refreshSearchFrost(true);
  if(gridHome!=null)gridHome.refreshFrost();
  invalidate();
 }
 private void addHalo(int surface){
  int alpha=WallpaperHalo.alpha(prefs.getInt(WallpaperHalo.INTENSITY,WallpaperHalo.DEFAULT));
  if(alpha<=0||!prefs.getBoolean(WallpaperHalo.ENABLED,false))return;
  ImageView star=new ImageView(ctx);star.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  star.setImageResource(WallpaperHalo.art(SliverTheme.pastelSurface(surface),WallpaperHalo.design(prefs.getInt(WallpaperHalo.STYLE,0))));
  star.setScaleType(ImageView.ScaleType.FIT_XY);star.setAlpha(alpha/255f);
  addView(star,new FrameLayout.LayoutParams(-1,dp(164),Gravity.TOP));
 }
 @Override public void onWindowFocusChanged(boolean hasFocus){
  super.onWindowFocusChanged(hasFocus);
  if(!hasFocus&&connected&&!closed)actions.focusLost();
 }
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  connected=true;
  prefs.registerOnSharedPreferenceChangeListener(onDockChanged);
  if(safeStart)return;
  syncNoticeObserver();
  CoverEntranceMotion.start(this,coverContent,gridHome,inner);
  if(WidgetStatus.agendaEnabled(ctx))try{
   ctx.getContentResolver().registerContentObserver(android.provider.CalendarContract.CONTENT_URI,true,agendaObserver);
   agendaObserving=true;
  }catch(RuntimeException ignored){}
  // Optional live tools must not abort creating the launcher window.
  post(()->{
   if(!connected||closed)return;
   try{WidgetNoticeIndex.onCoverVisible();if(gridShowing())gridHome.refreshNotices();updateGlance(true);}catch(RuntimeException ignored){}
   try{updateMedia();}catch(RuntimeException ignored){}
  });
 }
 @Override protected void onDetachedFromWindow(){
  PickUpLaterBridge.detach(this);IdleStackSupport.detach(this);
  connected=false;hidePocketActions();resetEventResize();cachedPocketPin=cachedPocketNotes=null;cachedPocket=null;watchIdleBattery(false);shownMedia=null;bottomPlayers=Collections.emptyList();bottomActivities=Collections.emptyList();bottomCard=0;selectedBottomKey=null;media.animate().cancel();mediaDismissing=false;media.setAlpha(1);media.setScaleX(1);media.setScaleY(1);media.setTranslationX(0);media.setTranslationY(0);playerCard.removeAllViews();if(activityCard!=null)activityCard.setText("");idleCalendarEvent=null;collapseIdleEvent();if(eventTitle!=null){eventTitle.setText("");eventTime.setText("");eventDetail.setText("");}syncPlayerPlacement();++glanceGeneration;main.removeCallbacks(refreshAgenda);main.removeCallbacks(agendaBoundary);
  main.removeCallbacks(noticeSettingsChanged);main.removeCallbacks(refreshLiveCards);syncNoticeObserver();
  if(agendaObserving){
   try{ctx.getContentResolver().unregisterContentObserver(agendaObserver);}catch(RuntimeException ignored){}
   agendaObserving=false;
  }
  prefs.unregisterOnSharedPreferenceChangeListener(onDockChanged);stopAnchorVerifier();cancelSwipeSpring();rail.stopMotion();list.animate().cancel();favoriteHeader.animate().cancel();closeQuick();closeAgenda();if(noticePopup!=null)closeNotices();
  super.onDetachedFromWindow();
 }
 private long glanceRequest;
 private volatile long glanceGeneration;
 private boolean agendaObserving;
 private final Runnable refreshLiveCards=()->updateGlance(true);
 private final Runnable refreshAgenda=()->updateGlance(true),agendaBoundary=()->updateGlance(true);
 private final android.database.ContentObserver agendaObserver=new android.database.ContentObserver(main){
  @Override public void onChange(boolean selfChange){main.removeCallbacks(refreshAgenda);main.postDelayed(refreshAgenda,600);}
 };
 private void installCoverNote(LinearLayout parent,int at){
  TextView note=text("",11,palette.dim);
  coverNote=note;note.setMaxWidth(dp(158));note.setSingleLine(true);note.setEllipsize(TextUtils.TruncateAt.END);
  note.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);note.setPadding(dp(4),0,dp(3),0);
  note.setVisibility(GONE);
  LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-2,dp(44));size.gravity=Gravity.END;size.setMarginEnd(dp(5));
  if(at<0)parent.addView(note,size);else parent.addView(note,at,size);
  SliverPress.control(note,true,v->{
   if(coverSecondaryNotices)showNotices(null);
   else actions.open(panelIntent(QuickCapture.class).putExtra(QuickCapture.LIBRARY,true).putExtra(GlanceSlot.OPEN,true),null);
  });
 }
 private void levelAgenda(){
  if(agendaClock==null||!agendaClock.isShown()||!glance.isShown()||
     !(glanceTarget.getLayoutParams() instanceof LinearLayout.LayoutParams))return;
  if(agendaClock.getBaseline()<0||glance.getBaseline()<0||agendaClock.getHeight()<=0||glance.getHeight()<=0)return;
  int clockTop=textInkTop(agendaClock),eventTop=textInkTop(glance);
  if(agendaClockClip!=null){
   int[] clipAt=new int[2];agendaClockClip.getLocationInWindow(clipAt);
   clockTop=Math.max(clockTop,clipAt[1]);
  }
  LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)glanceTarget.getLayoutParams();
  int target=Math.max(0,Math.min(dp(55),lp.topMargin+clockTop-eventTop));
  if(Math.abs(lp.topMargin-target)>1){lp.topMargin=target;glanceTarget.setLayoutParams(lp);}
 }
 private static int textInkTop(TextView view){
  int[] at=new int[2];view.getLocationInWindow(at);
  Rect ink=new Rect();String label=view.getText().toString();
  view.getPaint().getTextBounds(label,0,label.length(),ink);
  return at[1]+view.getBaseline()+ink.top;
 }
 String coverageStatus(){
  Display display=getDisplay();if(display==null||getHeight()==0)return "";
  Point size=new Point();display.getRealSize(size);
  boolean shortcuts=coverDock!=null&&coverDock.getVisibility()==VISIBLE;
  return " · Cover height "+getHeight()+"/"+size.y+" px"+(shortcuts?" · Shortcut inset "+dockBottomPx+" px":"");
 }
 private boolean coverNoteEnabled(){return prefs.getBoolean(GlanceSlot.DIRECT_NOTE,false);}
 private boolean showAgendaNotices(){return prefs.getBoolean(GlanceSlot.DIRECT_NOTICES,false);}
 private void drawCoverSecondary(){
  if(coverNote==null||!connected||closed)return;
  int count=0;
  if(LabNotifications.unlocked(ctx)&&showAgendaNotices()&&prefs.getBoolean(SliverLab.WIDGET_NOTICES,false)){
   for(android.service.notification.StatusBarNotification n:LabNotifications.snapshot(ctx)){
    android.app.Notification notice=n.getNotification();
    if(notice!=null&&!n.isOngoing()&&(notice.flags&android.app.Notification.FLAG_GROUP_SUMMARY)==0&&
       android.os.Process.myUserHandle().equals(n.getUser()))count++;
   }
  }
  coverSecondaryNotices=count>0;
  boolean note=LabNotifications.unlocked(ctx)&&coverNoteEnabled()&&GlanceSlot.mode(prefs)==GlanceSlot.EVENT&&pinnedMeta!=null;
  String text=count>0?count+(count==1?" notification":" notifications"):note?pinnedMeta:"";
  String description=count>0?"Open notifications, "+count+(count==1?" alert":" alerts"):note?"Open pinned note":null;
  int visibility=count>0||note?VISIBLE:GONE;
  if(!TextUtils.equals(coverNote.getText(),text))coverNote.setText(text);
  if(!TextUtils.equals(coverNote.getContentDescription(),description))coverNote.setContentDescription(description);
  if(coverNote.getVisibility()!=visibility)coverNote.setVisibility(visibility);
 }
 private boolean idleCalendarMode(){
  return bottomMode()==CoverBottomSlot.NOW&&
   IdleStackSupport.watchesEvent(prefs)&&GlanceSlot.mode(prefs)==GlanceSlot.EVENT;
 }
 private boolean idleEventEligible(WidgetStatus.NextEvent item,long now){
  return item!=null&&item.eventId>0&&WidgetStatus.agendaEnabled(ctx)&&
   CoverIdleEvent.show(now,item.begin,item.allDay,java.time.ZoneId.systemDefault());
 }
 private int nowBarHeight(){
  int pocketHeight=pocketCard==null?0:pocketCard.expandedHeight();
  if(pocketHeight>0)return pocketHeight;
  int queueHeight=PickUpLaterBridge.expandedHeight(idleExtra);
  if(queueHeight>0)return queueHeight;
  if(!eventExpanded||eventCard==null||eventCard.getVisibility()!=VISIBLE)return dp(CoverNowBar.HEIGHT_DP);
  return dp(eventActionsRow.getVisibility()==VISIBLE?160:127);
 }
 private void resetEventResize(){
  ValueAnimator previous=eventSizer;eventSizer=null;
  if(previous!=null)previous.cancel();
  animatedEventHeight=eventResizeTarget=0;
 }
 private void animateEventResize(int from){
  int height=nowBarHeight();
  if(eventSizer!=null&&height==eventResizeTarget)return;
  resetEventResize();
  if(!SliverMotion.enabled()||!media.isShown()||from<=0||from==height){updateDockBounds();return;}
  eventResizeTarget=height;animatedEventHeight=from;
  ValueAnimator run=ValueAnimator.ofInt(from,height);eventSizer=run;
  run.setDuration(height>from?230:184);run.setInterpolator(new android.view.animation.PathInterpolator(.18f,.78f,.23f,1f));
  run.addUpdateListener(frame->{if(eventSizer==run){animatedEventHeight=(Integer)frame.getAnimatedValue();updateDockBounds();}});
  run.addListener(new android.animation.AnimatorListenerAdapter(){
   @Override public void onAnimationEnd(android.animation.Animator animation){
    if(eventSizer==run){eventSizer=null;animatedEventHeight=eventResizeTarget=0;updateDockBounds();}
   }
  });
  run.start();updateDockBounds();
 }
 private void collapseIdleEvent(){
  if(!eventExpanded)return;
  eventExpanded=false;inlineEvent=null;++eventDetailGeneration;
 }
 private boolean allowedToUseEvent(WidgetStatus.NextEvent event){
  return event!=null&&connected&&!closed&&eventExpanded&&eventCard!=null&&eventCard.isShown()&&LabNotifications.unlocked(ctx)&&
   idleCalendarMode()&&bottomCount()==0&&idleEventEligible(event,System.currentTimeMillis())&&idleCalendarEvent!=null&&
   CoverInlineEvent.matches(event.eventId,event.begin,idleCalendarEvent.eventId,idleCalendarEvent.begin);
 }
 private boolean inlineActionsEnabled(){
  return WidgetStatus.agendaTitles(ctx)&&prefs.getBoolean(CoverEventActions.PREF,true);
 }
 private void toggleIdleCalendarEvent(){
  WidgetStatus.NextEvent event=idleCalendarEvent;
  if(!LabNotifications.unlocked(ctx)||!idleCalendarMode()||bottomCount()!=0||!idleEventEligible(event,System.currentTimeMillis()))return;
  int previousHeight=media.getHeight();
  if(eventExpanded)collapseIdleEvent();
  else{
   eventExpanded=true;
   long request=++eventDetailGeneration;
   boolean title=WidgetStatus.agendaTitles(ctx),includeActions=inlineActionsEnabled();
   worker.submit(()->{
    CoverInlineEvent result=CoverInlineEvent.read(ctx,event.eventId,event.begin,title,includeActions);
    main.post(()->{
     if(request!=eventDetailGeneration||!allowedToUseEvent(event))return;
     int previous=media.getHeight();inlineEvent=result;syncPlayerPlacement();animateEventResize(previous);
    });
   });
  }
  syncPlayerPlacement();animateEventResize(previousHeight);
  CoverHaptics.tick(media);
  if(android.animation.ValueAnimator.areAnimatorsEnabled()){
   eventDetail.animate().cancel();eventDetail.setAlpha(eventExpanded?.25f:1f);
   if(eventExpanded)eventDetail.animate().alpha(1f).setDuration(150).start();
  }
 }
 private void useInlineCalendarAction(String type){
  WidgetStatus.NextEvent event=idleCalendarEvent;
  boolean calendar="calendar".equals(type);
  if(!allowedToUseEvent(event)||!calendar&&!inlineActionsEnabled())return;
  if(calendar){
   Display display=inner?getDisplay():DirectCoverDisplay.current(ctx);
   Intent launch=display==null?null:CoverInlineEvent.calendarLauncher(ctx,display.getDisplayId());
   if(launch==null){blocked("Calendar can’t open here. Unfold to try again.");return;}
   actions.openEvent(launch);return;
  }
  CoverInlineEvent displayed=inlineEvent;
  android.net.Uri seen=calendar||displayed==null||displayed.action(type)==null?null:displayed.action(type).getData();
  if(!calendar&&seen==null)return;
  long request=eventDetailGeneration;
  boolean permitted=inlineActionsEnabled();
  worker.submit(()->{
   CoverInlineEvent latest=CoverInlineEvent.read(ctx,event.eventId,event.begin,false,permitted);
   Intent chosen=latest==null?null:latest.action(type);
   main.post(()->{
    if(request!=eventDetailGeneration||!allowedToUseEvent(event)||!calendar&&!inlineActionsEnabled())return;
    if(chosen==null||!calendar&&!java.util.Objects.equals(seen,chosen.getData())){
     blocked("This event changed. Reopen it to see its actions.");return;
    }
    chosen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    actions.openEvent(chosen);
   });
  });
 }
 private TextView inlineButton(String label,String action){
  TextView button=text(label,11,palette.accent);
  button.setGravity(Gravity.CENTER);button.setMaxLines(1);
  button.setBackground(round(palette.field,12));
  SliverPress.control(button,true,v->useInlineCalendarAction(action));return button;
 }
 private void drawIdleEvent(WidgetStatus.NextEvent event,long now){
  if(eventCard==null){
   eventCard=new LinearLayout(ctx);eventCard.setOrientation(LinearLayout.VERTICAL);eventCard.setGravity(Gravity.CENTER_VERTICAL);
   eventCard.setPadding(dp(12),dp(3),dp(11),dp(3));
   CoverFrost.bind(eventCard,frost,palette.base,palette.ink,dp(24),dp(1));
   media.addView(eventCard,new LinearLayout.LayoutParams(-1,-1));
   LinearLayout header=new LinearLayout(ctx);header.setGravity(Gravity.CENTER_VERTICAL);
   eventTime=text("",11,palette.ink);SliverFonts.apply(eventTime,650);
   eventTime.setIncludeFontPadding(false);eventTime.setSingleLine(true);eventTime.setEllipsize(TextUtils.TruncateAt.END);
   header.addView(eventTime,new LinearLayout.LayoutParams(0,-2,1));
   eventChevron=new SliverGlyph(ctx,SliverGlyph.FORWARD,palette.dim);
   eventChevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   header.addView(eventChevron,new LinearLayout.LayoutParams(dp(15),dp(15)));
   eventCard.addView(header,new LinearLayout.LayoutParams(-1,-2));
   eventTitle=text("",12,palette.ink);eventTitle.setIncludeFontPadding(false);eventTitle.setMaxLines(2);
   eventTitle.setEllipsize(TextUtils.TruncateAt.END);
   eventCard.addView(eventTitle,new LinearLayout.LayoutParams(-1,-2));
   eventDetail=text("",10,palette.dim);eventDetail.setMaxLines(2);eventDetail.setIncludeFontPadding(false);
   eventCard.addView(eventDetail,new LinearLayout.LayoutParams(-1,-2));
   eventActionsRow=new LinearLayout(ctx);eventJoin=inlineButton("Join","join");eventMap=inlineButton("Directions","map");
   eventActionsRow.addView(eventJoin,new LinearLayout.LayoutParams(0,-1,1));
   LinearLayout.LayoutParams mapSize=new LinearLayout.LayoutParams(0,-1,1);mapSize.setMarginStart(dp(4));eventActionsRow.addView(eventMap,mapSize);
   LinearLayout.LayoutParams actionsSize=new LinearLayout.LayoutParams(-1,dp(30));actionsSize.topMargin=dp(4);
   eventCard.addView(eventActionsRow,actionsSize);
   eventCalendar=inlineButton("Open Calendar","calendar");eventCalendar.setEnabled(true);
   LinearLayout.LayoutParams calendarSize=new LinearLayout.LayoutParams(-1,dp(30));calendarSize.topMargin=dp(4);
   eventCard.addView(eventCalendar,calendarSize);
   SliverPress.control(eventCard,false,v->toggleIdleCalendarEvent());
  }
  java.time.ZoneId zone=java.time.ZoneId.systemDefault();
  boolean today=CoverIdleEvent.daysUntil(now,event.begin,event.allDay,zone)==0;
  String time=event.allDay?"All day":android.text.format.DateFormat.getTimeFormat(ctx).format(new java.util.Date(event.begin));
  String when=(today?"Today":"Tomorrow")+" · "+time;
  boolean reveal=WidgetStatus.agendaTitles(ctx);
  String title=reveal&&!event.title.isEmpty()?event.title:"Next event";
  if(eventExpanded&&inlineEvent!=null&&reveal)title=inlineEvent.event.heading(true);
  if(!TextUtils.equals(eventTime.getText(),when))eventTime.setText(when);
  if(!TextUtils.equals(eventTitle.getText(),title))eventTitle.setText(title);
  int titleLines=eventExpanded?3:2;if(eventTitle.getMaxLines()!=titleLines)eventTitle.setMaxLines(titleLines);
  eventChevron.setRotation(eventExpanded?90:270);
  if(eventExpanded){
   String extras=inlineEvent==null?"":inlineEvent.event.detail(zone,
    java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d",Locale.getDefault()),
    java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.is24HourFormat(ctx)?"HH:mm":"h:mm a",Locale.getDefault()));
   if(!TextUtils.equals(eventDetail.getText(),extras))eventDetail.setText(extras);
  }
  eventDetail.setVisibility(eventExpanded&&eventDetail.length()>0?VISIBLE:GONE);
  eventCalendar.setVisibility(eventExpanded?VISIBLE:GONE);
  CoverEventActions options=eventExpanded&&inlineActionsEnabled()&&inlineEvent!=null?inlineEvent.shortcuts:null;
  boolean join=options!=null&&options.meeting!=null,map=options!=null&&!options.location.isEmpty();
  eventJoin.setVisibility(join?VISIBLE:GONE);eventMap.setVisibility(map?VISIBLE:GONE);
  eventActionsRow.setVisibility(join||map?VISIBLE:GONE);
  eventCard.setContentDescription(when+", "+title+(eventExpanded?". Collapse event":". Expand event"));
  eventCard.setVisibility(VISIBLE);
 }
 private void updateGlance(boolean fresh){
  if(!connected||closed)return;
  // Notification bursts must not turn the agenda into a busy polling loop.
  long now=SystemClock.elapsedRealtime();if(!fresh&&glanceRequest!=0&&now-glanceRequest<1200)return;
  glanceRequest=now;long generation=++glanceGeneration;
  worker.submit(()->{
   if(generation!=glanceGeneration)return;
   boolean cardMode=bottomMode()==CoverBottomSlot.NOW;
   List<SliverLiveActivity.Item> running=cardMode&&prefs.getBoolean(SmartGlance.LIVE,false)?
    SliverLiveActivity.ranked(ctx,LabNotifications.snapshot(ctx)):Collections.emptyList();
   SmartGlance.State smart=SmartGlance.enabled(ctx)?SmartGlance.read(ctx,!cardMode):null;
   int mode=GlanceSlot.mode(prefs);
   boolean titles=WidgetStatus.agendaTitles(ctx);
   boolean lowerCalendar=idleCalendarMode();
   WidgetStatus.NextEvent event=(smart==null||lowerCalendar)&&mode==GlanceSlot.EVENT&&WidgetStatus.agendaEnabled(ctx)
    ?WidgetStatus.next(ctx,titles):null;
   WidgetStatus.NextEvent next=lowerCalendar?null:event;
   String note=smart==null&&(mode==GlanceSlot.NOTE||mode==GlanceSlot.CHECKLIST)?GlanceSlot.pin(prefs):null;
   String supplementary=mode==GlanceSlot.EVENT&&coverNoteEnabled()?GlanceSlot.pin(prefs):null;
   main.post(()->{
    if(generation!=glanceGeneration||!connected||closed||!LabNotifications.unlocked(ctx))return;
    if(event==null||idleCalendarEvent==null||!lowerCalendar||
      !CoverInlineEvent.matches(event.eventId,event.begin,idleCalendarEvent.eventId,idleCalendarEvent.begin))collapseIdleEvent();
    idleCalendarEvent=lowerCalendar?event:null;
    bottomActivities=running;syncPlayerPlacement();updateDockBounds();
    long wall=System.currentTimeMillis(),boundary=event==null?0:event.begin;
    if(lowerCalendar&&event!=null){
     long date=CoverIdleEvent.dateBoundary(wall,event.begin,event.allDay,java.time.ZoneId.systemDefault());
     if(date>0)boundary=Math.min(boundary,date);
    }
    long delay=DirectCoverEnergy.agendaDelay(wall,boundary);
    main.removeCallbacks(agendaBoundary);if(delay>=0)main.postDelayed(agendaBoundary,delay);
    pinnedMeta=supplementary==null||supplementary.trim().isEmpty()?null:"Pinned note · "+GlanceSlot.secondary(GlanceSlot.NOTE,supplementary);
    drawCoverSecondary();
    boolean stack=prefs.getBoolean(GlanceStack.ENABLED,false);
    String label=smart!=null?smart.label+(smart.detail.isEmpty()?"":" · "+smart.detail):
     next!=null?next.content(titles):note!=null?GlanceSlot.LABELS[mode]+" · "+GlanceSlot.secondary(mode,note):"";
    boolean split=agendaTime!=null&&next!=null;
    glance.setText(split?DirectOverlayPolicy.shortEvent(next.label(titles)):next!=null?
     DirectOverlayPolicy.shortEvent(next.label(titles))+" · "+next.time:DirectOverlayPolicy.shortEvent(label));
    if(agendaTime!=null){agendaTime.setVisibility(split&&!next.time.isEmpty()?VISIBLE:GONE);agendaTime.setText(split?"· "+next.time:"");}
    glanceTarget.setVisibility(label.isEmpty()?GONE:VISIBLE);
    if(!label.isEmpty())glance.post(this::levelAgenda);
    glanceTarget.setOnClickListener(label.isEmpty()?null:v->{
     if(stack||smart!=null)openPanel(GlanceStack.class);
     else if(next!=null)showAgenda();
     else actions.open(panelIntent(QuickCapture.class).putExtra(QuickCapture.LIBRARY,true).putExtra(GlanceSlot.OPEN,true),null);
    });
   });
  });
 }
 private WidgetLiveMedia.Snapshot shownMedia;
 private int playableCount(){
  int count=0;
  for(WidgetLiveMedia.Snapshot state:bottomPlayers)if(!dismissedMediaRuns.has(state.runKey()))count++;
  return count;
 }
 private WidgetLiveMedia.Snapshot playableCard(int index){
  for(WidgetLiveMedia.Snapshot state:bottomPlayers)
   if(!dismissedMediaRuns.has(state.runKey())&&index--==0)return state;
  return null;
 }
 private int bottomCount(){
  int count=playableCount();
  for(SliverLiveActivity.Item item:bottomActivities)if(!dismissedNowCards.has("live:"+item.key))count++;
  return count;
 }
 private SliverLiveActivity.Item liveCard(int index){
  for(SliverLiveActivity.Item item:bottomActivities)
   if(!dismissedNowCards.has("live:"+item.key)&&index--==0)return item;
  return null;
 }
 private String bottomKey(int index){
  int players=playableCount();
  if(index<players){
   WidgetLiveMedia.Snapshot state=playableCard(index);
   return state==null?null:"media:"+state.key;
  }
  SliverLiveActivity.Item item=liveCard(index-players);
  return item==null?null:"live:"+item.key;
 }
 private void restoreBottomSelection(){
  if(selectedBottomKey!=null)for(int i=0;i<bottomCount();i++){
   if(selectedBottomKey.equals(bottomKey(i))){bottomCard=i;return;}
  }
  selectedBottomKey=null;bottomCard=0;
 }
 private void settleNowBar(){
  if(!SliverMotion.enabled()){media.setTranslationX(0);media.setTranslationY(0);media.setAlpha(1);media.setScaleX(1);media.setScaleY(1);return;}
  media.animate().translationX(0).translationY(0).alpha(1).scaleX(1).scaleY(1).setDuration(170)
   .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 private void enterNowBar(float x,float y){
  media.animate().cancel();
  if(!SliverMotion.enabled()){settleNowBar();return;}
  media.setTranslationX(x);media.setTranslationY(y);media.setAlpha(.28f);settleNowBar();
 }
 private void dismissBottomCard(int direction){
  if(mediaDismissing||bottomCount()==0)return;
  String key=bottomKey(bottomCard);
  if(key==null){settleNowBar();return;}
  int players=playableCount();
  WidgetLiveMedia.Snapshot dismissedMedia=bottomCard<players?playableCard(bottomCard):null;
  SliverLiveActivity.Item dismissedLive=dismissedMedia==null?liveCard(bottomCard-players):null;
  mediaDismissing=true;media.animate().cancel();
  Runnable dismiss=()->{
    if(dismissedMedia!=null)dismissedMediaRuns.add(dismissedMedia.runKey());
    else dismissedNowCards.add(key);mediaDismissing=false;
    if(connected&&!closed&&LabNotifications.unlocked(ctx)){
     if(dismissedMedia!=null)WidgetLiveMedia.dismissCoverNotice(ctx,dismissedMedia);
     else if(dismissedLive!=null)LabNotifications.dismissNowNotice(ctx,dismissedLive.notice,null);
    }
    if(bottomCard>=bottomCount())bottomCard=Math.max(0,bottomCount()-1);
    selectedBottomKey=bottomKey(bottomCard);
    media.setTranslationX(0);media.setTranslationY(0);media.setAlpha(1);
    syncPlayerPlacement();updateDockBounds();CoverHaptics.tick(media);
    if(media.getVisibility()==VISIBLE)enterNowBar(-direction*dp(12),0);
  };
  if(!SliverMotion.enabled()){dismiss.run();return;}
  media.animate().translationX(direction*(media.getWidth()+dp(20))).translationY(0).alpha(0)
   .setDuration(150).setInterpolator(new android.view.animation.AccelerateInterpolator()).withEndAction(dismiss).start();
 }
 private void stepBottomCard(int direction){
  if(bottomCount()<2||mediaDismissing){settleNowBar();return;}
  bottomCard=CoverBottomSlot.step(bottomCard,direction,bottomCount());
  selectedBottomKey=bottomKey(bottomCard);
  CoverHaptics.tick(media);syncPlayerPlacement();updateDockBounds();
  enterNowBar(0,direction*dp(11));
  media.announceForAccessibility("Activity "+(bottomCard+1)+" of "+bottomCount());
 }
 private void refreshPlayerArtwork(){
  shownMedia=null;playerCard.removeAllViews();updateMedia();syncPlayerPlacement();updateDockBounds();
 }
 private void watchIdleBattery(boolean want){
  if(want==idleBatteryWatching)return;
  if(want){
   IntentFilter filter=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
   try{
    if(Build.VERSION.SDK_INT>=33)ctx.registerReceiver(idleBatteryChanges,filter,Context.RECEIVER_NOT_EXPORTED);
    else ctx.registerReceiver(idleBatteryChanges,filter);
    idleBatteryWatching=true;coverIdleBattery=IdleStackSupport.visible(this,prefs)==CoverIdleChoice.BATTERY?WidgetStatus.battery(ctx):null;
   }catch(RuntimeException unavailable){if(IdleStackSupport.visible(DirectCoverOverlay.this,prefs)==CoverIdleChoice.BATTERY)coverIdleBattery=WidgetStatus.battery(ctx);}
  }else{
   idleBatteryWatching=false;coverIdleBattery=null;idleCharging=null;
   try{ctx.unregisterReceiver(idleBatteryChanges);}catch(RuntimeException unavailable){}
  }
 }
 private void initIdleExtra(){
  if(idleExtra!=null)return;
  idleExtra=new LinearLayout(ctx);idleExtra.setGravity(Gravity.CENTER_VERTICAL);idleExtra.setPadding(dp(10),0,dp(8),0);
  CoverFrost.bind(idleExtra,frost,palette.base,palette.ink,dp(24),dp(1));
  media.addView(idleExtra,new LinearLayout.LayoutParams(-1,-1));
  pocketPixel=new CoverPocketPixel(ctx,palette.ink,palette.accent);
  pocketPixel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  idleExtra.addView(pocketPixel,new LinearLayout.LayoutParams(dp(32),dp(36)));
  LinearLayout labels=new LinearLayout(ctx);labels.setOrientation(LinearLayout.VERTICAL);labels.setPadding(dp(4),0,dp(3),0);
  extraTitle=text("",12,palette.ink);extraTitle.setSingleLine(true);extraTitle.setEllipsize(TextUtils.TruncateAt.END);SliverFonts.apply(extraTitle,650);
  extraDetail=text("",11,palette.dim);extraDetail.setSingleLine(true);extraDetail.setEllipsize(TextUtils.TruncateAt.END);
  labels.addView(extraTitle);labels.addView(extraDetail);idleExtra.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  extraDone=inlineButton("Done","none");extraDone.setContentDescription("Complete the next checklist item");
  idleExtra.addView(extraDone,new LinearLayout.LayoutParams(dp(44),dp(36)));
 }
 private CoverIdleChoice.Pocket pocketPreview(){
  String pin=prefs.getString(GlanceSlot.PIN,""),notes=prefs.getString(QuickCapture.NOTES,"[]");
  if(!java.util.Objects.equals(cachedPocketPin,pin)||!java.util.Objects.equals(cachedPocketNotes,notes)){
   cachedPocketPin=pin;cachedPocketNotes=notes;cachedPocket=CoverIdleChoice.pocket(GlanceSlot.pin(prefs));
  }
  return cachedPocket;
 }
 private boolean pocketEligible(){
  return connected&&!closed&&LabNotifications.unlocked(ctx)&&bottomCount()==0&&
    IdleStackSupport.visible(this,prefs)==CoverIdleChoice.POCKET&&idleExtra!=null&&idleExtra.isShown();
 }
 private void togglePocketActions(){
  if(!pocketEligible())return;
  int previous=media.getHeight();pocketExpanded=!pocketExpanded;
  syncPlayerPlacement();animateEventResize(previous);CoverHaptics.tick(idleExtra);
 }
 private void hidePocketActions(){
  pocketExpanded=false;if(pocketCard!=null)pocketCard.hide();
 }
 private void openPocket(boolean choose){
  if(!pocketEligible())return;
  boolean pinned=pocketPreview()!=null;
  Intent target=panelIntent(QuickCapture.class).putExtra(QuickCapture.LIBRARY,choose);
  if(!choose&&pinned)target.putExtra(GlanceSlot.OPEN,true);
  actions.open(target,null);
 }
 private void completePocket(){
  if(!pocketEligible())return;
  CoverIdleChoice.Pocket note=pocketPreview();String pin=prefs.getString(GlanceSlot.PIN,"");
  if(note!=null&&note.mark>=0&&CoverIdleChoice.completePinned(prefs,pin,note.mark)){
   GlanceSlot.edited(ctx);CoverHaptics.confirm(idleExtra);syncPlayerPlacement();updateDockBounds();
  }
 }
 private void syncExtraCopy(int choice,CoverIdleChoice.Pocket note){
  initIdleExtra();idleExtra.setVisibility(VISIBLE);
  if(choice==CoverIdleChoice.POCKET){
   extraMode=choice;pocketPixel.setVisibility(GONE);
   if(pocketCard==null)pocketCard=new PocketListCard(idleExtra,extraTitle,extraDetail,extraDone,
    this::togglePocketActions,()->openPocket(false),()->openPocket(true),this::completePocket);
   pocketCard.bind(note,pocketExpanded);return;
  }
  hidePocketActions();
  if(choice==CoverIdleChoice.PICK_UP_LATER){
   extraMode=choice;pocketPixel.setVisibility(GONE);
   PickUpLaterBridge.bind(this,idleExtra,extraTitle,extraDetail,extraDone);return;
  }
  if(extraMode!=choice){
   extraMode=choice;
   idleExtra.setOnClickListener(choice==CoverIdleChoice.PIXEL?SliverPress.guarded(v->{
    pixelPose=(pixelPose+1)&3;pocketPixel.pose(pixelPose);syncExtraCopy(CoverIdleChoice.PIXEL,null);CoverHaptics.tick(pocketPixel);
   }):null);
   idleExtra.setClickable(choice==CoverIdleChoice.PIXEL);
  }
  String title,detail;
  pocketPixel.setVisibility(choice==CoverIdleChoice.PIXEL?VISIBLE:GONE);
  extraDone.setVisibility(GONE);
  if(choice==CoverIdleChoice.PIXEL){
   title="Pocket Pixel";detail=new String[]{"Hi there","Wink!","Sparkle ✦","Ooh!"}[pixelPose];pocketPixel.pose(pixelPose);
  }else{
   BatteryDisplay battery=coverIdleBattery;
   title=battery==null?"Battery":battery.text(true);
   detail=battery!=null&&battery.isLow()?"Low battery":"Cover battery";
  }
  if(!TextUtils.equals(extraTitle.getText(),title))extraTitle.setText(title);
  if(!TextUtils.equals(extraDetail.getText(),detail))extraDetail.setText(detail);
 }
 void refreshQueueCompanion(){syncPlayerPlacement();updateDockBounds();}
 void animateQueueCompanion(int previousHeight){animateEventResize(previousHeight);}
 void openQueueCompanion(Intent intent){
  if(intent!=null&&connected&&!closed&&bottomCount()==0&&idleExtra!=null&&idleExtra.isShown()&&
     IdleStackSupport.visible(this,prefs)==CoverIdleChoice.PICK_UP_LATER&&LabNotifications.unlocked(ctx))
   actions.open(intent,"me.arc.pickuplater");
 }
 private void syncPlayerPlacement(){
  if(media==null||playerCard==null)return;
  boolean scrubbing=railOwnsTouch||scrubPreview!=null||page!=HOME;
  long now=System.currentTimeMillis();
  int activityCount=bottomCount();
  boolean idle=CoverIdleEvent.inSlot(idleCalendarMode(),!scrubbing&&activityCount==0&&idleEventEligible(idleCalendarEvent,now),activityCount,scrubbing);
  boolean canShow=bottomMode()==CoverBottomSlot.NOW&&connected&&!closed&&!searching&&!scrubbing&&folder<0&&
   (!gridShowing()||gridHome.bottomSlotVisible())&&LabNotifications.unlocked(ctx);
  PickUpLaterBridge.watch(this,ctx,IdleStackSupport.queueChoice(prefs),canShow,activityCount);
  int choice=IdleStackSupport.resolve(this,prefs,canShow,activityCount,idle);
  PickUpLaterBridge.placement(idleExtra,choice);
  if(!canShow||activityCount>0||choice!=CoverIdleChoice.POCKET)hidePocketActions();
  idle=idle&&choice==CoverIdleChoice.EVENT;
  boolean extra=choice==CoverIdleChoice.PICK_UP_LATER||canShow&&activityCount==0&&(choice==CoverIdleChoice.POCKET||choice==CoverIdleChoice.BATTERY||choice==CoverIdleChoice.PIXEL);
  watchIdleBattery(canShow&&activityCount==0&&(idle||extra));
  if(extra&&choice==CoverIdleChoice.BATTERY&&coverIdleBattery==null)coverIdleBattery=WidgetStatus.battery(ctx);
  boolean show=canShow&&(activityCount>0||idle||extra);
  boolean entering=show&&media.getVisibility()!=VISIBLE;
  media.setVisibility(show?VISIBLE:GONE);
  if(!show){placeInnerPlayer(false);resetEventResize();collapseIdleEvent();if(extraTitle!=null&&(choice==CoverIdleChoice.POCKET||choice==CoverIdleChoice.PICK_UP_LATER)){extraTitle.setText("");extraDetail.setText("");}return;}
  if(extra){
   placeInnerPlayer(false);resetEventResize();collapseIdleEvent();
   if(eventCard!=null)eventCard.setVisibility(GONE);
   if(activityCard!=null)activityCard.setVisibility(GONE);
   playerCard.setVisibility(GONE);syncExtraCopy(choice,choice==CoverIdleChoice.POCKET?pocketPreview():null);
   IdleStackSupport.pillDetail(this,extraDetail,choice);
   media.setAccessibilityPaneTitle(IdleStackSupport.paneLabel(this,CoverIdleChoice.LABELS[choice],choice));
   if(entering)enterNowBar(0,dp(10));
   return;
  }
  if(idleExtra!=null)idleExtra.setVisibility(GONE);
  boolean wasEvent=eventCard!=null&&eventCard.getVisibility()==VISIBLE;
  if(idle){
   placeInnerPlayer(false);playerCard.setVisibility(GONE);
   if(activityCard!=null)activityCard.setVisibility(GONE);
   drawIdleEvent(idleCalendarEvent,now);
   if((entering||!wasEvent)&&!mediaDismissing)enterNowBar(0,dp(10));
   IdleStackSupport.pillDetail(this,eventTime,CoverIdleChoice.EVENT);
   media.setAccessibilityPaneTitle(IdleStackSupport.paneLabel(this,"Next event",CoverIdleChoice.EVENT));
   return;
  }
  if(eventCard!=null)eventCard.setVisibility(GONE);
  resetEventResize();collapseIdleEvent();restoreBottomSelection();
  int players=playableCount();
  WidgetLiveMedia.Snapshot current=bottomCard<players?playableCard(bottomCard):null;
  boolean play=current!=null;
  placeInnerPlayer(play&&innerHero()&&InnerHomeComposition.inlineMedia(screenDp(getWidth()),screenDp(getHeight())));
  playerCard.setVisibility(play?VISIBLE:GONE);
  if(play){if(activityCard!=null)activityCard.setVisibility(GONE);drawCoverPlayer(current);}
  else{
   SliverLiveActivity.Item item=liveCard(bottomCard-players);
   if(item==null)return;
   if(activityCard==null){
    activityCard=text("",14,palette.ink);activityCard.setGravity(Gravity.CENTER_VERTICAL);
    activityCard.setPadding(dp(13),0,dp(12),0);activityCard.setMaxLines(2);
    CoverFrost.bind(activityCard,frost,palette.base,palette.ink,dp(24),dp(1));
    media.addView(activityCard,new LinearLayout.LayoutParams(-1,dp(CoverNowBar.HEIGHT_DP)));
    SliverPress.control(activityCard,true,v->openPanel(GlanceStack.class));
   }
   String detail=!item.detail.isEmpty()?item.detail:item.percent>=0?item.percent+"%":"";
   activityCard.setText(item.label+(detail.isEmpty()?"":"\n"+detail));
   activityCard.setVisibility(VISIBLE);
  }
  if((entering||wasEvent)&&!mediaDismissing)enterNowBar(0,dp(10));
  media.setAccessibilityPaneTitle(bottomCount()>1?"Now Bar, "+(bottomCard+1)+" of "+bottomCount():"Now Bar");
 }
 private void openPlayingApp(WidgetLiveMedia.Snapshot state){
  android.media.session.MediaController player=WidgetLiveMedia.current(ctx,state.key);
  if(player==null)return;
  String pkg=player.getPackageName();
  Intent intent=ctx.getPackageManager().getLaunchIntentForPackage(pkg);
  if(intent!=null&&intent.getComponent()!=null&&pkg.equals(intent.getComponent().getPackageName())){
   intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   actions.open(intent,pkg);
  }else openPanel(WidgetMedia.class);
 }
 void updateMedia(){
  if(closed||!connected||safeStart)return;
  List<WidgetLiveMedia.Snapshot> next=LabNotifications.unlocked(ctx)?WidgetLiveMedia.coverSnapshots(ctx):Collections.emptyList();
  selectedBottomKey=CoverPlaybackPriority.select(bottomPlayers,next,dismissedMediaRuns,selectedBottomKey);
  bottomPlayers=next;
  if(bottomPlayers.isEmpty()){shownMedia=null;playerCard.removeAllViews();}
  syncPlayerPlacement();updateDockBounds();
  if(gridHome!=null)gridHome.updateNativeMedia();
 }
 private boolean bindMediaAppIcon(ImageView image,String key,int padding){
  android.media.session.MediaController controller=WidgetLiveMedia.current(ctx,key);
  if(controller==null)return false;
  String pkg=controller.getPackageName();
  for(Entry app:apps){
   if(app.component!=null&&pkg.equals(app.component.getPackageName())){
    DirectCoverGrid.Item item=new DirectCoverGrid.Item(app.key,app.title,pkg);
    image.setTag(app.key);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
    int inset=dp(padding);image.setPadding(inset,inset,inset,inset);
    loadGridIcon(item,image,28);return true;
   }
  }
  try{Drawable icon=ctx.getPackageManager().getApplicationIcon(pkg);if(icon==null)return false;image.setImageDrawable(icon);return true;}
  catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException unavailable){return false;}
 }
 private void drawCoverPlayer(WidgetLiveMedia.Snapshot state){
  boolean inline=inlinePlayer();if(state.sameCover(shownMedia)&&shownInline==inline)return;
  shownMedia=state;shownInline=inline;
  playerCard.removeAllViews();
  if(inline){drawInnerPlayer(state);return;}
  View strip=LayoutInflater.from(ctx).inflate(R.layout.widget_live_controls,playerCard,false);
  strip.setVisibility(VISIBLE);
  CoverFrost.bind(strip,frost,palette.base,palette.ink,dp(25),dp(1));
  playerCard.addView(strip,new LinearLayout.LayoutParams(-1,dp(CoverNowBar.HEIGHT_DP)));
  TextView title=strip.findViewById(R.id.widget_media_title),meta=strip.findViewById(R.id.widget_media_state);
  boolean titled=state.title!=null&&!state.title.isEmpty();
  String detail=titled&&state.artist!=null&&!state.artist.isEmpty()?state.artist:state.playing?"":"Paused";
  title.setText(titled?state.title:WidgetLiveMedia.coverAppLabel(ctx,state.key));title.setTextColor(palette.ink);
  meta.setText(detail);meta.setTextColor(palette.dim);meta.setVisibility(detail.isEmpty()?GONE:VISIBLE);
  SliverFonts.apply(title,650);SliverFonts.apply(meta,500);
  View track=strip.findViewById(R.id.widget_live_media);
  if(strip instanceof LinearLayout){
   ImageView artwork=new ImageView(ctx);
   artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
   artwork.setBackground(round(palette.field,18));
   artwork.setClipToOutline(true);
   artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   Drawable available=WidgetLiveMedia.coverArtwork(ctx,state.key,prefs.getBoolean(SliverLab.COVER_ARTWORK,true));
   if(available!=null)artwork.setImageDrawable(available);
   else if(!bindMediaAppIcon(artwork,state.key,4)){artwork.setImageResource(R.drawable.widget_player_play);artwork.setColorFilter(palette.ink);artwork.setPadding(dp(7),dp(7),dp(7),dp(7));}
   LinearLayout.LayoutParams thumb=new LinearLayout.LayoutParams(dp(34),dp(34));
   thumb.setMarginStart(dp(4));thumb.setMarginEnd(dp(5));
   LinearLayout shell=(LinearLayout)strip;
   shell.removeView(track);
   LinearLayout playback=new LinearLayout(ctx);playback.setOrientation(LinearLayout.VERTICAL);
   playback.setGravity(Gravity.CENTER_VERTICAL);
   playback.addView(track,new LinearLayout.LayoutParams(-1,dp(18)));
   meta.setVisibility(GONE); // Compact enough to share the same rail as Samsung's pill.
   LinearLayout keys=new LinearLayout(ctx);
   for(int id:new int[]{R.id.widget_media_prev,R.id.widget_media_toggle,R.id.widget_media_next,R.id.widget_media_dismiss}){
    View button=strip.findViewById(id);shell.removeView(button);
    int controls=(state.canPrevious?1:0)+(state.canToggle?1:0)+(state.canNext?1:0)+(!state.playing?1:0);
    keys.addView(button,new LinearLayout.LayoutParams(dp(controls>=4?27:34),dp(32)));
   }
   playback.addView(keys,new LinearLayout.LayoutParams(-1,dp(32)));
   shell.addView(artwork,0,thumb);
   shell.addView(playback,new LinearLayout.LayoutParams(0,-1,1));
   SliverPress.control(artwork,true,v->openPlayingApp(state));
   artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  }
  track.setContentDescription(detail.isEmpty()?title.getText():title.getText()+", "+detail);
  SliverPress.control(track,true,v->openPlayingApp(state));
  playerButton(strip,R.id.widget_media_prev,R.drawable.widget_player_previous,"Previous track","previous",state,state.canPrevious);
  playerButton(strip,R.id.widget_media_toggle,state.playing?R.drawable.widget_player_pause:R.drawable.widget_player_play,
   state.playing?"Pause":"Play","toggle",state,state.canToggle);
  playerButton(strip,R.id.widget_media_next,R.drawable.widget_player_next,"Next track","next",state,state.canNext);
  playerButton(strip,R.id.widget_media_dismiss,R.drawable.widget_player_dismiss,"Dismiss paused track","dismiss",state,!state.playing);
 }
 private void playerButton(View row,int id,int art,String title,String cmd,WidgetLiveMedia.Snapshot state,boolean show){
  ImageView button=row.findViewById(id);
  if(!show){button.setVisibility(GONE);return;}
  button.setImageResource(art);button.setColorFilter(id==R.id.widget_media_toggle?palette.ink:palette.dim);
  button.setContentDescription(title);button.setTooltipText(title);button.setVisibility(VISIBLE);
  if(android.os.Build.VERSION.SDK_INT>=30)button.setStateDescription(null);
  SliverPress.control(button,true,v->{
   if("dismiss".equals(cmd)){
    if(("media:"+state.key).equals(bottomKey(bottomCard)))dismissBottomCard(1);
   }else WidgetLiveMedia.coverAction(ctx,cmd,state.key);
  });
 }
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size,int color){
  TextView t=new TextView(ctx);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
  SliverFonts.apply(t,400);return t;
 }
 private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private void compactControl(LinearLayout row,int resource,int glyph,String label,Runnable run){
  if(resource==0){
   SliverGlyph v=new SliverGlyph(ctx,glyph,palette.accent);v.action(label,run);
   row.addView(v,new LinearLayout.LayoutParams(dp(34),dp(34)));
  }else{
   ImageView v=new ImageView(ctx);v.setImageResource(resource);v.setColorFilter(palette.accent);
   v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);v.setPadding(dp(7),dp(6),dp(7),dp(6));
   v.setBackgroundResource(R.drawable.widget_press_feedback);v.setContentDescription(label);v.setTooltipText(label);
   SliverPress.control(v,true,button->run.run());row.addView(v,new LinearLayout.LayoutParams(dp(40),dp(34)));
  }
 }
 private View clock(int surface){
  if(!prefs.getBoolean("widget_clock_enabled",true))return null;
  try{
   int style=CoverClockStyle.valid(prefs.getInt(CoverWidget.CLOCK_SKIN,0)),layout=CoverClockStyle.layout(style);
   View root=LayoutInflater.from(ctx).inflate(layout,null);LinearLayout content=root.findViewById(R.id.widget_cover_content);
   View header=content.getChildAt(0);content.removeView(header);
   header.setOnClickListener(v->openPanel(CoverTools.class));
   for(int id:new int[]{R.id.widget_clock,R.id.widget_date,R.id.widget_day_top,R.id.widget_day_bottom}){
    View part=header.findViewById(id);if(part!=null)part.setOnClickListener(v->openPanel(CoverTools.class));
   }
   View searchButton=header.findViewById(R.id.widget_search);
   if(searchButton!=null&&searchButton.getParent() instanceof LinearLayout)headerTools=(LinearLayout)searchButton.getParent();
   glanceTarget=header.findViewById(R.id.widget_agenda);
   for(int id:new int[]{R.id.widget_search,R.id.widget_list_scrub,R.id.widget_agenda,R.id.widget_battery,R.id.widget_battery_inline,
                        R.id.widget_quick_capture,R.id.widget_quick_tool}){
    View v=header.findViewById(id);if(v!=null)v.setVisibility(GONE);
   }
   int mode=CoverWidget.batteryMode(ctx);
   boolean inline=mode!=2&&CoverWidget.inlineBattery(ctx,true,layout);
   View gap=header.findViewById(R.id.widget_split_battery_gap);if(gap!=null)gap.setVisibility(inline?VISIBLE:GONE);
   if(mode!=2){
    TextView battery=header.findViewById(inline?R.id.widget_battery_inline:R.id.widget_battery);
    if(battery!=null){
     battery.setVisibility(VISIBLE);battery.setTextColor(palette.accent);
     battery(battery,inline);battery.setOnClickListener(v->battery(battery,inline));
    }
   }
   if(headerTools!=null){
    View battery=header.findViewById(R.id.widget_battery);
    headerTools.setVisibility(battery!=null&&battery.getParent()==headerTools&&battery.getVisibility()==VISIBLE?VISIBLE:GONE);
   }
   TextView date=header.findViewById(R.id.widget_date);if(date!=null)date.setTextColor(palette.accent);
   TextView time=header.findViewById(R.id.widget_clock);if(time!=null)time.setTextColor(palette.clock);
   for(int id:CoverClockStyle.tintExtras(style)){
    View v=header.findViewById(id);if(v instanceof TextView)((TextView)v).setTextColor(palette.clock);
   }
   DynamicClockDetails.preview(ctx,header,style,true,palette.accent,palette.light,null,-1);return header;
  }catch(RuntimeException ex){
   TextClock time=new TextClock(ctx);time.setTextSize(30);time.setTextColor(palette.clock);time.setFormat12Hour("h:mm");time.setFormat24Hour("HH:mm");return time;
  }
 }
 private void battery(TextView view,boolean inline){
  BatteryDisplay b=WidgetStatus.battery(ctx);boolean details=WidgetStatus.batteryDetails(ctx);
  view.setText(inline?b.inlineText():b.text(details));view.setContentDescription(b.description(details));
 }
 private Intent launch(ComponentName component){
  return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(component)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
 }
 private void go(Entry e){hideKeys();actions.open(launch(e.component),e.component.getPackageName());}
 void blocked(String message){
  if(gridShowing()){gridHome.message(message);return;}
  status.setText(message);status.setVisibility(VISIBLE);
 }
 private boolean allCoverApps(){return inner||prefs.getBoolean(CoverAllowlist.DIRECT_ALL,true);}
 private boolean coverFilter(){return !allCoverApps()&&prefs.getBoolean(CoverAllowlist.ENABLED,false);}
 private ArrayList<Entry> entries(List<DirectCoverCatalog.App> catalog,boolean pinsOnly){
  List<String> order=CoverFavoriteActions.read(prefs.getString("pins",""));
  Set<String> hidden=prefs.getStringSet("hidden_cover_packages",Collections.emptySet());
  Set<String> allowed=prefs.getStringSet(CoverAllowlist.PACKAGES,Collections.emptySet());
  boolean filter=coverFilter();
  HashMap<String,Entry> byPackage=new HashMap<>();
  org.json.JSONObject aliases=CoverAppNames.read(prefs);
  for(DirectCoverCatalog.App app:catalog){
   String pkg=app.component.getPackageName();
   boolean pinned=order.contains(app.component.flattenToString());
   if(pinsOnly&&!pinned||!CoverAllowlist.visible(filter,allowed,hidden,pkg,pinned)||(!pinned&&byPackage.containsKey(pkg)))continue;
   String title=CoverAppNames.title(aliases,app.component.flattenToString(),app.title);
   byPackage.put(pkg,new Entry(title,DirectOverlayPolicy.section(title),app.component,app.info));
  }
  ArrayList<Entry> found=new ArrayList<>(byPackage.values());
  Collator c=Collator.getInstance();c.setStrength(Collator.PRIMARY);
  found.sort((x,y)->{int diff=Integer.compare(DirectOverlayPolicy.order(x.group),DirectOverlayPolicy.order(y.group));return diff==0?c.compare(x.title,y.title):diff;});
  return found;
 }
 private void retryCoverApps(){
  if(closed||loading)return;
  appListFailed=false;loading=true;render();worker.submit(this::load);
 }
 private void load(){
  final List<DirectCoverCatalog.App> raw;
  try{raw=DirectCoverCatalog.readForCover(ctx);}
  catch(RuntimeException unavailable){
   main.post(()->{if(!closed){loading=false;appListFailed=true;render();}});
   return;
  }
  boolean all=allCoverApps();
  List<DirectCoverCatalog.App> eligible=raw;
  if(!all){
   eligible=new ArrayList<>();
   for(DirectCoverCatalog.App app:raw){
    if(Thread.currentThread().isInterrupted())return;
    if(DirectCoverDisplay.canLaunch(ctx,launch(app.component),1))eligible.add(app);
   }
  }
  if(!all&&!surfaceAvailable())return;
  if(!all)DirectCoverCatalog.remember(raw,eligible);
  final ArrayList<Entry> found=entries(eligible,false);
  main.post(()->{
   if(closed)return;
   ArrayList<String> before=new ArrayList<>();for(Entry e:apps)before.add(e.key+"\n"+e.title);
   ArrayList<String> after=new ArrayList<>();for(Entry e:found)after.add(e.key+"\n"+e.title);
   boolean changed=!before.equals(after);
   boolean completing=loading||appListFailed;
   loading=false;appListFailed=false;
   if(changed){apps.clear();apps.addAll(found);}
   if(changed||rows.isEmpty()||completing&&gridShowing()){
    int first=list.getFirstVisiblePosition();View top=list.getChildAt(0);int offset=top==null?0:top.getTop()-list.getPaddingTop();
    if(page==DRAWER&&scrubPreview==null&&drawerAnchor==null){
     drawerAnchor=active;drawerOffset=0;drawerFallback=false;
    }
    render();if(page==HOME&&!searching&&first>0)list.setSelectionFromTop(Math.min(first,Math.max(0,rows.size()-1)),offset);
   }else if(page==HOME&&!searching)status.setVisibility(GONE);
  });
 }
 private void addSection(char key,String label){
  starts.put(key,rows.size());rows.add(new Entry(label,key,null,null));
 }
 private void render(){
  rows.clear();starts.clear();
  String q=search.getText().toString();
  if(searching){
   CoverAppMatch.Query query=new CoverAppMatch.Query(q);
   if(!query.text.isEmpty()){
    for(Entry e:apps)if(!hiddenFromDrawer(e.component.getPackageName())&&rank(e,query)<CoverAppMatch.NONE)rows.add(e);
    rows.sort(Comparator.comparingInt(e->rank(e,query)));
   }
  }else if(page==DRAWER){
   for(Entry e:apps){
    if(hiddenFromDrawer(e.component.getPackageName()))continue;
    if(!DirectOverlayPolicy.previewIncludes(scrubPreview,e.group))continue;
    if(!starts.containsKey(e.group))addSection(e.group,e.group=='#'?"Other":String.valueOf(e.group));
    rows.add(e);
   }
   if(DirectOverlayPolicy.previewIncludes(scrubPreview,TOOLS)){
    addSection(TOOLS,"Sliver");
    rows.add(new Entry("Sliver Settings",TOOLS,null,null));
   }
  }else if(page==INBOX){
   if(LabNotifications.unlocked(ctx)&&LabNotifications.granted(ctx)&&prefs.getBoolean(SliverLab.WIDGET_NOTICES,false)){
    LinkedHashSet<String> notified=new LinkedHashSet<>();
    for(android.service.notification.StatusBarNotification n:LabNotifications.snapshot(ctx))notified.add(n.getPackageName());
    for(String pkg:notified){
     if(WidgetNoticeIndex.preview(ctx,pkg)==null)continue;
     Entry e=find(pkg);
     if(e==null){
      String label=pkg;
      try{PackageManager pm=ctx.getPackageManager();label=pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();}
      catch(PackageManager.NameNotFoundException|RuntimeException ignored){}
      e=new Entry(label,'#',new ComponentName(pkg,"Notification"),null);
     }
     rows.add(e);
    }
   }
  }else{
   if(folder>=0){
    addSection('*',folders.names[folder]);
    for(Entry e:apps)if(folders.members.get(folder).contains(e.component.getPackageName()))rows.add(e);
   }else{
   for(String pin:CoverFavoriteActions.read(prefs.getString("pins","")))for(Entry e:apps){
    if(!e.key.equals(pin))continue;
    if(!starts.containsKey('*'))starts.put('*',rows.size());
    rows.add(e);break;
   }
   }
  }
  refreshResultFrost(false);
  String answer=searching?CoverSearchMath.answer(q):null;
  boolean blankSearch=searching&&q.trim().isEmpty();
  String section=blankSearch?"Type an app name to find it.":page==INBOX?"Notifications":"";
  String empty=searching?"No matching apps. Try a shorter name or clear your search.":page==INBOX?
   !LabNotifications.granted(ctx)||!prefs.getBoolean(SliverLab.WIDGET_NOTICES,false)?"Turn on notifications in Sliver Settings.":"No notifications":"No cover apps available";
  boolean missingFavorite=!loading&&!appListFailed&&page==HOME&&!searching&&folder<0&&rows.isEmpty();
  emptyHome.setVisibility(missingFavorite?VISIBLE:GONE);
  if(missingFavorite){
   boolean hasPins=!prefs.getString("pins","").trim().isEmpty();
   emptyHeading.setText(hasPins?"Your Favorites aren’t available":"Make this space yours");
   emptyDetail.setText(hasPins?"Check your cover app filter or choose apps that can open here.":"Pin the apps you reach for most.");
  }
  boolean appSurface=searching||page!=INBOX;
  boolean retryApps=appSurface&&appListFailed&&rows.isEmpty()&&answer==null;
  boolean loadingApps=appSurface&&loading&&rows.isEmpty()&&answer==null;
  status.setText(answer!=null?answer:retryApps?"Couldn’t load apps. Tap to retry.":loadingApps?"Loading apps…":blankSearch?section:rows.isEmpty()?empty:section);
  status.setOnClickListener(retryApps?v->retryCoverApps():null);
  status.setClickable(retryApps);status.setFocusable(retryApps);
  status.setMinHeight(retryApps?dp(48):0);
  status.setVisibility(!missingFavorite&&(answer!=null||retryApps||loadingApps||
   blankSearch||rows.isEmpty()||!section.isEmpty())?VISIBLE:GONE);
  favoriteHeader.setVisibility(!searching&&page==HOME?VISIBLE:GONE);
  updateCoverDock();
  int previewInset=page==DRAWER&&scrubPreview!=null?dp(PREVIEW_INSET):0;
  list.setPadding(left&&!searching?dp(21):0,previewInset,left||searching?0:dp(20),!searching&&page==DRAWER?dp(2):0);
  rail.setVisibility(searching||(page!=HOME&&page!=DRAWER)||folder>=0?GONE:VISIBLE);
  groups.setVisibility(!searching&&page==HOME&&groups.getChildCount()>0?VISIBLE:GONE);
  syncGrid();
  if(inner){syncInnerComposition();actions.presentationChanged();}

  Character requested=page==DRAWER&&!searching&&scrubPreview==null?drawerAnchor:null;
  Character mounted=DirectOverlayPolicy.resolveAnchor(requested,starts.keySet());
  Integer selection=mounted==null?null:starts.get(mounted);
  int room=Math.max(list.getHeight(),getHeight()-getPaddingTop()-
   (coverDock.getVisibility()==VISIBLE?dockBottomPx+dp(DOCK_HEIGHT):getPaddingBottom()))-list.getPaddingBottom();
  int offset=selection==null?0:ScrubLanding.offset(drawerOffset,0,room,dp(52));
  int tail=0,jump=0,jumpOffset=0,expected=-1;
  drawerLeadPx=0;
  if(selection!=null){
   int[] heights=new int[rows.size()];for(int i=0;i<heights.length;i++)heights[i]=drawerRowHeight(rows.get(i));
   ScrubLanding.Prefix prefix=ScrubLanding.prefix(heights,selection,offset);
   tail=ScrubLanding.tail(room,offset,heights,selection);
   int removed=drawerFallback?prefix.first:0;
   if(removed>0)rows.subList(0,removed).clear();
   if(prefix.gap>0){
    drawerLeadPx=prefix.gap;rows.add(0,new Entry("",LANDING_SPACE,null,null));
   }
   int shift=(prefix.gap>0?1:0)-removed;
   if(shift!=0){
    Iterator<Map.Entry<Character,Integer>> it=starts.entrySet().iterator();
    while(it.hasNext()){Map.Entry<Character,Integer> sectionStart=it.next();
     if(sectionStart.getValue()<removed)it.remove();else sectionStart.setValue(sectionStart.getValue()+shift);
    }
   }
   expected=selection+shift;
   jump=drawerFallback?0:expected;
   jumpOffset=drawerFallback?-prefix.crop:offset;
  }
  active=mounted!=null?mounted:starts.isEmpty()?null:starts.keySet().iterator().next();
  rail.invalidate();adapter.notifyDataSetChanged();
  int generation=++drawerPositionGeneration;
  stopAnchorVerifier();
  if(drawerTail.getLayoutParams().height!=tail){drawerTail.getLayoutParams().height=tail;drawerTail.requestLayout();}
  list.setSelectionFromTop(jump,jumpOffset);
  if(expected>=0&&connected)verifyDrawerLanding(generation,expected,offset,jump,jumpOffset);
  list.post(this::updateFavoriteHeight);
 }
 private int drawerRowHeight(Entry e){
  if(e.component==null)return dp(e.group==TOOLS&&!e.title.equals("Sliver")?45:28);
  int standard=prefs.getBoolean("compact_rows",false)?WidgetViewport.COMPACT_ROW:WidgetViewport.STANDARD_ROW;
  return dp(AppIconSize.row(standard,AppIconSize.view(prefs,28)));
 }
 private void stopAnchorVerifier(){
  if(anchorVerifier!=null){
   android.view.ViewTreeObserver tree=list.getViewTreeObserver();
   if(tree.isAlive())tree.removeOnPreDrawListener(anchorVerifier);
   anchorVerifier=null;
  }
 }
 private void verifyDrawerLanding(int generation,int heading,int expectedTop,int jump,int jumpOffset){
  anchorVerifier=new android.view.ViewTreeObserver.OnPreDrawListener(){
   private int checks;
   @Override public boolean onPreDraw(){
    if(generation!=drawerPositionGeneration||closed||!connected||page!=DRAWER||searching||rail.dragging){
     stopAnchorVerifier();return true;
    }
    int nominal=heading-list.getFirstVisiblePosition();
    View target=nominal<0||nominal>=list.getChildCount()?null:list.getChildAt(nominal);
    if(target!=null&&ScrubLanding.matches(target.getTop(),expectedTop,dp(3))){
     stopAnchorVerifier();return true;
    }
    if(++checks<=2){
     if(target!=null)list.scrollListBy(target.getTop()-expectedTop);
     else list.setSelectionFromTop(jump,jumpOffset);
     list.postInvalidateOnAnimation();return true;
    }
    // Keep the rows that fit above the heading even if Samsung ignores a native jump.
    stopAnchorVerifier();
    if(!drawerFallback)list.post(()->{
     if(generation!=drawerPositionGeneration||!connected||page!=DRAWER||searching||rail.dragging)return;
     drawerFallback=true;render();
    });
    return true;
   }
  };
  list.getViewTreeObserver().addOnPreDrawListener(anchorVerifier);list.postInvalidateOnAnimation();
 }
 private int rank(Entry e,CoverAppMatch.Query q){
  int n=e.match.rank(q);
  return n==CoverAppMatch.NONE&&tags.matches(e.component.getPackageName(),q.text)?CoverAppMatch.TAG:n;
 }
 private void refreshResultFrost(boolean force){
  boolean visible=searching&&!rows.isEmpty();
  if(!force&&visible==resultFrostShown)return;
  resultFrostShown=visible;
  if(visible)CoverFrost.bind(list,frost,palette.base,palette.ink,dp(19),dp(1));
  else CoverFrost.unbind(list);
  list.setClipToOutline(visible);
 }
 private void refreshSearchFrost(boolean show){
  status.setPadding(show?dp(12):0,show?dp(7):0,show?dp(12):0,show?dp(7):0);
  if(!show){CoverFrost.unbind(status);CoverFrost.unbind(searchChrome);refreshResultFrost(true);return;}
  CoverFrost.bind(searchChrome,frost,palette.field,palette.ink,dp(17),dp(1));
  CoverFrost.bind(status,frost,palette.field,palette.ink,dp(15),dp(1));
  refreshResultFrost(true);
 }
 private void toggleSearch(boolean show){
  if(closed||searching==show)return;
  if(show){
   searchFrom=page;searchRow=list.getFirstVisiblePosition();
   View first=list.getChildAt(0);searchOffset=first==null?0:first.getTop()-list.getPaddingTop();
  }
  searchImeWasVisible=false;
  searching=show;page=show?HOME:searchFrom;folder=-1;scrubPreview=null;actionsRow.setVisibility(GONE);editing=null;
  if(!show){hideKeys();search.clearFocus();search.setText("");}
  searchChrome.setVisibility(show?VISIBLE:GONE);refreshSearchFrost(show);render();
  if(show){
   SliverMotion.panel(searchChrome);search.requestFocus();InputMethodManager ime=ctx.getSystemService(InputMethodManager.class);
   if(ime!=null)search.post(()->{if(searching&&connected)ime.showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);});
  }else{
   if(page==DRAWER&&drawerAnchor==null&&searchRow<rows.size())list.setSelectionFromTop(searchRow,searchOffset);
   requestFocus();
  }
 }
 private void hideKeys(){
  InputMethodManager ime=ctx.getSystemService(InputMethodManager.class);
  if(ime!=null)ime.hideSoftInputFromWindow(search.getWindowToken(),0);
 }
 @Override public boolean dispatchKeyEvent(KeyEvent event){
  if(event.getKeyCode()==KeyEvent.KEYCODE_BACK){
   if(quickSettings!=null){if(event.getAction()==KeyEvent.ACTION_UP)dismissQuick(null);return true;}
   if(agendaPopup!=null){if(event.getAction()==KeyEvent.ACTION_UP)dismissAgenda();return true;}
   if(noticePopup==null&&!searching&&pocketExpanded){if(event.getAction()==KeyEvent.ACTION_UP)togglePocketActions();return true;}
   if(noticePopup==null&&!searching&&PickUpLaterBridge.back(this,idleExtra,event))return true;
   if(noticePopup==null&&!searching&&eventExpanded){if(event.getAction()==KeyEvent.ACTION_UP)toggleIdleCalendarEvent();return true;}
   if(noticePopup==null&&!searching&&gridShowing()&&(gridHome.inDrawer()||gridHome.editing())){
    if(event.getAction()==KeyEvent.ACTION_UP){if(gridHome.inDrawer())gridHome.closeApps();else gridHome.endEdit();}
    return true;
   }
   if(noticePopup!=null||searching||page!=HOME||folder>=0){if(event.getAction()==KeyEvent.ACTION_UP){if(noticePopup!=null){if(!noticePopup.cancelReply())dismissNotices();}else if(searching)toggleSearch(false);else showPage(HOME);}return true;}
  }
  return super.dispatchKeyEvent(event);
 }
 boolean lightSurface(){return palette.light;}
 boolean showingHomeSurface(){return page==HOME&&!searching&&folder<0&&noticePopup==null&&agendaPopup==null&&quickSettings==null&&(!gridShowing()||!gridHome.inDrawer());}
 boolean hasBackTarget(){return !showingHomeSurface()||eventExpanded||pocketExpanded||PickUpLaterBridge.expandedHeight(idleExtra)>0;}
 boolean handleBack(){return hasBackTarget()&&dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_BACK));}
 void refreshInstalledApps(){if(!closed)worker.submit(this::load);}
 void refreshVisibleContent(){if(!closed&&connected){syncNoticeObserver();refreshNoticeRows();updateGlance(true);updateMedia();}}
 private boolean surfaceAvailable(){return InnerSurface.live(ctx);}
 private boolean innerHero(){return inner&&page==HOME&&!searching&&folder<0&&!gridShowing();}
 private int screenDp(int px){return Math.round(px/getResources().getDisplayMetrics().density);}
 private boolean inlinePlayer(){return innerPlayerSlot!=null&&media.getParent()==innerPlayerSlot;}
 private void syncInnerComposition(){
  if(!inner||favoriteHeader==null||list==null)return;
  int width=screenDp(getWidth()),height=screenDp(getHeight());
  boolean hero=innerHero()&&width>0;
  int gutter=hero?dp(Math.max(0,InnerHomeComposition.heroGutter(width)-InnerHomeComposition.gutter(width))):0;
  int top=hero?Math.max(0,dp(InnerHomeComposition.heroTop(width,height))-getPaddingTop()):0;
  int gap=hero?dp(InnerHomeComposition.favoritesGap(width,height)):0;
  if(favoriteHeader.getPaddingTop()!=top||favoriteHeader.getPaddingLeft()!=gutter||favoriteHeader.getPaddingBottom()!=gap)
   favoriteHeader.setPadding(gutter,top,gutter,gap);
  int start=(left&&!searching?dp(21):0)+gutter,end=(!left&&!searching?dp(20):0)+gutter;
  int preview=page==DRAWER&&scrubPreview!=null?dp(PREVIEW_INSET):0;
  int bottom=hero?dp(8):page==DRAWER&&!searching?dp(2):0;
  if(list.getPaddingLeft()!=start||list.getPaddingRight()!=end||list.getPaddingTop()!=preview||list.getPaddingBottom()!=bottom)
   list.setPadding(start,preview,end,bottom);
 }
 private int innerPlayerWidth(){return Math.min(dp(320),Math.max(dp(246),getWidth()-getPaddingLeft()-getPaddingRight()-favoriteHeader.getPaddingLeft()-favoriteHeader.getPaddingRight()));}
 private void placeInnerPlayer(boolean inline){
  if(!inner||innerPlayerSlot==null||(!connected&&!inline))return;
  if(inline&&inlinePlayer()){ViewGroup.LayoutParams lp=media.getLayoutParams();int width=innerPlayerWidth();if(lp.width!=width){lp.width=width;media.setLayoutParams(lp);}return;}
  if(inline==inlinePlayer()||!(media.getParent() instanceof ViewGroup))return;
  ((ViewGroup)media.getParent()).removeView(media);
  if(inline){innerPlayerSlot.addView(media,new FrameLayout.LayoutParams(innerPlayerWidth(),dp(98),Gravity.START));innerPlayerSlot.setVisibility(VISIBLE);}
  else{innerPlayerSlot.setVisibility(GONE);addView(media,rail==null?getChildCount():indexOfChild(rail),new FrameLayout.LayoutParams(dp(CoverNowBar.WIDTH_DP),dp(54),Gravity.BOTTOM|Gravity.LEFT));}
 }
 private void drawInnerPlayer(WidgetLiveMedia.Snapshot state){
  LinearLayout shell=new LinearLayout(ctx);shell.setGravity(Gravity.CENTER_VERTICAL);shell.setClipChildren(false);
  playerCard.addView(shell,new LinearLayout.LayoutParams(-1,dp(98)));
  ImageView art=new ImageView(ctx);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setBackground(round(palette.field,12));art.setClipToOutline(true);
  Drawable artwork=WidgetLiveMedia.coverArtwork(ctx,state.key,prefs.getBoolean(SliverLab.COVER_ARTWORK,true));
  if(artwork!=null)art.setImageDrawable(artwork);else if(!bindMediaAppIcon(art,state.key,20)){art.setImageResource(R.drawable.widget_player_play);art.setPadding(dp(23),dp(23),dp(23),dp(23));art.setColorFilter(palette.ink);}
  LinearLayout.LayoutParams thumb=new LinearLayout.LayoutParams(dp(88),dp(88));thumb.setMarginEnd(dp(14));shell.addView(art,thumb);SliverPress.control(art,true,v->openPlayingApp(state));
  LinearLayout copy=new LinearLayout(ctx);copy.setOrientation(LinearLayout.VERTICAL);copy.setGravity(Gravity.CENTER_VERTICAL);shell.addView(copy,new LinearLayout.LayoutParams(0,-1,1));
  TextView title=text(state.title==null||state.title.isEmpty()?WidgetLiveMedia.coverAppLabel(ctx,state.key):state.title,16,palette.ink);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);SliverFonts.apply(title,600);copy.addView(title);SliverPress.control(title,true,v->openPlayingApp(state));
  if(state.artist!=null&&!state.artist.trim().isEmpty()){TextView artist=text(state.artist,12,palette.dim);artist.setSingleLine(true);artist.setEllipsize(TextUtils.TruncateAt.END);copy.addView(artist);}
  LinearLayout controls=new LinearLayout(ctx);copy.addView(controls);
  if(state.canPrevious)compactControl(controls,R.drawable.widget_player_previous,0,"Previous",()->WidgetLiveMedia.coverAction(ctx,"previous",state.key));
  if(state.canToggle)compactControl(controls,state.playing?R.drawable.widget_player_pause:R.drawable.widget_player_play,0,state.playing?"Pause":"Play",()->WidgetLiveMedia.coverAction(ctx,"toggle",state.key));
  if(state.canNext)compactControl(controls,R.drawable.widget_player_next,0,"Next",()->WidgetLiveMedia.coverAction(ctx,"next",state.key));
 }
 void resetForReturn(){
  hidePocketActions();
  if(searching)toggleSearch(false);
  scrubPreview=null;drawerAnchor=null;drawerFallback=false;drawerOffset=0;rail.dragging=false;railOwnsTouch=false;rail.useSide(left);rail.stopMotion();
  list.setAlpha(1);favoriteHeader.setAlpha(1);showPage(HOME);
  if(gridHome!=null)gridHome.resetHome();
  requestFocus();
 }
 void dispose(){if(!closed){closed=true;hideKeys();main.removeCallbacksAndMessages(null);worker.shutdownNow();}}
 private final class Adapter extends BaseAdapter {
  public int getCount(){return rows.size();}
  public Entry getItem(int i){return rows.get(i);}
  public long getItemId(int i){return i;}
  public boolean areAllItemsEnabled(){return false;}
  public boolean isEnabled(int i){Entry e=getItem(i);return e.component!=null||e.group==TOOLS&&!e.title.equals("Sliver");}
  public int getViewTypeCount(){return 4;}
  public int getItemViewType(int i){Entry e=getItem(i);return e.group==LANDING_SPACE?3:e.component!=null?1:e.group==TOOLS&&!e.title.equals("Sliver")?2:0;}
  public View getView(int pos,View convert,ViewGroup parent){
   Entry e=getItem(pos);
   if(e.group==LANDING_SPACE){
    View space=convert==null?new Space(ctx):convert;
    space.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);space.setLayoutParams(new AbsListView.LayoutParams(-1,drawerLeadPx));return space;
   }
   if(getItemViewType(pos)==2){
    LinearLayout tool=new LinearLayout(ctx);tool.setGravity(Gravity.CENTER_VERTICAL);
    tool.setLayoutParams(new AbsListView.LayoutParams(-1,dp(45)));
    SliverGlyph icon=new SliverGlyph(ctx,e.title.equals("Sliver Settings")?SliverGlyph.SETTINGS:SliverGlyph.RECENTS,palette.ink);
    tool.addView(icon,new LinearLayout.LayoutParams(dp(31),dp(37)));
    TextView name=text(e.title,15,palette.ink);name.setPadding(dp(11),0,0,0);tool.addView(name);
    return tool;
   }
   if(e.component==null){
    View group=convert==null?LayoutInflater.from(ctx).inflate(R.layout.widget_cover_section,parent,false):convert;
    TextView t=group.findViewById(R.id.widget_app_label);
    group.setTag(e.group);t.setText(e.title);t.setTextColor(palette.accent);t.setAccessibilityHeading(true);
    SliverFonts.apply(t,500);return group;
   }
   View row=convert==null?LayoutInflater.from(ctx).inflate(R.layout.widget_app_row,parent,false):convert;
   boolean favorite=!searching&&page==HOME&&isFavoriteRow(pos),compact=prefs.getBoolean("compact_rows",false);
   int iconDp=favorite?AppIconSize.favorite(prefs):AppIconSize.view(prefs,28);
   int rowDp=compact?WidgetViewport.COMPACT_ROW:WidgetViewport.STANDARD_ROW;
   if(favorite){
    int pins=CoverFavoriteActions.read(prefs.getString("pins","")).size();
    int available=(int)(getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density)-40;
    rowDp=WidgetViewport.favoriteRowHeight(available,pins,prefs.getBoolean("widget_clock_enabled",true),
      compact,glanceTarget.getVisibility()==VISIBLE);
   }else if(!searching&&page==HOME)rowDp=WidgetViewport.continuousAppRowHeight(rowDp,true,prefs.getBoolean(CoverCards.ROOMY_CONTINUOUS,false));
   rowDp=AppIconSize.row(rowDp,iconDp);
   int measured=favorite&&folder<0&&favoriteHeightPx>0?favoriteHeightPx:dp(rowDp);
   row.setLayoutParams(new AbsListView.LayoutParams(-1,measured));
   ((ViewGroup)row).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
   ImageView img=row.findViewById(R.id.widget_app_icon);
   int iconPx=Math.min(dp(iconDp),Math.max(dp(16),measured-dp(4)));img.getLayoutParams().width=iconPx;img.getLayoutParams().height=iconPx;
   String iconKey=e.key+":"+iconDp;img.setTag(iconKey);img.setImageDrawable(null);
   Drawable d=icons.get(iconKey);if(d!=null)setIcon(img,d);else requestIcon(e,iconDp,iconKey);
   TextView name=row.findViewById(R.id.widget_app_label);name.setText(e.title);name.setTextColor(palette.ink);SliverFonts.apply(name,400);
   View alert=row.findViewById(R.id.widget_app_notice);
   TextView from=row.findViewById(R.id.widget_notice_app),message=row.findViewById(R.id.widget_notice_preview);
   String preview=notice(e);boolean show=preview!=null;
   from.setText(e.title);from.setTextColor(palette.ink);from.setVisibility(rowDp>=37?VISIBLE:GONE);
   message.setText(preview);message.setTextColor(SliverTheme.mix(palette.ink,palette.accent,48));
   alert.setVisibility(show?VISIBLE:GONE);alert.setOnClickListener(null);alert.setClickable(false);
   View noticeText=(View)from.getParent();
   noticeText.setContentDescription(show?e.title+": "+preview:null);
   noticeText.setOnClickListener(show?v->tapNoticePreview(e,preview,row):null);noticeText.setClickable(show);noticeText.setFocusable(show);
   TextView expand=row.findViewById(R.id.widget_notice_chevron);
   expand.setTextColor(palette.accent);expand.getLayoutParams().width=dp(44);
   expand.setImportantForAccessibility(show?IMPORTANT_FOR_ACCESSIBILITY_YES:IMPORTANT_FOR_ACCESSIBILITY_NO);
   expand.setContentDescription(show?"Expand "+e.title+" notifications":null);
   expand.setOnClickListener(show?v->expandNotice(e,row):null);expand.setClickable(show);expand.setFocusable(show);
   boolean showName=rowNameVisible(pos)&&!show;name.setVisibility(showName?VISIBLE:GONE);
   row.findViewById(R.id.widget_app_open_space).setVisibility(showName?GONE:VISIBLE);
   row.setContentDescription(e.title);return row;
  }
 }
 private void setIcon(ImageView view,Drawable d){
  Drawable.ConstantState state=d.getConstantState();view.setImageDrawable(state==null?d:state.newDrawable(getResources()).mutate());
 }
 private void requestIcon(Entry e,int iconDp,String iconKey){
  if(closed||!pending.add(iconKey))return;
  worker.submit(()->{
   Drawable result=coverIcon(e,iconDp);
   main.post(()->{
    pending.remove(iconKey);if(closed||result==null)return;icons.put(iconKey,result);
    for(int i=0;i<list.getChildCount();i++){
     View row=list.getChildAt(i);if(!(row instanceof LinearLayout))continue;
     View image=row.findViewById(R.id.widget_app_icon);
     if(image instanceof ImageView&&iconKey.equals(image.getTag()))setIcon((ImageView)image,result);
    }
   });
  });
 }
 private Drawable coverIcon(Entry e,int iconDp){
  try{if(iconSource==null){
   iconSource=new SystemIcons(ctx);
   if(palette.light&&DesignEditions.paper(prefs.getInt(SliverTheme.SURFACE_KEY,0)))iconSource.setCoverOutlineInk(palette.ink);
  }
  return iconSource.coverRowDrawable(e.component,e.info,iconDp);}
  catch(RuntimeException ignored){return null;}
 }
 private int getPaddingOuterLeft(){return getPaddingLeft();}
 private int getPaddingOuterRight(){return getPaddingRight();}
 private void layoutRail(){
  FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)rail.getLayoutParams();
  boolean onLeft=rail.onLeft;
  int inset=onLeft?getPaddingLeft():getPaddingRight();
  int viewport=getWidth()>0?getWidth():getResources().getDisplayMetrics().widthPixels;
  int width=ThumbArc.drawWidth(viewport,inset,getResources().getDisplayMetrics().density);
  int gravity=Gravity.TOP|(onLeft?Gravity.LEFT:Gravity.RIGHT);
  if(p.gravity==gravity&&p.width==width&&(onLeft?p.leftMargin:p.rightMargin)==-inset)return;
  p.width=width;p.gravity=gravity;
  p.leftMargin=onLeft?-inset:0;p.rightMargin=onLeft?0:-inset;
  rail.setLayoutParams(p);
 }
 private ArrayList<Character> railLetters(){
  LinkedHashSet<Character> keys=new LinkedHashSet<>();keys.add('*');
  for(Entry app:apps)if(!hiddenFromDrawer(app.component.getPackageName()))keys.add(app.group);
  keys.add(TOOLS);
  return new ArrayList<>(keys);
 }
 private final class Rail extends View {
  private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
  private boolean dragging,onLeft=left;
  private float bendStrength,fingerSlot;
  private android.animation.ValueAnimator straighten;
  private int previousPage,previousRow,previousOffset,heldTop,heldSpan;
  private Character previousAnchor,lastPreview;
  private boolean previousFallback;
  private int previousAnchorOffset;
  private List<Character> heldLetters;
  Rail(){super(ctx);setFocusable(true);setContentDescription("A to Z app scrub. Last stop: Sliver tools.");}
  private int bottom(boolean sideLeft){
   int limit=Math.max(1,getHeight()-dp(sideLeft?17:28)-(sideLeft?leftCameraGap:rightCameraGap));
   return sideLeft&&coverDock.getVisibility()==VISIBLE?CoverDockPolicy.railBottom(limit,
    DirectCoverOverlay.this.getHeight(),getTop(),dockBottomPx,dp(DOCK_HEIGHT),dp(7)):limit;
  }
  private int bottom(){return bottom(onLeft);}
  private int top(){return DirectOverlayPolicy.railTop(getHeight(),bottom(),dp(205));}
  private void useSide(boolean sideLeft){
   if(onLeft==sideLeft)return;
   onLeft=sideLeft;layoutRail();invalidate();
  }
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);if(!dragging&&page!=DRAWER&&bendStrength<=0)return;
   List<Character> choices=heldLetters==null?railLetters():heldLetters;
   int n=choices.size(),index=0,start=dragging?heldTop:top();if(n<1)return;
   float step=(dragging?heldSpan:Math.max(1,bottom()-start))/(float)n;
   float size=Math.max(dp(7),Math.min(dp(12),step*.76f));
   float viewport=DirectCoverOverlay.this.getWidth(),density=getResources().getDisplayMetrics().density;
   float radius=ThumbArc.badgeRadius(viewport,density);
   float edgeInset=(onLeft?getPaddingOuterLeft():getPaddingOuterRight())+dp(onLeft==left?10:-12);
   float peak=Math.min(ThumbArc.reach(viewport,density,curve),Math.max(0,getWidth()-edgeInset-2*radius-dp(10)));
   float railOpacity=dragging||page==DRAWER?1:ScrubArc.visibility(bendStrength);
   float shape=dragging?1:ScrubArc.curve(bendStrength);
   float chipX=0,chipY=0;String chipLetter=null;
   ink.setTextAlign(Paint.Align.CENTER);ink.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
   for(char k:choices){
    boolean here=active!=null&&k==active;
    float proximity=ThumbArc.falloff(index-fingerSlot,n,curve);
    float x=ThumbArc.position(onLeft,getWidth(),edgeInset,proximity*shape*peak);
    float line=start+(index+.5f)*step;
    ink.setColor(palette.railColor(here,proximity));
    ink.setAlpha(Math.round(255*railOpacity));ink.setTextSize(here&&emphasis?size*1.10f:size);
    String mark=k=='*'?"★":k==TOOLS?"°":String.valueOf(k);
    c.drawText(mark,x,line-(ink.ascent()+ink.descent())*.5f,ink);
    if(here&&emphasis&&(dragging||shape>0)){
     chipX=x+(onLeft?1:-1)*(radius+dp(10));chipY=line;chipLetter=mark;
    }
    index++;
   }
   if(chipLetter!=null){
    ink.setColor(palette.ink);ink.setAlpha(Math.round(255*shape));c.drawCircle(chipX,chipY,radius,ink);
    ink.setColor(palette.base);ink.setAlpha(Math.round(255*shape));ink.setTextSize(radius*1.12f);
    c.drawText(chipLetter,chipX,chipY-(ink.ascent()+ink.descent())*.5f,ink);
   }
  }
  private void stopMotion(){
   if(straighten!=null){straighten.cancel();straighten=null;}
   bendStrength=0;invalidate();
  }
  private void releaseMotion(){
   if(!android.animation.ValueAnimator.areAnimatorsEnabled()){stopMotion();if(page==HOME)useSide(left);return;}
   if(straighten!=null)straighten.cancel();
   straighten=android.animation.ValueAnimator.ofFloat(bendStrength,0f);
   straighten.setDuration(188);
   straighten.setInterpolator(new android.view.animation.PathInterpolator(.17f,.72f,.25f,1f));
   straighten.addUpdateListener(v->{bendStrength=(Float)v.getAnimatedValue();postInvalidateOnAnimation();});
   straighten.addListener(new android.animation.AnimatorListenerAdapter(){
    @Override public void onAnimationEnd(android.animation.Animator ended){
     if(bendStrength==0f&&!dragging&&page==HOME)useSide(left);
    }
   });
   straighten.start();
  }
  private void revealRows(boolean home,float alpha){
   if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
   list.animate().cancel();
   list.setAlpha(alpha);
   list.animate().alpha(1).setDuration(138).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
   if(home){
    favoriteHeader.animate().cancel();favoriteHeader.setAlpha(.86f);
    favoriteHeader.animate().alpha(1).setDuration(138).start();
   }
  }
  private void preview(char key){
   if(active!=null&&active==key&&((key=='*'&&page==HOME)||scrubPreview!=null))return;
   Character prior=active;int from=page;
   page=key=='*'?HOME:DRAWER;folder=-1;scrubPreview=page==DRAWER?key:null;
   actionsRow.setVisibility(GONE);render();active=key;
   if(from!=page)revealRows(page==HOME,.84f);
   if(haptics&&(prior==null||prior!=key))CoverHaptics.tick(this);
   invalidate();
  }
  private void commit(char key){
   int seen=dp(PREVIEW_INSET);
   if(dragging&&scrubPreview!=null&&scrubPreview==key){
    for(int i=0;i<list.getChildCount();i++){
     View row=list.getChildAt(i);
     if(Character.valueOf(key).equals(row.getTag())){seen=row.getTop();break;}
    }
   }
   dragging=false;heldLetters=null;scrubPreview=null;lastPreview=null;
   page=key=='*'?HOME:DRAWER;drawerFallback=false;drawerOffset=seen;
   drawerAnchor=page==DRAWER?key:null;folder=-1;render();
   releaseMotion();
   setContentDescription(keyName(key)+". Drag to jump.");
   invalidate();
  }
  private void cancel(){
   dragging=false;heldLetters=null;scrubPreview=null;lastPreview=null;page=previousPage;
   drawerAnchor=previousAnchor;drawerFallback=previousFallback;drawerOffset=previousAnchorOffset;render();
   if(page==DRAWER&&drawerAnchor==null)list.setSelectionFromTop(previousRow,previousOffset);
   releaseMotion();
  }
  boolean beginsAt(float x,float y,boolean sideLeft){
   float edge=sideLeft?x:DirectCoverOverlay.this.getWidth()-x;
   int padding=sideLeft?getPaddingOuterLeft():getPaddingOuterRight();
   // Both existing outer gutters are scrub targets. Do not steal the icon
   // column on the side without the configured list padding.
   int listInset=sideLeft?list.getPaddingLeft():list.getPaddingRight();
   return getHeight()>0&&edge>=0&&edge<padding+listInset&&y>=0&&y<=bottom(sideLeft)+dp(5);
  }
  void handle(MotionEvent e,float localY){
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){
    cancelSwipeSpring();stopAnchorVerifier();gestureReady=false;swiping=false;
    previousPage=page;previousAnchor=drawerAnchor;previousFallback=drawerFallback;previousAnchorOffset=drawerOffset;lastPreview=null;
    previousRow=list.getFirstVisiblePosition();
    View first=list.getChildAt(0);previousOffset=first==null?0:first.getTop()-list.getPaddingTop();
    stopMotion();heldLetters=railLetters();heldTop=top();heldSpan=Math.max(1,bottom()-heldTop);dragging=true;bendStrength=1;
   }
   if(!dragging)return;
   if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){cancel();return;}
   float y=localY-heldTop;int count=heldLetters.size();
   fingerSlot=DirectOverlayPolicy.railSlot(y,heldSpan,count);
   char key=heldLetters.get(DirectOverlayPolicy.letterAt(y,heldSpan,count));
   if(action==MotionEvent.ACTION_UP){commit(DirectOverlayPolicy.releasedLetter(lastPreview,key));performClick();}
   else if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE){lastPreview=key;preview(key);}
   postInvalidateOnAnimation();
  }
  @Override public boolean performClick(){super.performClick();return true;}
  private boolean moveLetter(int direction){
   if(gridShowing()||searching||(page!=HOME&&page!=DRAWER)||folder>=0)return false;
   List<Character> letters=railLetters();
   int at=active==null?-1:letters.indexOf(active);
   int next=ScrubKeyboard.destination(letters.size(),at,direction);
   if(next<0)return false;
   char target=letters.get(next);commit(target);
   if(haptics)CoverHaptics.tick(this);
   announceForAccessibility(keyName(target));return true;
  }
  private String keyName(char key){return key=='*'?"Favorites":key==TOOLS?"Sliver tools":key=='#'?"Other apps":"Letter "+key;}
  @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
   super.onInitializeAccessibilityNodeInfo(info);
   List<Character> letters=railLetters();
   int at=active==null?-1:letters.indexOf(active);
   if(ScrubKeyboard.destination(letters.size(),at,-1)>=0)
    info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x352001,"Previous section"));
   if(ScrubKeyboard.destination(letters.size(),at,1)>=0)
    info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x352002,"Next section"));
  }
  @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
   if(action==0x352001||action==0x352002)return moveLetter(action==0x352001?-1:1);
   return super.performAccessibilityAction(action,args);
  }
  @Override public boolean onKeyDown(int key,KeyEvent e){
   if(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN)
    return moveLetter(key==KeyEvent.KEYCODE_DPAD_DOWN?1:-1)||super.onKeyDown(key,e);
   return super.onKeyDown(key,e);
  }
 }
}
