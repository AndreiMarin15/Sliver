package me.arc.sliver;

import me.arc.sliver.appearance.ScrubBackdrop;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.navigation.CoverCards;
import me.arc.sliver.navigation.CoverSearchMath;
import me.arc.sliver.navigation.NavigationRetirement;
import me.arc.sliver.navigation.ScrollCardGesture;
import me.arc.sliver.navigation.ScrollCardSurface;
import me.arc.sliver.navigation.ScrubArc;
import me.arc.sliver.navigation.ScrubMotion;
import me.arc.sliver.navigation.ScrubPreferences;
import me.arc.sliver.navigation.ThumbArc;
import me.arc.sliver.notifications.NoticeSheet;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.widget.WidgetStatus;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

/** Direct touch overlay for cards and lists; the stock widget still owns its scroll. */
public class CardScrub extends Activity {
 static final String KEYS="cover_scrub_keys",COUNTS="cover_scrub_counts",CURRENT="cover_scrub_current";
 static final String PREVIEW_LABELS="cover_scrub_labels";
 static final String PREVIEW_COMPONENTS="cover_scrub_components";
 private static final int ROWS=CoverCards.PREVIEW_ROWS;
 private ScrubPalette palette;
 private int ink,dim;
 private String keys;
 private String[] names,components,railLabels;
 private int[] counts;
 private int id,selected,accent,surface;
 private TextView letter,caption,overflow,actionStatus;
 private SliverGlyph searchButton;
 private LinearLayout groupStatus,bodyPanel;
 private View clockHeader;
 private TextView clockBattery;
 private boolean clockBatteryInline,batteryListening;
 private final android.content.BroadcastReceiver batteryChanges=new android.content.BroadcastReceiver(){
  @Override public void onReceive(android.content.Context context,Intent intent){
   if(Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction()))updateClockBattery();
  }
 };
 private android.widget.EditText search;
 private FrameLayout searchField;
 private TextView clearSearch,mathAnswer;
 private boolean searching;
 private final java.util.ArrayList<BrowserApp> searchInventory=new java.util.ArrayList<>();
 private final TextView[] apps=new TextView[ROWS];
 private final ImageView[] icons=new ImageView[ROWS];
 private final LinearLayout[] rows=new LinearLayout[ROWS];
 private final java.util.HashMap<Integer,Drawable[]> groups=new java.util.HashMap<>();
 private java.util.concurrent.ExecutorService iconWorker;
 private java.util.concurrent.Future<?> iconTask;
 private SystemIcons iconSource;
 private int pendingIcons=-1;
 private LinearLayout appRows;
 private long lastSwap;
 private int previewRows;
 private Rail rail;
 private TextView cardPrevious,cardNext,cardSwipeHint,cardSwipeStatus;
 private float cardSwipeProgress;
 private LinearLayout railCanvas;
 private boolean leftRail;
 private int curveStrength;
 private boolean scrubHaptics,scrubEmphasis;
 private boolean closing,pickerEnabled,browsing,dragging,scrollCards,quietEntry,quickEntry;
 private int active;
 private boolean directEntry;
 private java.util.Map<String,java.util.ArrayList<BrowserApp>> inventory;
 private java.util.concurrent.ExecutorService inventoryWorker;
 private ListView browserList;
 private View tailSpace;
 private int[] continuousStarts;
 private java.util.ArrayList<BrowserApp> continuousRows;
 private final android.util.SparseArray<String> continuousHeadings=new android.util.SparseArray<>();
 private int listScrollState=android.widget.AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
 private BrowserAdapter browserAdapter;
 private NoticeSheet browserNotice;
 private boolean observingBrowserNotices;
 private final Runnable browserNoticeChange=new Runnable(){public void run(){
  if(!observingBrowserNotices||isFinishing()||isDestroyed())return;
  if(browserNotice!=null)browserNotice.refresh();
  if(browserAdapter!=null)browserAdapter.notifyDataSetChanged();
 }};
 private final android.util.LruCache<String,Drawable> browserIcons=new android.util.LruCache<>(48);
 private final java.util.HashSet<String> pendingBrowserIcons=new java.util.HashSet<>();
 private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  directEntry=this instanceof DirectCoverHome;
  if(directEntry&&!((DirectCoverHome)this).onCover()){finish();return;}
  id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
  keys=getIntent().getStringExtra(KEYS);counts=getIntent().getIntArrayExtra(COUNTS);
  AppWidgetManager mgr=AppWidgetManager.getInstance(this);
  AppWidgetProviderInfo info=mgr==null?null:mgr.getAppWidgetInfo(id);
  if(!directEntry)NavigationRetirement.apply(this);
  else{keys=CoverCards.PIN_GROUP;counts=new int[]{0};getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}

  android.content.SharedPreferences p=getSharedPreferences("sliver",MODE_PRIVATE);
  boolean cards=!directEntry&&p.getBoolean(CoverCards.ENABLED,false);
  scrollCards=!directEntry&&!cards&&p.getBoolean(CoverCards.SCROLL_CARDS,false);
  quietEntry=directEntry||this instanceof QuickCardScrub;
  quickEntry=directEntry||(quietEntry&&getIntent().getBooleanExtra("sliver_quick_entry",false));
  if(quietEntry){
   if(!directEntry&&(cards||scrollCards||!p.getBoolean(CoverCards.LIST_SCRUB,false)
      ||(quickEntry&&!p.getBoolean(CoverCards.QUICK_EDGE,false)))){finish();return;}
   getWindow().setWindowAnimations(0);
   if(Build.VERSION.SDK_INT>=34){
    overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,0,0);
    overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE,0,0);
   }
  }
  if(!directEntry&&(info==null||!new ComponentName(this,FlexWidget.class).equals(info.provider)||(!cards&&!scrollCards&&!p.getBoolean(CoverCards.LIST_SCRUB,false))
    ||keys==null||!keys.matches("[*]?[A-Z#]{1,27}")||counts==null||counts.length!=keys.length()
    ||(keys.startsWith(CoverCards.PIN_GROUP)&&(!quietEntry||!p.getBoolean(CoverCards.SCRUB_FAVORITES,false))))){
   finish();return;
  }
  selected=Math.max(0,Math.min(keys.length()-1,state==null?getIntent().getIntExtra(CURRENT,0):state.getInt("active")));
  browsing=!cards;
  leftRail=browsing&&!scrollCards&&p.getBoolean(CoverExtras.LEFT_RAIL,false);
  active=selected;
  pickerEnabled=cards&&p.getBoolean(CoverCards.PICKER,true);
  String[] payload=getIntent().getStringArrayExtra(PREVIEW_LABELS);
  names=payload!=null&&payload.length==keys.length()*ROWS?payload:null;
  String[] iconPayload=getIntent().getStringArrayExtra(PREVIEW_COMPONENTS);
  components=iconPayload!=null&&iconPayload.length==keys.length()*ROWS?iconPayload:null;
  railLabels=new String[keys.length()];
  for(int i=0;i<keys.length();i++)railLabels[i]=String.valueOf(keys.charAt(i));
  surface=SliverTheme.surface(p.getInt(SliverTheme.SURFACE_KEY,0));
  palette=ScrubPalette.resolve(surface,p.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),
   p.getInt(SliverTheme.COVER_KEY,0),p.getInt(SliverTheme.OPACITY_KEY,100),quickEntry);
  accent=palette.accent;ink=palette.ink;dim=palette.dim;
  curveStrength=ScrubPreferences.clampCurve(p.getInt(ScrubPreferences.CURVE,ScrubPreferences.DEFAULT_CURVE));
  scrubHaptics=p.getBoolean(ScrubPreferences.HAPTICS,true);
  scrubEmphasis=p.getBoolean(ScrubPreferences.EMPHASIS,true);
  build();
  if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
   android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,new android.window.OnBackInvokedCallback(){
    public void onBackInvoked(){goBack();}
   });
  if(browsing)loadBrowser();
 }
 @Override protected void onSaveInstanceState(Bundle out){
  super.onSaveInstanceState(out);out.putInt("active",browsing?active:selected);
 }
 @Override protected void onStart(){
  super.onStart();
  if(browsing&&getSharedPreferences("sliver",MODE_PRIVATE).getBoolean(SliverLab.WIDGET_NOTICES,false)){
   getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
   observingBrowserNotices=true;
   LabNotifications.observe(browserNoticeChange);
   if(browserAdapter!=null)browserAdapter.notifyDataSetChanged();
  }
  if(clockBattery!=null&&CoverWidget.batteryMode(this)==0){
   updateClockBattery();
   android.content.IntentFilter filter=new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED);
   if(Build.VERSION.SDK_INT>=33)registerReceiver(batteryChanges,filter,RECEIVER_NOT_EXPORTED);
   else registerReceiver(batteryChanges,filter);
   batteryListening=true;
  }
 }
 @Override protected void onResume(){
  super.onResume();
  if(browsing)WidgetNoticeIndex.onCoverVisible();
 }
 @Override protected void onStop(){
  if(observingBrowserNotices){LabNotifications.forget(browserNoticeChange);observingBrowserNotices=false;}
  if(browserNotice!=null){browserNotice.close();browserNotice=null;}
  if(batteryListening){unregisterReceiver(batteryChanges);batteryListening=false;}
  super.onStop();
 }
 @Override protected void onDestroy(){
  if(iconTask!=null)iconTask.cancel(true);
  if(iconWorker!=null)iconWorker.shutdownNow();
  if(inventoryWorker!=null)inventoryWorker.shutdownNow();
  super.onDestroy();
 }
 private TextView text(String value,int size,int color){
  TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(color);
  v.setGravity(Gravity.CENTER);SliverFonts.apply(v,400);v.setIncludeFontPadding(false);return v;
 }
 private TextView button(String text,String description,final Runnable call){
  TextView v=text(text,13,accent);v.setContentDescription(description);v.setFocusable(true);
  android.util.TypedValue attr=new android.util.TypedValue();
  if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true))v.setForeground(getDrawable(attr.resourceId));
  v.setOnClickListener(new View.OnClickListener(){public void onClick(View ignored){call.run();}});return v;
 }
 private SliverGlyph scrubControl(int icon,String label,Runnable action){
  SliverGlyph v=new SliverGlyph(this,icon,accent);v.circle(0,0x24ffffff);v.action(label,action);return v;
 }
 private View coverClock(){
  SharedPreferences p=getSharedPreferences("sliver",MODE_PRIVATE);
  if(!p.getBoolean("widget_clock_enabled",true))return null;
  int style=CoverClockStyle.valid(p.getInt(CoverWidget.CLOCK_SKIN,0)),layout=CoverClockStyle.layout(style);
  View cover=getLayoutInflater().inflate(layout,null);
  LinearLayout content=cover.findViewById(R.id.widget_cover_content);
  View header=content.getChildAt(0);content.removeView(header);
  int[] off={R.id.widget_search,R.id.widget_list_scrub,R.id.widget_agenda,R.id.widget_battery,R.id.widget_battery_inline};
  for(int viewId:off){View child=header.findViewById(viewId);if(child!=null)child.setVisibility(View.GONE);}
  if(CoverWidget.batteryMode(this)!=2){
   clockBatteryInline=CoverWidget.inlineBattery(this,true,layout);
   clockBattery=header.findViewById(clockBatteryInline?R.id.widget_battery_inline:R.id.widget_battery);
   if(clockBattery!=null){
    clockBattery.setVisibility(View.VISIBLE);clockBattery.setTextColor(accent);
    clockBattery.setOnClickListener(new View.OnClickListener(){public void onClick(View view){updateClockBattery();}});
    updateClockBattery();
   }
  }
  ((TextView)header.findViewById(R.id.widget_date)).setTextColor(SliverTheme.whiteClock(surface)?palette.clock:accent);
  View splitGap=header.findViewById(R.id.widget_split_battery_gap);
  if(splitGap!=null)splitGap.setVisibility(clockBatteryInline&&clockBattery!=null?View.VISIBLE:View.GONE);
  if(palette.light||SliverTheme.whiteClock(surface)||p.getBoolean(SliverTheme.TINT_KEY,false)){
   ((TextView)header.findViewById(R.id.widget_clock)).setTextColor(palette.clock);
   for(int viewId:CoverClockStyle.tintExtras(style)){
    View child=header.findViewById(viewId);if(child instanceof TextView)((TextView)child).setTextColor(SliverTheme.whiteClock(surface)?palette.clock:accent);
   }
  }
  DynamicClockDetails.preview(this,header,style,p.getBoolean("widget_clock_enabled",true),accent,palette.light,null,-1);
  return header;
 }
 private void updateClockBattery(){
  if(clockBattery==null)return;
  BatteryDisplay value=WidgetStatus.battery(this);
  boolean details=WidgetStatus.batteryDetails(this);
  clockBattery.setText(clockBatteryInline?value.inlineText():value.text(details));
  clockBattery.setContentDescription(value.description(details));
 }
 private void build(){
  FrameLayout canvas=new FrameLayout(this);
  ScrubBackdrop.attachPalette(CardScrub.this,canvas,palette,quickEntry);
  canvas.setPadding(dp(12),dp(10),dp(12),dp(10));
  if(Build.VERSION.SDK_INT>=30)canvas.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){
   public android.view.WindowInsets onApplyWindowInsets(View view,android.view.WindowInsets inset){
    android.graphics.Insets i=inset.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
    view.setPadding(i.left+dp(12),i.top+dp(10),i.right+dp(12),i.bottom+dp(10));return inset;
   }
  });
  LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
  card.setPadding(dp(5),dp(5),dp(5),dp(8));
  card.setAccessibilityPaneTitle("Browse app groups");
  LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
  TextView label=text(browsing?"All Apps":"Browse by Letter",16,accent);
  label.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
  label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);label.setAccessibilityHeading(true);
  heading.addView(label,new LinearLayout.LayoutParams(0,dp(48),1));
  if(browsing){
   searchButton=scrubControl(SliverGlyph.SEARCH,"Search all apps",new Runnable(){public void run(){showSearch(!searching);}});
   heading.addView(searchButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
  }
  heading.addView(scrubControl(SliverGlyph.SETTINGS,"Sliver settings",new Runnable(){public void run(){openSettings();}}),
   new LinearLayout.LayoutParams(dp(48),dp(48)));
  heading.addView(scrubControl(SliverGlyph.CLOSE,directEntry?"Close to Samsung cover":browsing?"Back to Favorites":"Close without jumping",new Runnable(){public void run(){goBack();}}),
   new LinearLayout.LayoutParams(dp(48),dp(48)));
  if(!quickEntry)card.addView(heading);
  clockHeader=coverClock();
  if(clockHeader!=null)card.addView(clockHeader,new LinearLayout.LayoutParams(-1,-2));
  if(quickEntry)card.addView(heading);
  actionStatus=text("",12,ink);actionStatus.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  actionStatus.setVisibility(View.GONE);actionStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  card.addView(actionStatus,new LinearLayout.LayoutParams(-1,-2));
  if(browsing){
   search=new android.widget.EditText(this);search.setSingleLine(true);search.setTextSize(16);search.setTextColor(ink);search.setHintTextColor(dim);
   search.setHint("Apps, tags, or math");search.setContentDescription("Search apps, tags, or math");
   search.setPaddingRelative(dp(12),0,dp(12),0);search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
   search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
   android.graphics.drawable.GradientDrawable field=new android.graphics.drawable.GradientDrawable();
   field.setColor(palette.field);field.setCornerRadius(dp(12));search.setBackground(field);
   searchField=new FrameLayout(this);
   searchField.addView(search,new FrameLayout.LayoutParams(-1,-1));
   clearSearch=button("×","Clear search",new Runnable(){public void run(){
    search.setText("");search.requestFocus();
    android.view.inputmethod.InputMethodManager ime=getSystemService(android.view.inputmethod.InputMethodManager.class);
    if(ime!=null)ime.showSoftInput(search,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
   }});
   clearSearch.setTextSize(21);clearSearch.setVisibility(View.GONE);
   searchField.addView(clearSearch,new FrameLayout.LayoutParams(dp(48),-1,Gravity.END|Gravity.CENTER_VERTICAL));
   searchField.setVisibility(View.GONE);card.addView(searchField,new LinearLayout.LayoutParams(-1,dp(48)));
   mathAnswer=text("",20,accent);mathAnswer.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   mathAnswer.setPadding(dp(12),0,0,0);mathAnswer.setVisibility(View.GONE);
   mathAnswer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   card.addView(mathAnswer,new LinearLayout.LayoutParams(-1,dp(43)));
   search.setOnEditorActionListener(new TextView.OnEditorActionListener(){
    public boolean onEditorAction(TextView field,int action,android.view.KeyEvent event){
     if(!searching||action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
     if(event!=null&&event.getAction()!=android.view.KeyEvent.ACTION_UP)return true;
     String q=WidgetSearch.normalize(search.getText().toString());
     android.view.inputmethod.InputMethodManager ime=getSystemService(android.view.inputmethod.InputMethodManager.class);
     if(ime!=null)ime.hideSoftInputFromWindow(search.getWindowToken(),0);
     if(!q.isEmpty()&&mathAnswer.getVisibility()!=View.VISIBLE&&inventory!=null&&browserAdapter.getCount()==1){
      BrowserApp match=browserAdapter.getItem(0);
      if(match!=null)launchBrowserApp(match);
     }
     return true;
    }
   });
   search.addTextChangedListener(new android.text.TextWatcher(){
    public void beforeTextChanged(CharSequence s,int start,int count,int after){}
    public void onTextChanged(CharSequence s,int start,int before,int count){
     boolean hasText=s.length()>0;
     clearSearch.setVisibility(hasText?View.VISIBLE:View.GONE);
     search.setPaddingRelative(dp(12),0,dp(hasText?52:12),0);
     if(searching)showSearchResults();
    }
    public void afterTextChanged(android.text.Editable e){}
   });
  }
  LinearLayout center=new LinearLayout(this){
   @Override protected void dispatchDraw(Canvas c){
    super.dispatchDraw(c);
    if(rail==null||rail.getVisibility()!=View.VISIBLE)return;
    int restore=c.save();
    c.translate(getPaddingLeft(),rail.getTop());
    rail.drawInk(c,getWidth()-getPaddingLeft()-getPaddingRight(),rail.getHeight());
    c.restoreToCount(restore);
   }
  };railCanvas=center;center.setGravity(Gravity.CENTER_VERTICAL);
  // The rail belongs at the physical right edge, even if app labels are RTL.
  center.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  int height=getResources().getConfiguration().screenHeightDp;
  int availableDp=Math.max(0,height-(pickerEnabled?147:96)-(clockHeader==null?0:70));
  previewRows=Math.min(ROWS,Math.max(1,(availableDp-54)/38));
  LinearLayout panel=scrollCards?new ScrollCardSurface(this,new ScrollCardSurface.Step(){
   public void move(int amount){if(!searching)CardScrub.this.move(active+amount,true);}
   public void preview(float progress){showCardSwipe(progress);}
  }):new LinearLayout(this);bodyPanel=panel;panel.setOrientation(LinearLayout.VERTICAL);panel.setGravity(browsing?Gravity.TOP:Gravity.CENTER_VERTICAL);
  if(scrollCards){
   android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();
   frame.setColor(palette.field);frame.setCornerRadius(dp(18));
   panel.setBackground(frame);panel.setPadding(dp(11),dp(5),dp(10),dp(7));
  }else panel.setPadding(leftRail?dp(10):0,0,leftRail?0:dp(10),0);
  LinearLayout status=new LinearLayout(this);groupStatus=status;status.setGravity(Gravity.CENTER_VERTICAL);
  letter=text("",15,accent);letter.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));SliverFonts.apply(letter,600);
  letter.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  status.addView(letter,new LinearLayout.LayoutParams(dp(36),dp(34)));
  caption=text("",13,ink);caption.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  caption.setPadding(dp(9),0,0,0);caption.setSingleLine(true);caption.setEllipsize(TextUtils.TruncateAt.END);
  status.addView(caption,new LinearLayout.LayoutParams(0,dp(36),1));
  if(scrollCards){
   cardPrevious=button("‹","Previous letter card",new Runnable(){public void run(){move(active-1,true);}});
   cardNext=button("›","Next letter card",new Runnable(){public void run(){move(active+1,true);}});
   cardPrevious.setTextSize(23);cardNext.setTextSize(23);
   status.addView(cardPrevious,new LinearLayout.LayoutParams(dp(42),dp(44)));
   status.addView(cardNext,new LinearLayout.LayoutParams(dp(42),dp(44)));
  }
  panel.addView(status,new LinearLayout.LayoutParams(-1,dp(scrollCards?44:36)));
  appRows=new LinearLayout(this);appRows.setOrientation(LinearLayout.VERTICAL);
  for(int i=0;i<ROWS;i++){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
   ImageView icon=new ImageView(this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
   icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);icons[i]=icon;
   int iconSize=AppIconSize.view(this,29);row.addView(icon,new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
   TextView item=text("",15,ink);item.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   item.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);item.setSingleLine(true);item.setEllipsize(TextUtils.TruncateAt.END);
   item.setPadding(dp(10),0,0,0);apps[i]=item;rows[i]=row;
   row.addView(item,new LinearLayout.LayoutParams(0,-1,1));
   row.setVisibility(View.GONE);appRows.addView(row,new LinearLayout.LayoutParams(-1,dp(AppIconSize.row(38,iconSize))));
  }
  panel.addView(appRows,new LinearLayout.LayoutParams(-1,-2));
  overflow=text("",11,dim);overflow.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  overflow.setPadding(dp(3),0,0,0);
  overflow.setSingleLine(true);overflow.setEllipsize(TextUtils.TruncateAt.END);
  panel.addView(overflow,new LinearLayout.LayoutParams(-1,dp(18)));
  if(browsing){
   browserList=new ListView(this);browserList.setDivider(null);browserList.setDividerHeight(0);
   if(getSharedPreferences("sliver",MODE_PRIVATE).getBoolean(CoverCards.GENTLE_FLING,false))
    browserList.setFriction(android.view.ViewConfiguration.getScrollFriction()*1.85f);
   browserList.setVerticalScrollBarEnabled(false);browserList.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
   browserAdapter=new BrowserAdapter();
   if(quietEntry){
    tailSpace=new android.widget.Space(this);
    tailSpace.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1,0));
    browserList.addFooterView(tailSpace,null,false);
    browserList.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
     public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){updateTailSpace();}
    });
    browserList.setOnScrollListener(new android.widget.AbsListView.OnScrollListener(){
     public void onScrollStateChanged(android.widget.AbsListView list,int state){
      listScrollState=state;if(state!=SCROLL_STATE_IDLE)trackListLetter(list.getFirstVisiblePosition());
     }
     public void onScroll(android.widget.AbsListView list,int first,int visible,int total){
      if(listScrollState!=SCROLL_STATE_IDLE)trackListLetter(first);
     }
    });
   }
   browserList.setAdapter(browserAdapter);browserList.setVisibility(View.GONE);
   browserList.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener(){
    public void onItemClick(android.widget.AdapterView<?> parent,View row,int index,long itemId){
     if(index<0||index>=browserAdapter.getCount())return;
     BrowserApp app=browserAdapter.getItem(index);
     if(app==null)return;
     launchBrowserApp(app);
    }
   });
   browserList.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener(){
    public boolean onItemLongClick(android.widget.AdapterView<?> parent,View row,int index,long itemId){
     if(index<0||index>=browserAdapter.getCount())return false;
     BrowserApp app=browserAdapter.getItem(index);if(app==null)return false;
     CoverSearchTags.edit(CardScrub.this,app.component.getPackageName(),app.name,new Runnable(){
      public void run(){if(searching)showSearchResults();}
     });return true;
    }
   });
   panel.addView(browserList,new LinearLayout.LayoutParams(-1,0,1));
  }
  rail=new Rail();
  if(leftRail)center.addView(rail,new LinearLayout.LayoutParams(dp(51),-1));
  center.addView(panel,new LinearLayout.LayoutParams(0,-1,1));
  if(!leftRail)center.addView(rail,new LinearLayout.LayoutParams(dp(scrollCards?54:51),-1));
  card.addView(center,new LinearLayout.LayoutParams(-1,0,1));
  if(scrollCards){
   LinearLayout cues=new LinearLayout(this);cues.setGravity(Gravity.CENTER_VERTICAL);
   cardSwipeHint=text("Swipe across a card",11,dim);
   cardSwipeHint.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   cardSwipeHint.setSingleLine(true);cardSwipeHint.setEllipsize(TextUtils.TruncateAt.END);
   cues.addView(cardSwipeHint,new LinearLayout.LayoutParams(0,-1,1));
   cardSwipeStatus=text("",12,accent);cardSwipeStatus.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
   cardSwipeStatus.setMinWidth(dp(72));cardSwipeStatus.setSingleLine(true);
   cues.addView(cardSwipeStatus,new LinearLayout.LayoutParams(-2,-1));
   card.addView(cues,new LinearLayout.LayoutParams(-1,dp(27)));
  }
  if(pickerEnabled){
   TextView picker=button("Tap A–Z instead","Open the tap-only alphabet picker",new Runnable(){public void run(){commit(null);}});
   LinearLayout.LayoutParams bottom=new LinearLayout.LayoutParams(-1,dp(44));bottom.topMargin=dp(7);card.addView(picker,bottom);
  }
  canvas.addView(card,new FrameLayout.LayoutParams(-1,-1));
  setContentView(canvas);showSelected();if(!quietEntry)SliverMotion.page(card,true);
 }
 @Override public void finish(){
  super.finish();
  if(quietEntry&&Build.VERSION.SDK_INT<34)overridePendingTransition(0,0);
 }
 @Override public void onBackPressed(){goBack();}
 private void goBack(){if(searching)showSearch(false);else finish();}
 private void openSettings(){
  if(directEntry){
   Intent settings=new Intent(this,WidgetSettings.class)
     .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
   if(DirectCoverDisplay.launch(this,settings,1))finish();else settingsUnavailable();
   return;
  }
  Intent intent=new Intent(this,WidgetSettings.class).putExtra(WidgetSettings.FROM_COVER,true)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_TASK_ON_HOME);
  try{
   android.view.Display display=Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
   int displayId=display==null?android.view.Display.INVALID_DISPLAY:display.getDisplayId();
   if(displayId==android.view.Display.DEFAULT_DISPLAY)startActivity(intent);
   else{
    android.app.ActivityManager manager=getSystemService(android.app.ActivityManager.class);
    if(displayId==android.view.Display.INVALID_DISPLAY||manager==null||!manager.isActivityStartAllowedOnDisplay(this,displayId,intent)){
     settingsUnavailable();return;
    }
    android.app.ActivityOptions options=android.app.ActivityOptions.makeBasic();options.setLaunchDisplayId(displayId);startActivity(intent,options.toBundle());
   }
   finish();
  }catch(RuntimeException denied){settingsUnavailable();}
 }
 private void settingsUnavailable(){
  actionStatus.setText("Settings can’t open here.");actionStatus.setVisibility(View.VISIBLE);
 }
 private Intent directApp(ComponentName c){
  return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(c)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
 }
 private void launchBrowserApp(BrowserApp app){
  if(directEntry){
   if(DirectCoverDisplay.launch(this,directApp(app.component),1)){
    Recents.record(getSharedPreferences("sliver",MODE_PRIVATE),app.component.getPackageName());finish();
   }else{actionStatus.setText("This app can’t open on the cover.");actionStatus.setVisibility(View.VISIBLE);}
   return;
  }
  startActivity(new Intent(this,WidgetLaunch.class)
   .putExtra("component",app.component.flattenToString()).putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id));
  finish();
 }
 private void showSearch(boolean open){
  if(search==null||searching==open)return;
  searching=open;dragging=false;selected=active;
  if(scrollCards&&cardSwipeStatus!=null)((View)cardSwipeStatus.getParent()).setVisibility(open?View.GONE:View.VISIBLE);
  actionStatus.setVisibility(View.GONE);
  searchButton.symbol(open?SliverGlyph.CLOSE:SliverGlyph.SEARCH);
  searchButton.setContentDescription(open?"Close search":"Search all apps");
  searchButton.setTooltipText(open?"Close search":"Search all apps");
  searchField.setVisibility(open?View.VISIBLE:View.GONE);if(!open)mathAnswer.setVisibility(View.GONE);
  if(clockHeader!=null)clockHeader.setVisibility(open?View.GONE:View.VISIBLE);
  groupStatus.setVisibility(open||quietEntry?View.GONE:View.VISIBLE);
  if(open)rail.releaseRail();
  rail.setVisibility(open?View.GONE:View.VISIBLE);
  bodyPanel.setPadding(scrollCards?dp(11):!open&&leftRail?dp(10):0,scrollCards?dp(5):0,open||leftRail?0:dp(10),scrollCards?dp(7):0);
  android.view.inputmethod.InputMethodManager ime=getSystemService(android.view.inputmethod.InputMethodManager.class);
  if(open){
   showSearchResults();search.requestFocus();
   if(ime!=null)search.post(new Runnable(){public void run(){
    if(searching)ime.showSoftInput(search,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
   }});
  }else{
   if(ime!=null)ime.hideSoftInputFromWindow(search.getWindowToken(),0);
   search.setText("");search.clearFocus();searchButton.requestFocus();showSelected();jumpBrowserToTop(false);
  }
 }
 private void showSearchResults(){
  String q=WidgetSearch.normalize(search.getText().toString());
  java.util.ArrayList<BrowserApp> matches=new java.util.ArrayList<>();
  // The source is already locale-sorted. Keep that order within each matching tier.
  for(BrowserApp app:searchInventory)if(app.normalized.startsWith(q))matches.add(app);
  if(!q.isEmpty()){
   for(BrowserApp app:searchInventory)if(!app.normalized.startsWith(q)&&app.normalized.contains(q))matches.add(app);
   CoverSearchTags tags=new CoverSearchTags(this);
   for(BrowserApp app:searchInventory)if(!app.normalized.contains(q)&&tags.matches(app.component.getPackageName(),q))matches.add(app);
  }
  String answer=CoverSearchMath.answer(search.getText().toString());
  mathAnswer.setText(answer==null?"":"= "+answer);mathAnswer.setVisibility(answer==null?View.GONE:View.VISIBLE);
  appRows.setVisibility(View.GONE);
  browserAdapter.visible=matches;updateTailSpace();browserAdapter.notifyDataSetChanged();
  browserList.setVisibility(View.VISIBLE);browserList.setSelectionFromTop(0,0);
  overflow.setText(inventory==null?"Loading apps…":"No matching apps.");
  overflow.setVisibility(answer==null&&(inventory==null||matches.isEmpty())?View.VISIBLE:View.GONE);
 }
 private void showSelected(){
  if(searching){showSearchResults();return;}

  char k=keys.charAt(selected);
  letter.setText(k=='*'?"★":railLabels[selected]);
  int n=Math.max(0,counts[selected]);
  String section=groupPrefix(k)+n+(n==1?" app":" apps");
  caption.setText(section);
  int shown=0;
  for(int i=0;i<ROWS;i++){
   String name=names!=null&&i<previewRows?names[selected*ROWS+i]:null;
   boolean present=!TextUtils.isEmpty(name);
   apps[i].setText(present?name:"");rows[i].setVisibility(present?View.VISIBLE:View.GONE);
   if(present)shown++;
  }
  if(shown==0&&n>0){overflow.setText("Names unavailable");overflow.setVisibility(View.VISIBLE);}
  else if(n>shown){overflow.setText("+"+(n-shown)+" more");overflow.setVisibility(View.VISIBLE);}
  else overflow.setVisibility(View.GONE);
  rail.setContentDescription((k=='*'?"Favorites":k=='#'?"Other":"Letter "+railLabels[selected])+", "+n+(n==1?" app.":" apps.")+
    " Drag to choose; activate to jump"+(pickerEnabled?", or use the tap-only picker.":"."));
  if(scrollCards){
   rail.setContentDescription("Letter "+railLabels[selected]+", "+n+" apps. Swipe or use scroll actions to change letters.");
   cardPrevious.setEnabled(selected>0);cardPrevious.setAlpha(selected>0?1f:.34f);
   boolean forward=selected+1<keys.length();
   cardNext.setEnabled(forward);cardNext.setAlpha(forward?1f:.34f);
   showCardSwipe(0f);
  }
  rail.repaint();
  if(!browsing||dragging||inventory==null){paintIcons();requestIcons();}
  else for(int i=0;i<ROWS;i++)icons[i].setImageDrawable(null);
  if(browsing){
   boolean showingList=!dragging&&inventory!=null;
   // The continuous list already labels every section. Show the preview heading only
   // while the rail preview replaces those rows (or before the list is ready).
   if(quietEntry)groupStatus.setVisibility(showingList?View.GONE:View.VISIBLE);
   appRows.setVisibility(showingList?View.GONE:View.VISIBLE);
   browserList.setVisibility(showingList?View.VISIBLE:View.GONE);
   if(!dragging&&inventory==null){overflow.setText("Loading apps…");overflow.setVisibility(View.VISIBLE);}
   else if(showingList){
    int available=browserApps(railLabels[active]).size();
    caption.setText(groupPrefix(k)+available+(available==1?" app":" apps"));
    boolean empty=quietEntry&&continuousRows!=null?continuousRows.isEmpty():available==0;
    overflow.setText(quietEntry?"No cover apps available":"No apps in this group");overflow.setVisibility(empty?View.VISIBLE:View.GONE);
   }
  }
 }
 private void showCardSwipe(float progress){
  if(!scrollCards||cardSwipeStatus==null)return;
  int target=active+(progress>0?1:progress<0?-1:0);
  if(searching||target<0||target>=keys.length())progress=0;
  cardSwipeProgress=progress;
  String current=keys.charAt(active)=='#'?"#":railLabels[active];
  String status=progress==0f?current+"  ·  "+(active+1)+"/"+keys.length():current+"  →  "+railLabels[target];
  String hint=progress==0f?"Swipe across a card":progress>0?"Next letter":"Previous letter";
  if(!status.contentEquals(cardSwipeStatus.getText()))cardSwipeStatus.setText(status);
  if(!hint.contentEquals(cardSwipeHint.getText()))cardSwipeHint.setText(hint);
  if(rail!=null)rail.repaint();
 }
 private static String groupPrefix(char letter){
  return letter=='*'?"Favorites · ":letter=='#'?"Other · ":"";
 }
 private void move(int next,boolean tick){
  if(next<0||next>=keys.length()||next==selected)return;
  if(scrollCards){
   selected=next;commit(String.valueOf(keys.charAt(selected)));
   if(tick&&scrubHaptics)rail.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
   return;
  }
  if(browsing)dragging=true;
  selected=next;showSelected();
  long now=android.os.SystemClock.uptimeMillis();
  if(now-lastSwap>=88){lastSwap=now;SliverMotion.content(appRows);}
  if(tick&&scrubHaptics)rail.performHapticFeedback(Build.VERSION.SDK_INT>=34?HapticFeedbackConstants.SEGMENT_FREQUENT_TICK:HapticFeedbackConstants.CLOCK_TICK);
 }
 private void paintIcons(){
  Drawable[] loaded=groups.get(selected);
  for(int i=0;i<ROWS;i++)icons[i].setImageDrawable(loaded==null?null:loaded[i]);
 }
 private void requestIcons(){
  if(components==null||pendingIcons==selected||groups.containsKey(selected))return;
  final int group=selected;pendingIcons=group;
  if(iconTask!=null)iconTask.cancel(true);
  if(iconWorker==null)iconWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
  iconTask=iconWorker.submit(new Runnable(){public void run(){
   try{
    if(iconSource==null)iconSource=new SystemIcons(CardScrub.this);
    final Drawable[] data=new Drawable[ROWS];
    for(int i=0;i<previewRows;i++){
     if(Thread.currentThread().isInterrupted())return;
     String raw=components[group*ROWS+i];if(raw==null)continue;
     ComponentName app=ComponentName.unflattenFromString(raw);if(app==null)continue;
     try{
      data[i]=iconSource.drawable(app,null);
      if(data[i]==null)data[i]=getPackageManager().getActivityIcon(app);
     }catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException unavailable){}
    }
    if(Thread.currentThread().isInterrupted())return;
    runOnUiThread(new Runnable(){public void run(){
     if(isFinishing()||isDestroyed())return;
     groups.put(group,data);
     if(pendingIcons==group)pendingIcons=-1;
     if(selected==group)paintIcons();
    }});
   }catch(RuntimeException ignored){}
  }});
 }
 private void commit(String key){
  if(closing)return;
  if(browsing){
   active=selected;dragging=false;showSelected();jumpBrowserToTop(true);return;
  }
  closing=true;
  Intent nav=new Intent(this,WidgetPageNav.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
   .putExtra("nav",key==null?"index":"letter");
  if(key!=null)nav.putExtra("letter",key);
  sendBroadcast(nav);finish();
 }
 private void cancelBrowserDrag(){
  if(browsing&&dragging){dragging=false;selected=active;showSelected();}
 }

 private static final class BrowserApp {
  final ComponentName component;
  final ResolveInfo resolved;
  final String name,normalized;
  BrowserApp(ComponentName component,ResolveInfo resolved,String name){
   this.component=component;this.resolved=resolved;this.name=name;this.normalized=WidgetSearch.normalize(name);
  }
 }
 private void loadBrowser(){
  inventoryWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
  inventoryWorker.submit(new Runnable(){public void run(){
   java.util.Map<String,java.util.ArrayList<BrowserApp>> found;
   try{found=readBrowser();}
   catch(RuntimeException unavailable){found=java.util.Collections.emptyMap();}
   final java.util.Map<String,java.util.ArrayList<BrowserApp>> completed=found;
   runOnUiThread(new Runnable(){public void run(){
    if(isFinishing()||isDestroyed())return;
    inventory=completed;
    if(directEntry){
     StringBuilder letters=new StringBuilder(CoverCards.PIN_GROUP);
     for(char c='A';c<='Z';c++)if(completed.containsKey(String.valueOf(c)))letters.append(c);
     if(completed.containsKey("#"))letters.append('#');
     if(browserApps("*").isEmpty()&&letters.length()>1)letters.deleteCharAt(0);
     keys=letters.toString();counts=new int[keys.length()];railLabels=new String[keys.length()];
     for(int i=0;i<keys.length();i++){railLabels[i]=String.valueOf(keys.charAt(i));counts[i]=browserApps(railLabels[i]).size();}
     selected=active=0;
    }
    for(java.util.Map.Entry<String,java.util.ArrayList<BrowserApp>> group:completed.entrySet())
     if(!CoverCards.PIN_GROUP.equals(group.getKey()))searchInventory.addAll(group.getValue());
    final java.text.Collator sort=java.text.Collator.getInstance();sort.setStrength(java.text.Collator.PRIMARY);
    searchInventory.sort(new java.util.Comparator<BrowserApp>(){public int compare(BrowserApp a,BrowserApp b){return sort.compare(a.name,b.name);}});
    showSelected();if(!searching)jumpBrowserToTop(false);
   }});
  }});
 }
 private java.util.Map<String,java.util.ArrayList<BrowserApp>> readBrowser(){
  SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  boolean only=prefs.getBoolean(CoverAllowlist.ENABLED,false);
  java.util.Set<String> allowed=prefs.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet());
  java.util.Set<String> hidden=prefs.getStringSet("hidden_cover_packages",java.util.Collections.<String>emptySet());
  String[] pinOrder=prefs.getString("pins","").split("\n");
  java.util.HashSet<String> pins=new java.util.HashSet<>(java.util.Arrays.asList(pinOrder));
  java.util.LinkedHashMap<String,BrowserApp> byPackage=new java.util.LinkedHashMap<>();
  PackageManager pm=getPackageManager();
  Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  for(ResolveInfo resolved:pm.queryIntentActivities(query,0)){
   ActivityInfo info=resolved.activityInfo;
   if(info==null||!info.exported||!info.enabled||getPackageName().equals(info.packageName)||
      !CoverAllowlist.allows(only,allowed,info.packageName))continue;
   ComponentName component=new ComponentName(info.packageName,info.name);
   if(directEntry&&(info.packageName.equals("me.arc.sliver.covertrial")||!DirectCoverDisplay.canLaunch(this,directApp(component),1)))continue;
   boolean pinned=pins.contains(component.flattenToString());
   if(byPackage.containsKey(info.packageName)&&!pinned)continue;
   CharSequence label=resolved.loadLabel(pm);
   String name=label==null?"":label.toString().trim();
   if(name.isEmpty())name=info.packageName;
   byPackage.put(info.packageName,new BrowserApp(component,resolved,name));
  }
  java.util.ArrayList<BrowserApp> apps=new java.util.ArrayList<>(byPackage.values());
  final java.text.Collator sort=java.text.Collator.getInstance();sort.setStrength(java.text.Collator.PRIMARY);
  apps.sort(new java.util.Comparator<BrowserApp>(){public int compare(BrowserApp a,BrowserApp b){return sort.compare(a.name,b.name);}});
  java.util.HashMap<String,java.util.ArrayList<BrowserApp>> result=new java.util.HashMap<>();
  for(BrowserApp app:apps){
   String pkg=app.component.getPackageName();
   if(!CoverAllowlist.visible(only,allowed,hidden,pkg,pins.contains(app.component.flattenToString())))continue;
   String normalized=java.text.Normalizer.normalize(app.name,java.text.Normalizer.Form.NFD)
    .replaceAll("\\p{M}+","").trim().toUpperCase(java.util.Locale.ROOT);
   char first=normalized.isEmpty()?'#':normalized.charAt(0);
   String group=String.valueOf(first>='A'&&first<='Z'?first:'#');
   java.util.ArrayList<BrowserApp> page=result.get(group);
   if(page==null){page=new java.util.ArrayList<>();result.put(group,page);}
   page.add(app);
  }
  if(keys.startsWith(CoverCards.PIN_GROUP)){
   java.util.ArrayList<BrowserApp> favorites=new java.util.ArrayList<>();
   for(String raw:pinOrder){
    ComponentName pinned=ComponentName.unflattenFromString(raw);
    if(pinned==null)continue;
    BrowserApp app=byPackage.get(pinned.getPackageName());
    if(app!=null&&pinned.equals(app.component)&&!favorites.contains(app))favorites.add(app);
   }
   result.put(CoverCards.PIN_GROUP,favorites);
  }
  return result;
 }
 private java.util.List<BrowserApp> browserApps(String letter){
  if(inventory==null)return java.util.Collections.emptyList();
  java.util.List<BrowserApp> group=inventory.get(letter);
  return group==null?java.util.Collections.<BrowserApp>emptyList():group;
 }
 private void jumpBrowserToTop(boolean animate){
  if(inventory==null||browserList==null)return;
  listScrollState=android.widget.AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
  if(quietEntry){
   if(continuousRows==null)buildContinuousRows();
   if(browserAdapter.visible!=continuousRows){
    browserAdapter.visible=continuousRows;updateTailSpace();browserAdapter.notifyDataSetChanged();
   }
   int row=continuousStarts[active];
   if(!continuousRows.isEmpty())browserList.setSelectionFromTop(Math.max(0,row),0);
  }else{
   browserAdapter.visible=browserApps(railLabels[active]);browserAdapter.notifyDataSetChanged();
   browserList.setSelectionFromTop(0,0);
  }
  if(animate)SliverMotion.content(browserList);
 }
 private void buildContinuousRows(){
  continuousRows=new java.util.ArrayList<>();continuousStarts=new int[railLabels.length];
  java.util.Arrays.fill(continuousStarts,-1);
  for(int section=0;section<railLabels.length;section++){
   String group=railLabels[section];
   java.util.List<BrowserApp> entries=browserApps(group);
   if(entries.isEmpty())continue;
   int index=continuousRows.size();
   continuousStarts[section]=index;
   continuousHeadings.put(index,CoverCards.PIN_GROUP.equals(group)?"Favorites":"#".equals(group)?"Other":group);
   continuousRows.add(null); // Non-clickable section heading.
   continuousRows.addAll(entries);
  }
 }
 private void trackListLetter(int row){
  if(!quietEntry||searching||dragging)return;
  int section=CoverCards.sectionAt(continuousStarts,row);
  if(section<0||section==active)return;
  active=selected=section;
  int n=browserApps(railLabels[section]).size();
  char group=keys.charAt(section);
  letter.setText(group=='*'?"★":railLabels[section]);
  caption.setText(groupPrefix(group)+n+(n==1?" app":" apps"));
  rail.setContentDescription((group=='*'?"Favorites":group=='#'?"Other":"Letter "+group)+". Drag to jump to another letter.");
 }
 private void updateTailSpace(){
  if(tailSpace==null||browserList==null)return;
  int height=0;
  if(!searching&&continuousRows!=null&&!continuousRows.isEmpty()){
   int last=CoverCards.sectionAt(continuousStarts,continuousRows.size()-1);
   if(last>=0){
    // Provide just enough trailing room to align even the last letter at the top.
    int rows=continuousRows.size()-continuousStarts[last]-1;
    height=Math.max(0,browserList.getHeight()-dp(29)-dp(rows*46));
   }
  }
  ViewGroup.LayoutParams layout=tailSpace.getLayoutParams();
  if(layout.height!=height){layout.height=height;tailSpace.setLayoutParams(layout);}
 }
 private void requestBrowserIcon(final BrowserApp app,final String key){
  if(!pendingBrowserIcons.add(key))return;
  if(iconWorker==null)iconWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
  iconWorker.submit(new Runnable(){public void run(){
   Drawable resolved=null;
   try{
    if(iconSource==null)iconSource=new SystemIcons(CardScrub.this);
    resolved=iconSource.drawable(app.component,app.resolved);
   }catch(RuntimeException unavailable){}
   final Drawable found=resolved;
   runOnUiThread(new Runnable(){public void run(){
    pendingBrowserIcons.remove(key);
    if(isFinishing()||isDestroyed()||found==null)return;
    browserIcons.put(key,found);
    ImageView visibleIcon=browserList.findViewWithTag(key);
    if(visibleIcon!=null)visibleIcon.setImageDrawable(found);
   }});
  }});
 }
 private final class BrowserAdapter extends BaseAdapter {
  private java.util.List<BrowserApp> visible=java.util.Collections.emptyList();
  @Override public int getCount(){return visible.size();}
  @Override public BrowserApp getItem(int position){return visible.get(position);}
  @Override public long getItemId(int position){return position;}
  @Override public int getViewTypeCount(){return 2;}
  @Override public int getItemViewType(int position){return getItem(position)==null?1:0;}
  @Override public boolean areAllItemsEnabled(){return false;}
  @Override public boolean isEnabled(int position){return getItem(position)!=null;}
  @Override public View getView(int position,View convert,ViewGroup container){
   if(getItemViewType(position)==1){
    TextView heading=convert instanceof TextView?(TextView)convert:text("",12,accent);
    heading.setMinHeight(dp(29));heading.setPadding(dp(4),dp(5),0,0);
    heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
    heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
    heading.setAccessibilityHeading(true);heading.setText(continuousHeadings.get(position));
    return heading;
   }
   LinearLayout row;
   ImageView icon;
   TextView label,notice;
   LinearLayout previewTap;
   if(convert==null){
    row=new LinearLayout(CardScrub.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(46));
    row.setPadding(dp(2),dp(4),dp(6),dp(4));
    icon=new ImageView(CardScrub.this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    int iconSize=AppIconSize.view(CardScrub.this,32);row.addView(icon,new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
    label=text("",15,ink);label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
    label.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout copy=new LinearLayout(CardScrub.this);
    copy.setOrientation(LinearLayout.VERTICAL);copy.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
    LinearLayout.LayoutParams copySize=new LinearLayout.LayoutParams(0,-2,1);
    copySize.setMarginStart(dp(10));copySize.setMarginEnd(dp(14));row.addView(copy,copySize);
    copy.addView(label,new LinearLayout.LayoutParams(-1,-2));

    previewTap=new LinearLayout(CardScrub.this);
    previewTap.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);previewTap.setBaselineAligned(false);
    previewTap.setMinimumHeight(dp(32));
    notice=text("",12,accent);notice.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
    notice.setMaxWidth(dp(162));notice.setSingleLine(true);notice.setEllipsize(TextUtils.TruncateAt.END);
    notice.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    notice.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    previewTap.addView(notice,new LinearLayout.LayoutParams(-2,-2,1));
    TextView arrow=text("›",15,accent);arrow.setGravity(Gravity.CENTER);
    arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    previewTap.addView(arrow,new LinearLayout.LayoutParams(dp(17),-1));
    android.util.TypedValue ripple=new android.util.TypedValue();
    if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,ripple,true))previewTap.setForeground(getDrawable(ripple.resourceId));
    copy.addView(previewTap,new LinearLayout.LayoutParams(-2,dp(32)));
   }else{
    row=(LinearLayout)convert;icon=(ImageView)row.getChildAt(0);
    LinearLayout copy=(LinearLayout)row.getChildAt(1);label=(TextView)copy.getChildAt(0);
    previewTap=(LinearLayout)copy.getChildAt(1);notice=(TextView)previewTap.getChildAt(0);
   }
   final BrowserApp app=getItem(position);
   final String pkg=app.component.getPackageName();
   String preview=observingBrowserNotices&&LabNotifications.granted(CardScrub.this)&&LabNotifications.unlocked(CardScrub.this)?
     WidgetNoticeIndex.preview(CardScrub.this,pkg):null;
   previewTap.setVisibility(preview==null?View.GONE:View.VISIBLE);
   notice.setText(preview==null?"":preview);
   previewTap.setContentDescription(preview==null?null:app.name+" · "+preview+" · Show notifications");
   previewTap.setOnClickListener(preview==null?null:new View.OnClickListener(){public void onClick(View v){
    if(!observingBrowserNotices||!LabNotifications.unlocked(CardScrub.this)||
       !LabNotifications.granted(CardScrub.this))return;
    LabNotifications.reconcile();
    if(browserNotice==null)browserNotice=new NoticeSheet(CardScrub.this,accent,new Runnable(){public void run(){}});
    browserNotice.show(pkg,app.name);
   }});
   // Keep the list row tappable, while the visibly separate notification has its own click target.
   previewTap.setClickable(preview!=null);previewTap.setFocusable(false);
   String key=app.component.flattenToString();
   label.setText(app.name);icon.setTag(key);
   Drawable saved=browserIcons.get(key);icon.setImageDrawable(saved);
   if(saved==null)requestBrowserIcon(app,key);
   return row;
  }
 }
 private final class Rail extends View {
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final ScrubMotion motion=new ScrubMotion();
  private final Typeface font=Typeface.create("sans-serif-medium",Typeface.NORMAL);
  private int pointer=-1;
  private float finger=-1;
  private float exposure;
  private ValueAnimator settle;
  private float cardDownX,cardDownY;
  Rail(){super(CardScrub.this);setFocusable(true);setClickable(true);}
  void repaint(){if(railCanvas!=null)railCanvas.postInvalidateOnAnimation();}
  void drawInk(Canvas c,int width,int height){
   if(scrollCards){drawCardRail(c,width,height);return;}
   int alpha=Math.round(255*ScrubArc.visibility(exposure));
   if(alpha==0||height<=0||width<=0)return;
   float step=height/(float)keys.length(),density=getResources().getDisplayMetrics().density;
   float peak=ThumbArc.reach(width,density,curveStrength),radius=ThumbArc.badgeRadius(width,density);
   boolean animate=ValueAnimator.areAnimatorsEnabled();
   float focus=motion.focus(railCanvas,finger,selected);
   float shape=animate?ScrubArc.curve(exposure):finger>=0?1f:0f;
   p.setTextAlign(Paint.Align.CENTER);p.setTypeface(font);
   float bubbleX=0,bubbleY=0;String bubble=null;
   for(int i=0;i<keys.length();i++){
    float y=(i+.5f)*step,weight=ThumbArc.falloff(i-focus,keys.length(),curveStrength);
    boolean active=i==selected;
    float x=ThumbArc.position(leftRail,width,dp(13),peak*weight*shape);
    p.setTextSize(Math.min(dp(active&&scrubEmphasis?12:11),step*.78f));
    p.setColor(palette.railColor(active,weight));p.setAlpha(alpha);
    String letter=keys.charAt(i)=='*'?"★":railLabels[i];
    c.drawText(letter,x,y-(p.ascent()+p.descent())*.5f,p);
    if(active&&scrubEmphasis&&shape>0){
     bubble=letter;bubbleX=x+(leftRail?1:-1)*(radius+dp(10));bubbleY=y;
    }
   }
   if(bubble!=null){
    int bubbleAlpha=Math.round(alpha*shape);
    p.setColor(palette.ink);p.setAlpha(bubbleAlpha);c.drawCircle(bubbleX,bubbleY,radius,p);
    p.setColor(palette.base);p.setAlpha(bubbleAlpha);p.setTextSize(radius*1.12f);
    c.drawText(bubble,bubbleX,bubbleY-(p.ascent()+p.descent())*.5f,p);
   }
  }
  private void reveal(boolean touching){
   if(settle!=null){settle.cancel();settle=null;}
   float target=touching?1f:0f;
   if(exposure==target)return;
   if(!ValueAnimator.areAnimatorsEnabled()){exposure=target;repaint();return;}
   if(touching&&exposure==0f)motion.reset();
   settle=ValueAnimator.ofFloat(exposure,target);
   settle.setDuration(touching?110:190);
   settle.setInterpolator(new android.view.animation.LinearInterpolator());
   settle.addUpdateListener(new ValueAnimator.AnimatorUpdateListener(){
    @Override public void onAnimationUpdate(ValueAnimator step){exposure=(Float)step.getAnimatedValue();repaint();}
   });
   settle.start();
  }
  private void releaseRail(){
   if(scrollCards)cancelCardTrack();
   pointer=-1;finger=-1;reveal(false);
  }
  @Override protected void onDetachedFromWindow(){
   if(settle!=null){settle.cancel();settle=null;}
   if(scrollCards)cancelCardTrack();
   pointer=-1;finger=-1;exposure=0f;motion.reset();
   super.onDetachedFromWindow();
  }
  private void follow(float y){
   float height=getHeight();
   if(height<=0)return;
   finger=Math.min(keys.length()-1,Math.max(0,y/height*keys.length()-.5f));
   move(CoverCards.scrubPosition(y,(int)height,keys.length()),true);
   repaint();
  }
  private void drawCardRail(Canvas c,int width,int height){
   if(height<dp(31)||searching)return;
   float x=width-dp(14),top=dp(12),bottom=height-dp(12);
   float y=top+(bottom-top)*ScrollCardGesture.position(active,keys.length(),cardSwipeProgress);
   p.setColor(accent);p.setAlpha(cardSwipeProgress==0f?38:90);p.setStrokeWidth(dp(2));p.setStrokeCap(Paint.Cap.ROUND);
   c.drawLine(x,top,x,bottom,p);
   p.setAlpha(cardSwipeProgress==0f?134:242);
   c.drawCircle(x,y,dp(cardSwipeProgress==0f?3:4),p);p.setAlpha(255);
  }
  private void cancelCardTrack(){pointer=-1;showCardSwipe(0f);}
  private boolean scrollCardTouch(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     pointer=e.getPointerId(0);cardDownX=e.getX();cardDownY=e.getY();
     getParent().requestDisallowInterceptTouchEvent(true);return true;
    case MotionEvent.ACTION_MOVE:
     int move=e.findPointerIndex(pointer);
     if(move>=0)showCardSwipe(ScrollCardGesture.preview(e.getY(move)-cardDownY,e.getX(move)-cardDownX,dp(18)));
     return true;
    case MotionEvent.ACTION_POINTER_DOWN:
    case MotionEvent.ACTION_CANCEL:cancelCardTrack();return true;
    case MotionEvent.ACTION_UP:
     int p=e.findPointerIndex(pointer);
     int step=p<0?0:ScrollCardGesture.step(e.getY(p)-cardDownY,e.getX(p)-cardDownX,dp(18));
     cancelCardTrack();if(step!=0&&!searching)move(active+step,true);
     return true;
    default:return true;
   }
  }
  @Override public boolean onGenericMotionEvent(MotionEvent e){
   if(scrollCards&&e.getActionMasked()==MotionEvent.ACTION_SCROLL&&!searching){
    float wheel=e.getAxisValue(MotionEvent.AXIS_VSCROLL);
    if(wheel!=0){move(active+(wheel<0?1:-1),true);return true;}
   }
   return super.onGenericMotionEvent(e);
  }
  @Override public boolean onTouchEvent(MotionEvent e){
   if(scrollCards)return scrollCardTouch(e);
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     pointer=e.getPointerId(0);getParent().requestDisallowInterceptTouchEvent(true);
     if(browsing&&!dragging){dragging=true;showSelected();}
     follow(e.getY());reveal(true);return true;
    case MotionEvent.ACTION_MOVE:
     int i=e.findPointerIndex(pointer);
     if(i>=0)follow(e.getY(i));
     return true;
    case MotionEvent.ACTION_POINTER_UP:
     if(e.getPointerId(e.getActionIndex())==pointer){releaseRail();cancelBrowserDrag();}
     return true;
    case MotionEvent.ACTION_UP:
     if(pointer==e.getPointerId(e.getActionIndex())){
      follow(e.getY(e.getActionIndex()));performClick();
     }
     releaseRail();return true;
    case MotionEvent.ACTION_CANCEL:releaseRail();cancelBrowserDrag();return true;
    default:return true;
   }
  }
  @Override public boolean onKeyDown(int code,KeyEvent event){
   if(code==KeyEvent.KEYCODE_DPAD_UP){move(selected-1,false);return true;}
   if(code==KeyEvent.KEYCODE_DPAD_DOWN){move(selected+1,false);return true;}
   return super.onKeyDown(code,event);
  }
  @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
   super.onInitializeAccessibilityNodeInfo(info);info.setScrollable(keys.length()>1);
   if(selected>0)info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
   if(selected+1<keys.length())info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
  }
  @Override public boolean performAccessibilityAction(int action,Bundle arguments){
   if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD&&selected>0){move(selected-1,false);return true;}
   if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD&&selected+1<keys.length()){move(selected+1,false);return true;}
   return super.performAccessibilityAction(action,arguments);
  }
  @Override public boolean performClick(){
   super.performClick();commit(String.valueOf(keys.charAt(selected)));return true;
  }
 }
}
