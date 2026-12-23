package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.favorites.CoverAppMatch;
import me.arc.sliver.favorites.CoverFavoriteActions;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.navigation.CoverSearchMath;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverMotion;
import me.arc.sliver.ui.SliverPanel;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Set;

/** Compact, private app picker invoked by the cover widget. */
public final class WidgetSearch extends Activity {
 private final ArrayList<Entry> entries=new ArrayList<>(), matches=new ArrayList<>();
 private SystemIcons icons;
 private EditText search;
 private TextView empty,mathAnswer;
 private PopupStyle palette;
 private LinearLayout recentBar;
 private Results results;
 private boolean opening,loading=true;
 private Thread loader;
 private static final class Entry {
  final ComponentName component;
  final ResolveInfo info;
  final String title, key;
  final CoverAppMatch matcher;
  Entry(ResolveInfo r,String title){
   component=new ComponentName(r.activityInfo.packageName,r.activityInfo.name);
   info=r;this.title=title;matcher=new CoverAppMatch(title);key=matcher.label;
  }
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 static String normalize(String value){return CoverAppMatch.normalize(value);}
 private GradientDrawable bg(int color,int radius){
  GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;
 }
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  CoverWidget.refreshBatteryOnInteraction(this,getIntent().getIntExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,-1));
  icons=new SystemIcons(this);
  android.content.SharedPreferences appearance=getSharedPreferences("sliver",MODE_PRIVATE);
  int surface=appearance.getInt(SliverTheme.SURFACE_KEY,0);
  palette=new PopupStyle(this);
  int accent=palette.accent;
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(12),dp(9),dp(12),dp(4));root.setBackgroundColor(palette.pastel?palette.base:SliverTheme.background(surface));
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);root.addView(top);
  final PopupStyle controls=palette;
  LinearLayout field=new LinearLayout(this);field.setGravity(Gravity.CENTER_VERTICAL);
  field.setBackground(bg(palette.pastel?palette.raised:SliverTheme.mix(SliverTheme.card(surface),accent,9),17));
  top.addView(field,new LinearLayout.LayoutParams(0,dp(48),1));
  SliverGlyph glass=new SliverGlyph(this,SliverGlyph.SEARCH,accent);
  glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  field.addView(glass,new LinearLayout.LayoutParams(dp(40),dp(48)));
  search=new EditText(this);SliverFonts.apply(search,400);
  search.setSingleLine(true);search.setHint("Apps, tags, or math");search.setContentDescription("Search apps, tags, or math");
  search.setTextColor(palette.ink);search.setHintTextColor(palette.muted);search.setTextSize(16);
  search.setPadding(0,0,dp(9),0);search.setBackground(null);
  search.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  search.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  field.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));
  final SliverGlyph clearSearch=new SliverGlyph(this,SliverGlyph.CLOSE,accent);
  clearSearch.action("Clear search",new Runnable(){public void run(){search.setText("");}});
  clearSearch.setVisibility(View.GONE);field.addView(clearSearch,new LinearLayout.LayoutParams(dp(48),dp(48)));
  SliverGlyph close=controls.close(new Runnable(){public void run(){finish();}});
  close.setContentDescription("Close search");close.setTooltipText("Close search");
  LinearLayout.LayoutParams closeSize=new LinearLayout.LayoutParams(dp(48),dp(48));closeSize.setMarginStart(dp(7));
  top.addView(close,closeSize);
  mathAnswer=new TextView(this);mathAnswer.setTextColor(accent);mathAnswer.setTextSize(20);
  mathAnswer.setGravity(Gravity.CENTER_VERTICAL);mathAnswer.setMinHeight(dp(43));mathAnswer.setPadding(dp(12),0,0,0);
  mathAnswer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  mathAnswer.setVisibility(View.GONE);root.addView(mathAnswer);
  empty=new TextView(this);empty.setText("No matching apps");empty.setTextColor(palette.muted);empty.setTextSize(14);
  empty.setPadding(dp(9),dp(14),dp(9),0);empty.setVisibility(View.GONE);root.addView(empty);
  recentBar=new LinearLayout(this);recentBar.setGravity(Gravity.CENTER_VERTICAL);recentBar.setPadding(dp(9),dp(2),0,0);
  TextView recentLabel=new TextView(this);recentLabel.setText("Recent in Sliver");recentLabel.setTextSize(12);
  recentLabel.setTextColor(accent);recentLabel.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
  recentLabel.setAccessibilityHeading(true);recentBar.addView(recentLabel,new LinearLayout.LayoutParams(0,-2,1));
  TextView clear=new TextView(this);clear.setText("Clear");clear.setTextSize(13);clear.setTextColor(accent);
  clear.setGravity(Gravity.CENTER);clear.setContentDescription("Clear recent apps");
  recentBar.addView(clear,new LinearLayout.LayoutParams(dp(62),dp(44)));
  clear.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   Recents.clear(getSharedPreferences("sliver",MODE_PRIVATE));filter(search.getText().toString());
   int id=getIntent().getIntExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,-1);
   if(id>0)CoverWidget.renderOne(WidgetSearch.this,id);
  }});
  root.addView(recentBar);recentBar.setVisibility(View.GONE);
  ListView list=new ListView(this);list.setDivider(null);list.setClipToPadding(false);list.setPadding(0,dp(6),0,0);
  results=new Results();list.setAdapter(results);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  list.setOnItemClickListener(new AdapterView.OnItemClickListener(){public void onItemClick(AdapterView<?> p,View v,int position,long id){
   if(position<matches.size())open(matches.get(position));
  }});
  list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener(){
   public boolean onItemLongClick(AdapterView<?> parent,View row,int position,long id){
    if(position<0||position>=matches.size())return false;
    Entry app=matches.get(position);
    showAppActions(app);return true;
   }
  });
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int st,int count,int after){}
   public void onTextChanged(CharSequence s,int st,int before,int count){
    clearSearch.setVisibility(s.length()>0?View.VISIBLE:View.GONE);filter(s.toString());
   }
   public void afterTextChanged(Editable e){}
  });
  search.setOnEditorActionListener(new TextView.OnEditorActionListener(){public boolean onEditorAction(TextView v,int action,android.view.KeyEvent event){
   if(action!=EditorInfo.IME_ACTION_SEARCH)return false;
   String q=normalize(search.getText().toString());
   if(q.isEmpty()||mathAnswer.getVisibility()==View.VISIBLE)return true;
   for(Entry e:matches)if(e.key.equals(q)){open(e);return true;}
   if(matches.size()==1)open(matches.get(0));
   return true;
  }});
  setContentView(root);filter("");search.requestFocus();SliverMotion.page(top,true);
  loader=new Thread(new Runnable(){public void run(){
   final ArrayList<Entry> loaded;
   try{loaded=loadApps();}catch(RuntimeException issue){
    runOnUiThread(new Runnable(){public void run(){
     if(!isFinishing()&&!isDestroyed()){loading=false;filter(search.getText().toString());SliverPanel.banner(WidgetSearch.this,"Couldn’t load installed apps.");}
    }});return;
   }
   if(Thread.currentThread().isInterrupted())return;
   runOnUiThread(new Runnable(){public void run(){
    if(isFinishing()||isDestroyed()||opening)return;
    loading=false;entries.clear();entries.addAll(loaded);
    filter(search.getText().toString());SliverMotion.content(matches.isEmpty()?empty:list);
   }});
  }},"Sliver search index");
  loader.start();
  search.post(new Runnable(){public void run(){
   if(isFinishing())return;
   InputMethodManager imm=getSystemService(InputMethodManager.class);if(imm!=null)imm.showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);
  }});
 }
 @Override protected void onDestroy(){
  if(loader!=null)loader.interrupt();
  super.onDestroy();
 }
 private ArrayList<Entry> loadApps(){
  PackageManager pm=getPackageManager();
  android.content.SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  Set<String> hidden=prefs.getStringSet("hidden_cover_packages",Collections.<String>emptySet());
  Set<String> allowed=prefs.getStringSet(CoverAllowlist.PACKAGES,Collections.<String>emptySet());
  boolean only=prefs.getBoolean(CoverAllowlist.ENABLED,false);
  Set<String> pins=new java.util.HashSet<>(java.util.Arrays.asList(prefs.getString("pins","").split("\n")));
  LinkedHashMap<String,Entry> byPackage=new LinkedHashMap<>();
  for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   if(Thread.currentThread().isInterrupted())return new ArrayList<>();
   ActivityInfo a=r.activityInfo;
   if(a==null||!a.exported||!a.enabled||getPackageName().equals(a.packageName))continue;
   String key=new ComponentName(a.packageName,a.name).flattenToString();
   boolean pinned=pins.contains(key);
   if(!CoverAllowlist.visible(only,allowed,hidden,a.packageName,pinned)||(byPackage.containsKey(a.packageName)&&!pinned))continue;
   CharSequence label=r.loadLabel(pm);String title=label==null?a.packageName:label.toString().trim();
   byPackage.put(a.packageName,new Entry(r,title.isEmpty()?a.packageName:title));
  }
  ArrayList<Entry> loaded=new ArrayList<>(byPackage.values());
  final Collator sort=Collator.getInstance();sort.setStrength(Collator.PRIMARY);
  Collections.sort(loaded,new java.util.Comparator<Entry>(){public int compare(Entry a,Entry b){return sort.compare(a.title,b.title);}});
  return loaded;
 }
 private void filter(String value){
  String q=normalize(value);matches.clear();
  boolean recentOnly=false;
  if(q.isEmpty()){
   // Reuse the current launchable/visible entries, so hiding or uninstalling
   // an app also removes it from the Recent view.
   for(String pkg:Recents.read(getSharedPreferences("sliver",MODE_PRIVATE))){
    for(Entry e:entries)if(e.component.getPackageName().equals(pkg)){matches.add(e);break;}
   }
   recentOnly=!matches.isEmpty();
  }
  if(!recentOnly){
   if(q.isEmpty())matches.addAll(entries);
   else{
    CoverAppMatch.Query query=new CoverAppMatch.Query(q);
    CoverSearchTags tags=new CoverSearchTags(this);
    ArrayList<ArrayList<Entry>> ranked=new ArrayList<>();
    for(int i=0;i<=CoverAppMatch.TAG;i++)ranked.add(new ArrayList<Entry>());
    for(Entry e:entries){
     int rank=e.matcher.rank(query);
     if(rank==CoverAppMatch.NONE&&tags.matches(e.component.getPackageName(),q))rank=CoverAppMatch.TAG;
     if(rank<CoverAppMatch.NONE)ranked.get(rank).add(e);
    }
    for(ArrayList<Entry> tier:ranked)matches.addAll(tier);
   }
  }
  recentBar.setVisibility(recentOnly?View.VISIBLE:View.GONE);
  empty.setText(loading?"Finding apps…":"No matching apps");
  String answer=CoverSearchMath.answer(value);
  mathAnswer.setText(answer==null?"":"= "+answer);mathAnswer.setVisibility(answer==null?View.GONE:View.VISIBLE);
  empty.setVisibility(matches.isEmpty()&&answer==null?View.VISIBLE:View.GONE);results.notifyDataSetChanged();
 }
 private void showAppActions(final Entry app){
  if(opening||!LabNotifications.unlocked(this))return;
  InputMethodManager ime=getSystemService(InputMethodManager.class);
  if(ime!=null)ime.hideSoftInputFromWindow(search.getWindowToken(),0);
  android.content.SharedPreferences prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  final int action=CoverFavoriteActions.action(CoverFavoriteActions.read(prefs.getString("pins","")),app.component.flattenToString());
  SliverPanel.Action tags=new SliverPanel.Action("Edit search tags",false,new Runnable(){public void run(){
   if(!LabNotifications.unlocked(WidgetSearch.this))return;
   CoverSearchTags.edit(WidgetSearch.this,app.component.getPackageName(),app.title,new Runnable(){
    public void run(){filter(search.getText().toString());}
   });
  }});
  if(action==CoverFavoriteActions.ALREADY_FIRST){
   SliverPanel.show(this,app.title,"Already first in Favorites.",true,tags);return;
  }
  String label=action==CoverFavoriteActions.PIN?"Pin to Favorites":
   action==CoverFavoriteActions.RESTORE?"Restore Favorite":"Move to top of Favorites";
  SliverPanel.show(this,app.title,null,true,new SliverPanel.Action(label,true,new Runnable(){public void run(){saveFavorite(app,action);}}),tags);
 }
 private void saveFavorite(Entry entry,int action){
  if(!LabNotifications.unlocked(this))return;
  android.content.SharedPreferences p=getSharedPreferences("sliver",MODE_PRIVATE);
  String pkg=entry.component.getPackageName();
  if(!CoverAllowlist.allows(p.getBoolean(CoverAllowlist.ENABLED,false),p.getStringSet(CoverAllowlist.PACKAGES,Collections.<String>emptySet()),pkg))return;
  PackageManager pm=getPackageManager();
  boolean found=false;
  for(ResolveInfo candidate:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg),0)){
   ActivityInfo info=candidate.activityInfo;
   if(info!=null&&info.enabled&&info.exported&&entry.component.equals(new ComponentName(info.packageName,info.name))){found=true;break;}
  }
  if(!found){SliverPanel.banner(this,"This app is no longer available.");return;}
  ArrayList<String> pins=CoverFavoriteActions.read(p.getString("pins",""));
  if(!CoverFavoriteActions.apply(pins,entry.component.flattenToString(),action)){
   SliverPanel.banner(this,"Favorites changed. Press and hold again.");return;
  }
  p.edit().putString("pins",TextUtils.join("\n",pins)).apply();
  CoverWidget.refreshAll(this);
  SliverPanel.banner(this,action==CoverFavoriteActions.PROMOTE?"Moved to the top of Favorites":
   action==CoverFavoriteActions.RESTORE?"Favorite restored":"Pinned to Favorites");
 }
 private void open(Entry entry){
  if(opening)return;opening=true;
  try {
   Intent intent=new Intent(this,WidgetLaunch.class).putExtra("component",entry.component.flattenToString())
    .putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,getIntent().getIntExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,-1));
   Bundle bundle=null;
   Display display=getWindowManager().getDefaultDisplay();
   if(display!=null&&display.getDisplayId()!=Display.DEFAULT_DISPLAY){
    ActivityOptions opt=ActivityOptions.makeBasic();opt.setLaunchDisplayId(display.getDisplayId());bundle=opt.toBundle();
   }
   startActivity(intent,bundle);finish();
  }catch(RuntimeException e){opening=false;SliverPanel.banner(this,"Can’t open this app here.");}
 }
 private final class Results extends BaseAdapter {
  public int getCount(){return matches.size();}
  public Object getItem(int index){return matches.get(index);}
  public long getItemId(int index){return index;}
  public View getView(int index,View recycled,ViewGroup parent){
   LinearLayout row;
   if(recycled instanceof LinearLayout)row=(LinearLayout)recycled;
   else{
    row=new LinearLayout(WidgetSearch.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(43));row.setPadding(dp(8),0,dp(8),0);
    ImageView icon=new ImageView(WidgetSearch.this);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    int iconSize=AppIconSize.view(WidgetSearch.this,25);row.addView(icon,new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
    TextView name=new TextView(WidgetSearch.this);SliverFonts.apply(name,400);name.setTextSize(15);name.setTextColor(palette.ink);
    name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
    name.setPadding(dp(11),0,0,0);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   }
   Entry item=matches.get(index);
   ((ImageView)row.getChildAt(0)).setImageDrawable(icons.drawable(item.component,item.info));
   ((TextView)row.getChildAt(1)).setText(item.title);
   return row;
  }
 }
}
