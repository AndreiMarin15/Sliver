package me.arc.sliver;

import me.arc.sliver.appearance.CoverFrost;
import me.arc.sliver.appearance.CoverGlassContent;
import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.CoverGridWidgets;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.CoverHaptics;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Process;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/** Native catalog and passive previews. Only the explicit Add button can allocate a widget. */
public final class CoverGridWidgetSettings extends Activity {
 private InnerSurface.Profile innerProfile;
 @Override public android.content.SharedPreferences getSharedPreferences(String name,int mode){
  if(!"sliver".equals(name)||!InnerSurface.requested(this))return super.getSharedPreferences(name,mode);
  if(innerProfile==null)innerProfile=new InnerSurface.Profile(super.getSharedPreferences(name,mode));
  return innerProfile;
 }

 static final String EXTRA_ADD="me.arc.sliver.PICK_WIDGET";
 private static final int BIND=582,CONFIGURE=583;
 private AppWidgetHost host;
 private AppWidgetManager manager;
 private int pending,filter,pickerY;
 private ScrollView contentScroll;
 private boolean picking,openingDirectly;
 private String selected="",query="";
 private PopupStyle ui;
 private LinearLayout content,results,filters;
 private EditText search;
 private ArrayList<AppWidgetProviderInfo> providers;
 private final HashMap<String,String> widgetNames=new HashMap<>(),appNames=new HashMap<>();
 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  if(!trustedDisplay()){finish();return;}
  if(physicalDisplay()==1)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
   |WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  manager=AppWidgetManager.getInstance(this);
  openingDirectly=getIntent().getBooleanExtra(EXTRA_ADD,false);
  SharedPreferences state=CoverGridWidgets.state(this);
  if(saved!=null){
   pending=saved.getInt("pending",0);picking=saved.getBoolean("picking");pickerY=saved.getInt("pickerY",0);
   filter=saved.getInt("filter",0);selected=saved.getString("selected","");query=saved.getString("query","");
  }else{
   int abandoned=state.getInt(CoverGridPolicy.PENDING,0);
   if(abandoned>0&&!CoverGridWidgets.ids(this).contains(abandoned))deleteId(abandoned);
   state.edit().remove(CoverGridPolicy.PENDING).apply();
   picking=openingDirectly&&hasRoom();
  }
  draw();
 }
 @Override protected void onResume(){
  super.onResume();
  if(!trustedDisplay())finish();
 }
 private int physicalDisplay(){
  android.view.Display display=android.os.Build.VERSION.SDK_INT>=30?getDisplay():getWindowManager().getDefaultDisplay();
  return display==null?-1:display.getDisplayId();
 }
 private boolean trustedDisplay(){
  int id=physicalDisplay();
  if(id==0)return true;
  if(id!=1)return false;
  android.view.Display cover=DirectCoverDisplay.current(this);
  return cover!=null&&cover.getDisplayId()==id;
 }
 private AppWidgetHost systemHost(){if(host==null)host=CoverGridWidgets.host(this);return host;}
 private boolean hasRoom(){return CoverGridWidgets.ids(this).size()<CoverGridPolicy.WIDGET_LIMIT;}
 @Override protected void onSaveInstanceState(Bundle b){
  b.putInt("pending",pending);b.putBoolean("picking",picking);b.putInt("filter",filter);b.putInt("pickerY",pickerY);
  b.putString("selected",selected);b.putString("query",query);
  super.onSaveInstanceState(b);
 }
 @Override protected void onDestroy(){if(isFinishing()&&pending>0)cancelAllocation();super.onDestroy();}
 private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
 private void step(CharSequence s){
  TextView t=ui.text(s,13,ui.muted);t.setPadding(0,ui.dp(5),0,ui.dp(12));content.addView(t);
 }
 private void heading(LinearLayout target,String label){
  TextView tag=ui.eyebrow(label);tag.setAccessibilityHeading(true);tag.setPadding(ui.dp(3),ui.dp(10),0,ui.dp(5));
  target.addView(tag);
 }
 private void action(String title,boolean primary,Runnable go){
  TextView b=ui.button(title,primary,go);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=ui.dp(3);lp.bottomMargin=ui.dp(7);content.addView(b,lp);
 }
 private void draw(){
  if(isFinishing()||isDestroyed())return;
  ui=new PopupStyle(this);search=null;
  LinearLayout frame=column();frame.setFitsSystemWindows(true);frame.setFocusableInTouchMode(true);
  int pad=ui.dp(ui.compact?13:20);frame.setPadding(pad,ui.dp(6),pad,ui.dp(6));
  final int nativeWidget=selectedNativeWidget();
  AppWidgetProviderInfo preview=selected.isEmpty()||nativeWidget!=0?null:find(selected);
  boolean previewing=preview!=null||nativeWidget!=0;
  if(!previewing)selected="";
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);frame.addView(bar,new LinearLayout.LayoutParams(-1,-2));
  SliverGlyph back=new SliverGlyph(this,SliverGlyph.BACK,ui.accent);back.action("Back",this::onBackPressed);
  bar.addView(back,new LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)));
  TextView title=ui.title(previewing?"Widget preview":picking?"Find a widget":"Grid Home widgets",ui.compact?21:27);title.setAccessibilityHeading(true);title.setLetterSpacing(-.025f);
  bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  if(picking&&!previewing)addPickerControls(frame);
  ScrollView scroll=new ScrollView(this);contentScroll=scroll;scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);
  frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  content=column();content.setPadding(ui.dp(2),ui.dp(4),ui.dp(2),ui.dp(12));
  scroll.addView(content,new ScrollView.LayoutParams(-1,-2));showFrosted(frame);frame.requestFocus();
  if(previewing){
   if(nativeWidget!=0)drawNativePreview(nativeWidget);else drawPreview(preview);
   TextView add=SettingsSurface.footer(frame,ui,0,"Back",this::onBackPressed,"Add to Grid Home",
    nativeWidget==0?()->bind(preview):()->addNative(nativeWidget));
   add.setEnabled(pending==0&&hasRoom()&&(nativeWidget==0||!CoverGridWidgets.ids(this).contains(nativeWidget)));
  }else if(picking){
   results=content;renderResults();if(pickerY>0)scroll.post(()->scroll.scrollTo(0,pickerY));
  }else drawManage();
 }
 private void drawManage(){
  List<Integer> ids=CoverGridWidgets.ids(this);
  step("Place up to two widgets on Sliver Grid Home. Samsung Home and your other launchers are unchanged.");
  if(ids.isEmpty())step("No widgets added yet.");
  if(!ids.isEmpty())heading(content,"ON GRID HOME · "+ids.size()+" OF "+CoverGridPolicy.WIDGET_LIMIT);
  if(ids.size()>1)step("Hold a widget’s handle to drag it, or use its Move button.");
  for(int index=0;index<ids.size();index++){
   final int id=ids.get(index);
   AppWidgetProviderInfo p=CoverGridWidgets.info(manager,id);
   String name=CoverGridPolicy.nativeId(id)?GridNativeWidget.name(id):p==null?"Unavailable widget":label(p);
   LinearLayout card=column();card.setPadding(ui.dp(9),ui.dp(7),ui.dp(7),ui.dp(4));
   card.setBackground(ui.fill(ui.panelContent(ui.raised,CoverGlassContent.Role.CARD),15));
   LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
   if(ids.size()>1){
    TextView handle=ui.text("⠿",19,ui.accent);handle.setGravity(Gravity.CENTER);
    handle.setContentDescription("Hold to drag "+name);handle.setTooltipText("Hold to drag");
    handle.setHapticFeedbackEnabled(CoverHaptics.enabled(this));
    handle.setOnLongClickListener(v->trustedDisplay()&&card.startDragAndDrop(
     android.content.ClipData.newPlainText("Reorder widgets",""),new View.DragShadowBuilder(card),Integer.valueOf(id),0));
    heading.addView(handle,new LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)));
    card.setOnDragListener((v,e)->{
     Object data=e.getLocalState();if(!(data instanceof Integer)||((Integer)data)==id)return false;
     switch(e.getAction()){
      case android.view.DragEvent.ACTION_DRAG_STARTED:return true;
      case android.view.DragEvent.ACTION_DRAG_ENTERED:card.setAlpha(.65f);return true;
      case android.view.DragEvent.ACTION_DRAG_EXITED:case android.view.DragEvent.ACTION_DRAG_ENDED:card.setAlpha(1);return true;
      case android.view.DragEvent.ACTION_DROP:
       card.setAlpha(1);if(!trustedDisplay())return false;
       List<Integer> latest=CoverGridWidgets.ids(this);
       if(!CoverGridPolicy.reorder(latest,(Integer)data,id))return false;
       CoverGridWidgets.state(this).edit().putString(CoverGridPolicy.WIDGETS,CoverGridPolicy.encode(latest)).apply();
       CoverHaptics.confirm(card);card.post(()->{draw();SliverPanel.banner(this,"Widget order updated.");});return true;
      default:return true;
     }
    });
   }
   TextView caption=ui.title(name,15);heading.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
   SliverGlyph remove=new SliverGlyph(this,SliverGlyph.CLOSE,ui.muted);
   remove.action("Remove "+name,()->confirmRemove(id));heading.addView(remove,new LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)));
   card.addView(heading);
   if(ids.size()>1){
    int direction=index==0?1:-1;
    TextView move=ui.button(direction<0?"Move up":"Move down",false,()->moveWidget(id,direction,name));
    move.setContentDescription("Move "+name+(direction<0?" up":" down"));card.addView(move);
   }
   LinearLayout.LayoutParams slot=new LinearLayout.LayoutParams(-1,-2);slot.bottomMargin=ui.dp(6);content.addView(card,slot);
  }
  if(hasRoom()&&pending==0)action("Add widget",true,()->{picking=true;query="";filter=0;pickerY=0;draw();});
  else if(!hasRoom())step("Both widget slots are in use. Remove one to add another.");
 }
 private List<AppWidgetProviderInfo> providers(){
  if(providers!=null)return providers;
  providers=new ArrayList<>();
  try{if(manager!=null)providers.addAll(manager.getInstalledProvidersForProfile(Process.myUserHandle()));}
  catch(RuntimeException ignored){}
  providers.removeIf(p->p.provider==null||(p.widgetCategory&AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)==0
   ||CoverGridWidgets.minimumWidth(this,p)>310||CoverGridWidgets.minimumHeight(this,p)>CoverGridPolicy.MAX_WIDGET_HEIGHT);
  providers.sort(Comparator.comparingInt((AppWidgetProviderInfo p)->p.provider.getPackageName().equals(getPackageName())?0:1)
   .thenComparing(this::appLabel,String.CASE_INSENSITIVE_ORDER).thenComparing(this::label,String.CASE_INSENSITIVE_ORDER));
  return providers;
 }
 private AppWidgetProviderInfo find(String id){for(AppWidgetProviderInfo p:providers())if(id.equals(p.provider.flattenToString()))return p;return null;}
 private void addPickerControls(LinearLayout frame){
  search=new EditText(this);search.setSingleLine(true);search.setHint("Search widgets");search.setText(query);
  search.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
  search.setTextSize(14);search.setTextColor(ui.ink);search.setHintTextColor(ui.muted);search.setBackground(ui.fill(ui.panelContent(ui.raised,CoverGlassContent.Role.FIELD),13));
  search.setPadding(ui.dp(14),0,ui.dp(14),0);
  search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  search.setMinHeight(ui.dp(48));frame.addView(search,new LinearLayout.LayoutParams(-1,-2));
  filters=new LinearLayout(this);filters.setGravity(Gravity.CENTER_VERTICAL);
  frame.addView(filters,new LinearLayout.LayoutParams(-1,ui.dp(48)));drawFilters();
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){query=s.toString();pickerY=0;renderResults();if(contentScroll!=null)contentScroll.scrollTo(0,0);}
   public void afterTextChanged(Editable e){}
  });
  search.setOnEditorActionListener((v,id,e)->{
   if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
   hideKeyboard();return true;
  });
 }
 private void drawFilters(){
  filters.removeAllViews();String[] labels={"All","Sliver","Compact","Tall"};
  for(int j=0;j<labels.length;j++){
   final int i=j;
   TextView chip=ui.text(labels[i],ui.compact?11:12,i==filter?ui.onAccent:ui.ink);
   chip.setGravity(Gravity.CENTER);chip.setSingleLine(true);chip.setSelected(i==filter);chip.setFocusable(true);
   chip.setBackground(ui.ripple(i==filter?ui.accent:ui.panelContent(ui.raised,CoverGlassContent.Role.CONTROL),14));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,ui.dp(48),1);
   p.rightMargin=ui.dp(i==labels.length-1?0:5);filters.addView(chip,p);
   SliverPress.control(chip,true,v->{if(filter!=i){filter=i;pickerY=0;drawFilters();renderResults();if(contentScroll!=null)contentScroll.scrollTo(0,0);}});
  }
 }
 private void renderResults(){
  if(results==null)return;
  results.removeAllViews();
  String q=normalize(query);
  String previous="";
  int shown=0;
  if(filter!=3){
   List<Integer> ids=CoverGridWidgets.ids(this);
   for(int nativeId:new int[]{CoverGridPolicy.NATIVE_CLOCK,CoverGridPolicy.NATIVE_MEDIA}){
    if(!q.isEmpty()&&!normalize("Sliver "+GridNativeWidget.name(nativeId)+" "+GridNativeWidget.summary(nativeId)).contains(q))continue;
    if(shown==0)heading(results,"SLIVER BUILT-INS");
    addNativeCard(nativeId,ids.contains(nativeId));shown++;
   }
  }
  for(AppWidgetProviderInfo p:providers()){
   String app=appLabel(p),title=label(p);
   int h=CoverGridWidgets.previewHeight(this,p);
   boolean sliver=p.provider.getPackageName().equals(getPackageName());
   if(filter==1&&!sliver||filter==2&&h>145||filter==3&&h<=145)continue;
   if(!q.isEmpty()&&!normalize(app+" "+title).contains(q))continue;
   if(!previous.equals(app)){heading(results,app);previous=app;}
   addProviderCard(p,title,h);
   shown++;
  }
  if(shown==0)step(q.isEmpty()?"No widgets in this category.":"No widgets match your search.");
 }
 private int selectedNativeWidget(){
  if(selected.equals("native-clock"))return CoverGridPolicy.NATIVE_CLOCK;
  if(selected.equals("native-media"))return CoverGridPolicy.NATIVE_MEDIA;
  return 0;
 }
 private void addNativeCard(int id,boolean added){
  LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(ui.dp(9),0,ui.dp(7),0);
  card.setBackground(ui.ripple(ui.panelContent(ui.raised,CoverGlassContent.Role.CARD),15));card.setFocusable(true);
  SliverGlyph icon=new SliverGlyph(this,id==CoverGridPolicy.NATIVE_CLOCK?SliverGlyph.CALENDAR:SliverGlyph.MORE,ui.accent);
  icon.circle(ui.panelContent(SliverTheme.mix(ui.raised,ui.accent,14),CoverGlassContent.Role.CONTROL),SliverTheme.hairline(ui.ink));
  icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(icon,new LinearLayout.LayoutParams(ui.dp(40),ui.dp(40)));
  LinearLayout labels=column();labels.setPadding(ui.dp(9),0,0,0);
  labels.addView(ui.title(GridNativeWidget.name(id),14));
  labels.addView(ui.text(added?"Built-in · Added to Home":"Built-in · Compact",11,ui.muted));
  card.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  SliverGlyph next=new SliverGlyph(this,SliverGlyph.FORWARD,ui.muted);
  next.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(next,new LinearLayout.LayoutParams(ui.dp(30),ui.dp(30)));
  card.setContentDescription("Preview the built-in "+GridNativeWidget.name(id)+" widget");
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,ui.dp(ui.compact?53:62));lp.bottomMargin=ui.dp(5);results.addView(card,lp);
  SliverPress.control(card,true,v->{pickerY=contentScroll==null?0:contentScroll.getScrollY();hideKeyboard();selected=id==CoverGridPolicy.NATIVE_CLOCK?"native-clock":"native-media";draw();});
 }
 private void drawNativePreview(int id){
  heading(content,"SLIVER BUILT-IN");
  content.addView(ui.title(GridNativeWidget.name(id),ui.compact?19:23));
  TextView dimensions=ui.text("Full width · "+CoverGridPolicy.nativeHeight(id)+" dp high",12,ui.muted);
  dimensions.setPadding(0,ui.dp(4),0,ui.dp(10));content.addView(dimensions);
  ScrubPalette color=DirectCoverWallpaper.palette(this);
  GridNativeWidget preview=new GridNativeWidget(this,color,id,true);
  preview.setBackground(ui.fill(color.field,18));
  content.addView(preview,new LinearLayout.LayoutParams(-1,ui.dp(CoverGridPolicy.nativeHeight(id))));
  step(id==CoverGridPolicy.NATIVE_CLOCK?"Sample time · No widget permission required.":
   "Sample playback · Uses Sliver’s existing Now Playing setting and notification access. No widget permission required.");
  if(CoverGridWidgets.ids(this).contains(id))step("This widget is already on Grid Home.");
 }
 private void showFrosted(LinearLayout shell){
  if(physicalDisplay()!=1){shell.setBackground(ui.shell());setContentView(shell);return;}
  ScrubPalette color=DirectCoverWallpaper.palette(this);
  final FrameLayout wallpaper=new FrameLayout(this);
  CoverFrost frost=new CoverFrost(wallpaper);
  CoverFrost.bind(shell,frost,ui.base,ui.ink,ui.dp(16),ui.dp(1));
  FrameLayout.LayoutParams fill=new FrameLayout.LayoutParams(-1,-1);fill.setMargins(ui.dp(6),ui.dp(4),ui.dp(6),ui.dp(4));
  wallpaper.addView(shell,fill);setContentView(wallpaper);
  // Only Sliver's owned photo or artwork is sampled. This never samples the window or any other app.
  try{DirectCoverWallpaper.apply(this,wallpaper,color);}catch(RuntimeException unavailable){wallpaper.setBackgroundColor(color.base);}
 }
 private void addProviderCard(AppWidgetProviderInfo p,String title,int height){
  LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(ui.dp(10),0,ui.dp(7),0);
  card.setBackground(ui.ripple(ui.panelContent(ui.raised,CoverGlassContent.Role.CARD),15));card.setFocusable(true);
  ImageView icon=previewIcon(p);icon.setBackground(ui.fill(ui.panelContent(SliverTheme.mix(ui.raised,ui.accent,14),CoverGlassContent.Role.CONTROL),11));
  icon.setPadding(ui.dp(6),ui.dp(6),ui.dp(6),ui.dp(6));card.addView(icon,new LinearLayout.LayoutParams(ui.dp(40),ui.dp(40)));
  LinearLayout labels=column();labels.setPadding(ui.dp(9),0,0,0);
  TextView name=ui.title(title,14);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);labels.addView(name);
  TextView dimensions=ui.text(shortSize(height)+" · Full width",11,ui.muted);labels.addView(dimensions);
  card.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  SliverGlyph next=new SliverGlyph(this,SliverGlyph.FORWARD,ui.muted);next.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  card.addView(next,new LinearLayout.LayoutParams(ui.dp(30),ui.dp(30)));
  card.setContentDescription("Preview "+title+", "+shortSize(height)+", full width");
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,ui.dp(ui.compact?53:62));lp.bottomMargin=ui.dp(5);results.addView(card,lp);
  SliverPress.control(card,true,v->{pickerY=contentScroll==null?0:contentScroll.getScrollY();hideKeyboard();selected=p.provider.flattenToString();draw();});
 }
 private void drawPreview(AppWidgetProviderInfo p){
  heading(content,appLabel(p));
  TextView name=ui.title(label(p),ui.compact?19:23);content.addView(name);
  int width=CoverGridWidgets.previewWidth(this);
  int height=CoverGridWidgets.previewHeight(this,p);
  TextView size=ui.text("Full width · about "+width+" × "+height+" dp",12,ui.muted);
  size.setPadding(0,ui.dp(4),0,ui.dp(10));content.addView(size);
  FrameLayout artwork=new FrameLayout(this);artwork.setBackground(ui.fill(ui.panelContent(ui.raised,CoverGlassContent.Role.FIELD),18));artwork.setClipToOutline(true);
  int viewHeight=ui.dp(Math.max(100,Math.min(ui.compact?148:234,height)));
  content.addView(artwork,new LinearLayout.LayoutParams(-1,viewHeight));
  CoverGridWidgets.Preview preview=CoverGridWidgets.preview(this,manager,p,width,height);
  if(preview.image!=null){
   ImageView show=new ImageView(this);show.setImageDrawable(preview.image);show.setScaleType(ImageView.ScaleType.FIT_CENTER);
   show.setPadding(ui.dp(6),ui.dp(6),ui.dp(6),ui.dp(6));show.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   artwork.addView(show,new FrameLayout.LayoutParams(-1,-1));
  }else showLayoutSample(artwork,p,shortSize(height));
  artwork.setContentDescription(preview.caption);artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
  TextView footer=ui.text(preview.caption,11,ui.muted);footer.setPadding(0,ui.dp(7),0,ui.dp(3));content.addView(footer);
  if(CoverGridWidgets.needsConfiguration(p))step("Android may ask you to finish setting up this widget.");
 }
 private void showLayoutSample(FrameLayout art,AppWidgetProviderInfo p,String type){
  LinearLayout shell=column();shell.setPadding(ui.dp(15),ui.dp(12),ui.dp(15),ui.dp(9));shell.setGravity(Gravity.CENTER_VERTICAL);
  art.addView(shell,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout titleRow=new LinearLayout(this);titleRow.setGravity(Gravity.CENTER_VERTICAL);shell.addView(titleRow);
  ImageView icon=previewIcon(p);LinearLayout.LayoutParams i=new LinearLayout.LayoutParams(ui.dp(29),ui.dp(29));i.rightMargin=ui.dp(9);titleRow.addView(icon,i);
  TextView name=ui.title(label(p),14);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);titleRow.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  shell.addView(ui.text(type+" widget",12,ui.muted));
  View rule=new View(this);rule.setBackground(ui.fill(SliverTheme.mix(ui.raised,ui.accent,16),6));
  LinearLayout.LayoutParams sample=new LinearLayout.LayoutParams(ui.dp(88),ui.dp(6));sample.topMargin=ui.dp(8);shell.addView(rule,sample);
 }
 private ImageView previewIcon(AppWidgetProviderInfo p){
  ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.FIT_CENTER);
  v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  try{v.setImageDrawable(p.loadIcon(this,getResources().getDisplayMetrics().densityDpi));}
  catch(RuntimeException ignored){}
  return v;
 }
 private static String normalize(String s){
  return Normalizer.normalize(s,Normalizer.Form.NFKD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT).trim();
 }
 private static String shortSize(int height){return height<=145?"Compact":"Tall";}
 private String label(AppWidgetProviderInfo p){
  String key=p.provider.flattenToString(),cached=widgetNames.get(key);
  if(cached!=null)return cached;
  String name=p.provider.getPackageName();
  try{String own=p.loadLabel(getPackageManager());if(own!=null&&!own.isEmpty())name=own;}catch(RuntimeException ignored){}
  widgetNames.put(key,name);return name;
 }
 private String appLabel(AppWidgetProviderInfo p){
  String pkg=p.provider.getPackageName(),cached=appNames.get(pkg);
  if(cached!=null)return cached;
  String name=pkg;
  try{android.content.pm.PackageManager pm=getPackageManager();name=pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();}
  catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException ignored){}
  appNames.put(pkg,name);return name;
 }
 private void moveWidget(int id,int direction,String name){
  if(!trustedDisplay())return;
  List<Integer> order=CoverGridWidgets.ids(this);
  if(!CoverGridPolicy.move(order,id,direction))return;
  CoverGridWidgets.state(this).edit().putString(CoverGridPolicy.WIDGETS,CoverGridPolicy.encode(order)).apply();
  draw();SliverPanel.banner(this,name+" moved "+(direction<0?"up":"down")+".");
 }
 private void confirmRemove(int id){
  SliverPanel.show(this,"Remove this widget?","Only its copy on Sliver Grid Home will be removed.",false,
   new SliverPanel.Action("Cancel",false,null),new SliverPanel.Action("Remove",true,()->{
    List<Integer> ids=CoverGridWidgets.ids(this);
    if(ids.remove(Integer.valueOf(id))){
     CoverGridWidgets.state(this).edit().putString(CoverGridPolicy.WIDGETS,CoverGridPolicy.encode(ids)).apply();
     deleteId(id);
    }
    draw();
   }));
 }
 private void bind(AppWidgetProviderInfo p){
  if(manager==null||pending>0||!hasRoom()||!trustedDisplay())return;
  try{
   pending=systemHost().allocateAppWidgetId();
   if(pending<=0)throw new IllegalStateException("No widget ID");
   CoverGridWidgets.state(this).edit().putInt(CoverGridPolicy.PENDING,pending).apply();
   Bundle options=CoverGridWidgets.options(CoverGridWidgets.previewWidth(this),CoverGridWidgets.previewHeight(this,p));
   if(manager.bindAppWidgetIdIfAllowed(pending,p.getProfile(),p.provider,options)){configureOrSave();return;}
   Intent consent=new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
     .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending)
     .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,p.provider)
     .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,p.getProfile())
     .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS,options);
   startActivityForResult(consent,BIND,launchOptions(consent));
  }catch(RuntimeException failure){problem(coverSetupMessage("Android couldn’t add this widget."));}
 }
 private Bundle launchOptions(Intent intent){
  int id=physicalDisplay();
  if(id==0)return null;
  ActivityManager am=getSystemService(ActivityManager.class);
  if(!trustedDisplay()||am==null||!am.isActivityStartAllowedOnDisplay(this,id,intent))
   throw new IllegalStateException("The cover display cannot open widget setup");
  ActivityOptions options=ActivityOptions.makeBasic();options.setLaunchDisplayId(id);return options.toBundle();
 }
 private String coverSetupMessage(String inner){
  return physicalDisplay()==1?"Unfold to add this widget in Sliver Settings → Cover Home layout → Grid Home widgets.":inner;
 }
 private void configureOrSave(){
  AppWidgetProviderInfo p=CoverGridWidgets.info(manager,pending);
  if(p==null){problem(coverSetupMessage("Android didn’t authorize this widget."));return;}
  if(!CoverGridWidgets.needsConfiguration(p)){save();return;}
  try{
   Intent configure=new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(p.configure);
   systemHost().startAppWidgetConfigureActivityForResult(this,pending,0,CONFIGURE,launchOptions(configure));
  }catch(RuntimeException failure){problem(coverSetupMessage("This widget’s setup couldn’t open."));}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if((request!=BIND&&request!=CONFIGURE)||pending<=0)return;
  if(!trustedDisplay()){cancelAllocation();finish();return;}
  if(result!=RESULT_OK){
   cancelAllocation();draw();
   if(physicalDisplay()==1)SliverPanel.banner(this,coverSetupMessage("Widget wasn’t added."));
   return;
  }
  int returned=data==null?pending:data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending);
  if(returned!=pending){problem("Android returned an unexpected widget.");return;}
  if(request==BIND)configureOrSave();else save();
 }
 private void save(){
  List<Integer> ids=CoverGridWidgets.ids(this);
  if(ids.size()>=CoverGridPolicy.WIDGET_LIMIT||CoverGridWidgets.info(manager,pending)==null){problem("This widget couldn’t be saved.");return;}
  ids.add(pending);
  if(!CoverGridWidgets.state(this).edit().putString(CoverGridPolicy.WIDGETS,CoverGridPolicy.encode(ids)).remove(CoverGridPolicy.PENDING).commit()){
   problem("This widget couldn’t be saved.");return;
  }
  pending=0;finishAdd();
 }
 private void addNative(int id){
  if(!CoverGridPolicy.nativeId(id)||!trustedDisplay()||pending>0)return;
  List<Integer> ids=CoverGridWidgets.ids(this);
  if(ids.contains(id)||ids.size()>=CoverGridPolicy.WIDGET_LIMIT)return;
  ids.add(id);
  if(!CoverGridWidgets.state(this).edit().putString(CoverGridPolicy.WIDGETS,CoverGridPolicy.encode(ids)).commit()){
   SliverPanel.banner(this,"This widget couldn’t be saved.");return;
  }
  finishAdd();
 }
 private void finishAdd(){
  picking=false;selected="";query="";
  if(openingDirectly&&physicalDisplay()==1){setResult(RESULT_OK);finish();return;}
  draw();SliverPanel.banner(this,"Widget added to Grid Home.");
 }
 private void problem(String message){cancelAllocation();draw();SliverPanel.banner(this,message);}
 private void cancelAllocation(){
  if(pending>0)deleteId(pending);
  CoverGridWidgets.state(this).edit().remove(CoverGridPolicy.PENDING).apply();pending=0;
 }
 private void deleteId(int id){if(id<=0)return;try{systemHost().deleteAppWidgetId(id);}catch(RuntimeException ignored){}}
 private void hideKeyboard(){
  if(search==null)return;
  InputMethodManager imm=getSystemService(InputMethodManager.class);
  if(imm!=null)imm.hideSoftInputFromWindow(search.getWindowToken(),0);
  search.clearFocus();
 }
 @Override public void onBackPressed(){
  if(!selected.isEmpty()&&pending<=0){selected="";draw();}
  else if(picking&&pending<=0){if(openingDirectly)finish();else{hideKeyboard();picking=false;draw();}}
  else super.onBackPressed();
 }
}
