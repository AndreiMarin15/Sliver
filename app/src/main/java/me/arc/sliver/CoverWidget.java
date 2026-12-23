package me.arc.sliver;

import me.arc.sliver.appearance.DesignEditions;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.appearance.WallpaperHalo;
import me.arc.sliver.appearance.WidgetWallpaper;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.cover.CoverReturnTrace;
import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.favorites.FavoriteGroups;
import me.arc.sliver.icons.AppIconSize;
import me.arc.sliver.icons.FavoriteIcons;
import me.arc.sliver.icons.IconPackRevision;
import me.arc.sliver.icons.InstalledIconPack;
import me.arc.sliver.navigation.CoverCards;
import me.arc.sliver.navigation.CoverReturnLayouts;
import me.arc.sliver.navigation.NavigationChoices;
import me.arc.sliver.navigation.NavigationRetirement;
import me.arc.sliver.navigation.WidgetViewport;
import me.arc.sliver.nowbar.WidgetLiveMedia;
import me.arc.sliver.widget.WidgetRefreshPolicy;
import me.arc.sliver.widget.WidgetStatus;

import android.app.PendingIntent;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.graphics.Point;
import android.graphics.drawable.Icon;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

public class CoverWidget extends AppWidgetProvider {
 protected boolean samsungCover(){return false;}
 static final String CLOCK_SKIN="cover_clock_skin";
 private static final int[] ROWS={R.id.widget_pin_a,R.id.widget_pin_b,R.id.widget_pin_c,R.id.widget_pin_d};
 private static final int[] SLOTS={R.id.widget_pin_slot_a,R.id.widget_pin_slot_b,R.id.widget_pin_slot_c,R.id.widget_pin_slot_d};
 private static final int[] ICONS={R.id.widget_pin_icon_a,R.id.widget_pin_icon_b,R.id.widget_pin_icon_c,R.id.widget_pin_icon_d};
 private static final int LAYOUT_VERSION=167;
 private static final android.util.SparseArray<Runnable> PENDING_FAVORITES_RESET=new android.util.SparseArray<>();
 private static final android.os.Handler RESET_HANDLER=new android.os.Handler(android.os.Looper.getMainLooper());
 private static String collectionEpoch(int id){return "cover_collection_epoch_"+id;}
 static int applyNavigation(Context ctx,SharedPreferences prefs,SharedPreferences.Editor edit){
  AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
  int[] widgets=manager==null?new int[0]:manager.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class));
  for(int id:widgets){
   Runnable reset=PENDING_FAVORITES_RESET.get(id);
   if(reset!=null){RESET_HANDLER.removeCallbacks(reset);PENDING_FAVORITES_RESET.remove(id);}
   // Reset transient views, not the user's Favorites or saved folders.
   edit.remove(CoverCards.pageKey(id)).remove(CoverCards.indexKey(id))
    .remove(TapPages.key(id)).remove(TapPages.picker(id)).remove(FavoriteGroups.selected(id))
    .remove(letterTopKey(id)).remove("widget_jump_"+id).remove("widget_last_letter_"+id).remove("widget_status_version_"+id)
    .putInt(collectionEpoch(id),prefs.getInt(collectionEpoch(id),0)+1);
  }
  // Atomically expose the new mode and its clean starting view before any redraw.
  edit.apply();
  for(int id:widgets)try{renderOne(ctx,id);}catch(RuntimeException ignored){}
  WidgetStatusJob.sync(ctx);
  return widgets.length;
 }
 // Publish once the Settings window no longer covers Samsung's widget host.
 // Use the latest saved mode and don't depend on a display or fold event.
 private static Runnable navigationHandoff;
 static void publishNavigationAfterSettings(Context ctx){
  final Context app=ctx.getApplicationContext();
  if(navigationHandoff!=null)RESET_HANDLER.removeCallbacks(navigationHandoff);
  navigationHandoff=new Runnable(){public void run(){
   navigationHandoff=null;
   AppWidgetManager manager=AppWidgetManager.getInstance(app);
   if(manager==null)return;
   for(int id:manager.getAppWidgetIds(new ComponentName(app,FlexWidget.class)))
    try{renderOne(app,id);}catch(RuntimeException ignored){}
  }};
  RESET_HANDLER.postDelayed(navigationHandoff,220);
 }
 private static void resetFavoriteState(SharedPreferences p,SharedPreferences.Editor e,int id){
  e.putInt(collectionEpoch(id),p.getInt(collectionEpoch(id),0)+1)
   .remove(CoverCards.pageKey(id)).remove(CoverCards.indexKey(id))
   .remove(TapPages.key(id)).remove(TapPages.picker(id)).remove(FavoriteGroups.selected(id))
   .remove(letterTopKey(id)).remove("widget_last_letter_"+id).remove("widget_status_version_"+id)
   .putString("widget_jump_"+id,"☆");
 }
 static boolean resetCoverToFavorites(Context context){
  AppWidgetManager manager=AppWidgetManager.getInstance(context);
  if(manager==null)return false;
  int[] ids=manager.getAppWidgetIds(new ComponentName(context,FlexWidget.class));
  if(ids.length==0)return false;
  SharedPreferences p=context.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  SharedPreferences.Editor e=p.edit();
  for(int id:ids){
   Runnable queued=PENDING_FAVORITES_RESET.get(id);
   if(queued!=null){RESET_HANDLER.removeCallbacks(queued);PENDING_FAVORITES_RESET.remove(id);}
   resetFavoriteState(p,e,id);
  }
  e.apply();
  for(int id:ids)try{renderOne(context,id);}catch(RuntimeException ignored){}
  return true;
 }
 private static String letterTopKey(int id){return "cover_letter_top_"+id;}
 static void jumpContinuousLetter(Context ctx,int id,String letter){
  if(letter==null||!letter.matches("[A-Z#]"))return;
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  if(TapPages.mode(p)!=0||!p.getBoolean(CoverExtras.JUMP,false)||!LabNotifications.unlocked(ctx))return;
  Runnable old=PENDING_FAVORITES_RESET.get(id);
  if(old!=null){RESET_HANDLER.removeCallbacks(old);PENDING_FAVORITES_RESET.remove(id);}
  // Set a persistent presentation anchor and replace both the host root
  // and ListView. A normal RemoteViews scroll only promises visibility.
  p.edit().remove(FavoriteGroups.selected(id)).remove("widget_jump_"+id)
   .putString(letterTopKey(id),letter).putString("widget_last_letter_"+id,letter)
   .putBoolean(exitListKey(id),!p.getBoolean(exitListKey(id),false))
   .putInt(collectionEpoch(id),p.getInt(collectionEpoch(id),0)+1).apply();
  renderOne(ctx,id);
 }
 private static String exitListKey(int id){return "cover_exit_list_"+id;}
 private static int collectionViewId(SharedPreferences prefs,int id,boolean cover){
  return cover&&prefs.getBoolean(exitListKey(id),false)?R.id.widget_app_list_after_exit:R.id.widget_app_list;
 }
 static void resetAfterCoverSettings(Context context){
  AppWidgetManager manager=AppWidgetManager.getInstance(context);
  if(manager==null)return;
  for(int id:manager.getAppWidgetIds(new ComponentName(context,FlexWidget.class)))resetAfterAppLaunch(context,id);
 }
 static void resetAfterAppLaunch(Context context,final int id){
  final Context app=context.getApplicationContext();
  AppWidgetManager manager=AppWidgetManager.getInstance(app);
  AppWidgetProviderInfo info=manager==null?null:manager.getAppWidgetInfo(id);
  if(info==null||!new ComponentName(app,FlexWidget.class).equals(info.provider))return;
  SharedPreferences p=app.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  SharedPreferences.Editor e=p.edit();
  // Store the reset before leaving the launch relay. If Samsung kills the
  // process before the redraw, the next host update still starts at Favorites.
  resetFavoriteState(p,e,id);
  // Explicit Continuous List exits replace both the root and the ListView.
  // A new ListView starts at row zero. Do not enqueue smoothScrollToPosition
  // on either the old or new view. Wake/fold resets still use their own anchor.
  if(TapPages.mode(p)==0)e.remove("widget_jump_"+id);
  // One UI may restore scroll by resource ID even on a new collection.
  // Alternate the actual ListView ID on explicit exits, not on lock or fold.
  e.putBoolean(exitListKey(id),!p.getBoolean(exitListKey(id),false)).apply();
  publishExitReset(app,id);
  Runnable old=PENDING_FAVORITES_RESET.get(id);
  if(old!=null)RESET_HANDLER.removeCallbacks(old);
  Runnable reset=new Runnable(){public void run(){
   PENDING_FAVORITES_RESET.remove(id);
   // Republish even if the first render consumed the jump marker: the old
   // host may have been obscured during the launch transition.
   publishExitReset(app,id);
  }};
  PENDING_FAVORITES_RESET.put(id,reset);
  RESET_HANDLER.postDelayed(reset,180);
 }
 private static void publishExitReset(Context ctx,int id){
  try{
   renderOne(ctx,id);
   SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
   CoverReturnTrace.note(ctx,currentLayout(p,id)!=0?"Favorites layout submitted":"Favorites layout not submitted");
  }catch(RuntimeException ignored){CoverReturnTrace.note(ctx,"Favorites layout update failed");}
 }
 private static final android.util.SparseLongArray INTERACTION_BATTERY=new android.util.SparseLongArray();
 private static final java.util.HashSet<Integer> checkedFavoriteCatalog=new java.util.HashSet<>();
 @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
  FavoritePackageWatch.sync(context);
  if(samsungCover()){
   WidgetNoticeIndex.onCoverVisible();
   if(CoverUnlockReset.onHostUpdate(context)){WidgetStatusJob.sync(context);return;}
  }
  boolean hasPins=!context.getSharedPreferences("sliver",Context.MODE_PRIVATE).getString("pins","").isEmpty();
  SharedPreferences packPrefs=context.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  String packRevision=InstalledIconPack.activeRevision(context);
  for(int id:ids)if((hasPins&&checkedFavoriteCatalog.add(id))
       ||IconPackRevision.changed(packRevision,packPrefs.getString("widget_pack_revision_"+id,""))||!refreshStatus(context,id))
   draw(context,manager,id,manager.getAppWidgetOptions(id),samsungCover());
  WidgetStatusJob.sync(context);
 }
 @Override public void onDeleted(Context context,int[] ids){
  SharedPreferences.Editor prefs=context.getSharedPreferences("sliver",Context.MODE_PRIVATE).edit();
  for(int id:ids){prefs.remove("widget_status_version_"+id).remove("widget_status_layout_"+id).remove("widget_published_root_"+id).remove(CoverCards.pageKey(id)).remove(CoverCards.indexKey(id)).remove(TapPages.key(id)).remove(TapPages.picker(id)).remove(FavoriteGroups.selected(id));INTERACTION_BATTERY.delete(id);}
  for(int id:ids){
   checkedFavoriteCatalog.remove(id);prefs.remove(collectionEpoch(id)).remove(exitListKey(id)).remove(letterTopKey(id)).remove("widget_pack_revision_"+id);
   Runnable queued=PENDING_FAVORITES_RESET.get(id);
   if(queued!=null){RESET_HANDLER.removeCallbacks(queued);PENDING_FAVORITES_RESET.remove(id);}
  }
  prefs.apply();WidgetStatusJob.sync(context);
 }
 @Override public void onDisabled(Context context){
  FavoritePackageWatch.sync(context);
  if(samsungCover()){CoverUnlockReset.removeIfUnused(context);DynamicClockDetails.sync(context);}
  WidgetStatusJob.sync(context);PixelWidgetClock.sync(context);
 }
 @Override public void onAppWidgetOptionsChanged(Context context,AppWidgetManager manager,int id,Bundle options){
  if(samsungCover())WidgetNoticeIndex.onCoverVisible();
  draw(context,manager,id,options,samsungCover());WidgetStatusJob.sync(context);
 }
 static void refreshAll(Context context){
  FavoritePackageWatch.sync(context);
  try{
   AppWidgetManager mgr=AppWidgetManager.getInstance(context);
   if(mgr==null)return;
   for(int id:mgr.getAppWidgetIds(new ComponentName(context,CoverWidget.class)))draw(context,mgr,id,mgr.getAppWidgetOptions(id),false);
   for(int id:mgr.getAppWidgetIds(new ComponentName(context,FlexWidget.class)))draw(context,mgr,id,mgr.getAppWidgetOptions(id),true);
  }catch(RuntimeException ignored){}
  WidgetStatusJob.sync(context);
 }
 static void renderOne(Context context,int id){
  FavoritePackageWatch.sync(context);
  AppWidgetManager manager=AppWidgetManager.getInstance(context);
  if(manager==null||id<0)return;
  AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
  if(info==null||info.provider==null||!context.getPackageName().equals(info.provider.getPackageName()))return;
  String name=info.provider.getClassName();
  boolean cover=FlexWidget.class.getName().equals(name);
  if(cover||CoverWidget.class.getName().equals(name))draw(context,manager,id,manager.getAppWidgetOptions(id),cover);
 }
 static void renderLive(Context ctx,int id){
  AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
  if(manager==null||android.os.Build.VERSION.SDK_INT<31)return;
  AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
  if(info==null||!new ComponentName(ctx,FlexWidget.class).equals(info.provider))return;
  try{
   if(ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(CoverCards.indexKey(id),false))return;
   draw(ctx,manager,id,manager.getAppWidgetOptions(id),true);
  }catch(RuntimeException ignored){}
 }
 static void refreshDynamicClockDetails(Context ctx){
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  int style=CoverClockStyle.valid(p.getInt(CLOCK_SKIN,0));
  if(!p.getBoolean("widget_clock_enabled",true)||!DynamicClockDetails.enabled(ctx,style))return;
  AppWidgetManager manager=AppWidgetManager.getInstance(ctx);if(manager==null)return;
  int wanted=CoverClockStyle.layout(style);boolean light=DynamicClockDetails.lightCover(ctx);
  int accent=DynamicClockDetails.accent(ctx);
  for(int id:manager.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class))){
   if(currentLayout(p,id)!=wanted||p.getBoolean(CoverCards.indexKey(id),false))continue;
   RemoteViews v=partialRoot(ctx,p,id,wanted);
   DynamicClockDetails.widget(ctx,v,style,true,accent,light);
   try{manager.partiallyUpdateAppWidget(id,v);}catch(RuntimeException ignored){}
  }
 }
 static void refreshPixelTime(Context ctx,boolean off){
  AppWidgetManager mgr=AppWidgetManager.getInstance(ctx);if(mgr==null)return;
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  if(!p.getBoolean("widget_clock_enabled",true))return;
  for(int id:mgr.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class))){
   int layout=currentLayout(p,id);
   if(PixelWidgetClock.style(layout)<0)continue;
   try{
    RemoteViews v=partialRoot(ctx,p,id,layout);
    PixelWidgetClock.apply(ctx,v,true,off);
    mgr.partiallyUpdateAppWidget(id,v);
   }catch(RuntimeException ignored){}
  }
 }
 static boolean refreshStatus(Context ctx,int id){return refreshStatus(ctx,id,false);}
 static boolean refreshStatus(Context ctx,int id,boolean manual){
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  int layout=currentLayout(p,id);
  if(layout==0)return false;
  if(PixelWidgetClock.style(layout)>=0){PixelWidgetClock.sync(ctx);refreshPixelTime(ctx,false);}
  int mode=batteryMode(ctx);
  boolean withBattery=mode==0||(manual&&mode==1);
  boolean withAgenda=!manual&&(WidgetStatus.agendaEnabled(ctx)||
   (CoverClockStyle.isCoverLayout(layout)&&SmartGlance.enabled(ctx)));
  if(!withBattery&&!withAgenda)return true;
  AppWidgetManager mgr=AppWidgetManager.getInstance(ctx);if(mgr==null)return false;
  RemoteViews v=partialRoot(ctx,p,id,layout);
  if(withBattery)updateBattery(ctx,v);
  if(withAgenda)updateAgenda(ctx,v,id);
  try{mgr.partiallyUpdateAppWidget(id,v);return true;}catch(RuntimeException e){return false;}
 }
 static boolean scrollToFavorites(Context ctx,int id){
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  if(id>0&&p.getInt(FavoriteGroups.selected(id),-1)>=0&&CoverClockStyle.isCoverLayout(currentLayout(p,id))){
   p.edit().remove(FavoriteGroups.selected(id)).apply();renderOne(ctx,id);return true;
  }
  if(id>0&&p.getBoolean(TapPages.ENABLED,false)&&(p.getInt(TapPages.key(id),0)!=0||p.getBoolean(TapPages.picker(id),false))&&CoverClockStyle.isCoverLayout(currentLayout(p,id))){
   p.edit().remove(TapPages.key(id)).remove(TapPages.picker(id)).apply();renderOne(ctx,id);return true;
  }
  if(id>0&&p.getBoolean(CoverCards.ENABLED,false)&&
    (!p.getString(CoverCards.pageKey(id),CoverCards.HOME).isEmpty()||p.getBoolean(CoverCards.indexKey(id),false))){
   p.edit().remove(CoverCards.pageKey(id)).remove(CoverCards.indexKey(id)).apply();
   renderOne(ctx,id);return true;
  }
  if(id>0&&!p.getString(letterTopKey(id),"").isEmpty()
   &&CoverClockStyle.isCoverLayout(currentLayout(p,id))){
   resetAfterAppLaunch(ctx,id);return true;
  }
  return updateOnInteraction(ctx,id,true);
 }
 static void refreshBatteryOnInteraction(Context ctx,int id){updateOnInteraction(ctx,id,false);}
 private static boolean updateOnInteraction(Context ctx,int id,boolean reset){
  if(id<=0)return false;
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  int layout=currentLayout(p,id);if(!CoverClockStyle.isCoverLayout(layout))return false;
  long now=android.os.SystemClock.elapsedRealtime();
  boolean battery=WidgetRefreshPolicy.batteryOnInteraction(batteryMode(ctx),INTERACTION_BATTERY.get(id,-1L),now);
  if(!reset&&!battery)return true;
  AppWidgetManager mgr=AppWidgetManager.getInstance(ctx);if(mgr==null)return false;
  RemoteViews v=partialRoot(ctx,p,id,layout);
  if(reset)v.setScrollPosition(collectionViewId(p,id,true),0);
  if(battery)updateBattery(ctx,v);
  try{
   mgr.partiallyUpdateAppWidget(id,v);
   if(battery)INTERACTION_BATTERY.put(id,now);
   return true;
  }catch(RuntimeException e){return false;}
 }
 private static RemoteViews partialRoot(Context ctx,SharedPreferences p,int id,int logicalLayout){
  int published=p.getInt("widget_published_root_"+id,logicalLayout);
  return new RemoteViews(ctx.getPackageName(),CoverReturnLayouts.logical(published)==logicalLayout?published:logicalLayout);
 }
 private static int currentLayout(SharedPreferences p,int id){
  if(p.getBoolean("widget_index_open_"+id,false)||p.getBoolean(CoverCards.indexKey(id),false)||p.getInt("widget_status_version_"+id,-1)!=LAYOUT_VERSION)return 0;
  int layout=p.getInt("widget_status_layout_"+id,0);
  return CoverClockStyle.isCoverLayout(layout)||layout==R.layout.cover_scroll||layout==R.layout.cover_pages?layout:0;
 }
 static int batteryMode(Context ctx){
  int mode=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt("widget_battery_mode",0);
  return mode>=0&&mode<=2?mode:0;
 }
 static boolean inlineBattery(Context ctx,boolean clock,int layout){
  return clock&&CoverClockStyle.isCoverLayout(layout)
   &&ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("widget_battery_inline",true);
 }
 private static void updateBattery(Context ctx,RemoteViews root){
  updateBattery(ctx,root,WidgetStatus.battery(ctx));
 }
 private static void updateBattery(Context ctx,RemoteViews root,BatteryDisplay snapshot){
  boolean details=WidgetStatus.batteryDetails(ctx);
  boolean showClock=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("widget_clock_enabled",true);
  boolean inline=inlineBattery(ctx,showClock,CoverReturnLayouts.logical(root.getLayoutId()));
  int target=inline?R.id.widget_battery_inline:R.id.widget_battery;
  root.setTextViewText(target,inline?snapshot.inlineText():snapshot.text(details));
  root.setContentDescription(target,snapshot.description(details));
 }
 private static void updateAgenda(Context ctx,RemoteViews root,int id){
  if(CoverClockStyle.isCoverLayout(CoverReturnLayouts.logical(root.getLayoutId()))){
   SmartGlance.State smart=SmartGlance.read(ctx);
   SmartGlance.rendered(smart);
   if(smart!=null){renderSmartGlance(ctx,root,id,smart);return;}
   if(renderGlance(ctx,root,id))return;
  }
  boolean titles=CoverClockStyle.isCoverLayout(CoverReturnLayouts.logical(root.getLayoutId()))&&WidgetStatus.agendaTitles(ctx);
  updateAgenda(ctx,root,id,WidgetStatus.next(ctx,titles));
 }
 private static boolean renderGlance(Context ctx,RemoteViews root,int id){
  int mode=GlanceSlot.mode(ctx);if(mode==GlanceSlot.EVENT)return false;
  boolean visible=mode!=GlanceSlot.HIDE;
  root.setViewVisibility(R.id.widget_agenda,visible?View.VISIBLE:View.GONE);
  String label=visible?GlanceSlot.LABELS[mode]:"";
  String value=visible?GlanceSlot.secondary(mode,GlanceSlot.pin(ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE))):"";
  root.setTextViewText(R.id.widget_agenda_title,label);
  root.setTextViewText(R.id.widget_agenda_time,value.isEmpty()?"":"· "+value);
  root.setViewVisibility(R.id.widget_agenda_time,value.isEmpty()?View.GONE:View.VISIBLE);
  root.setContentDescription(R.id.widget_agenda,visible?label+", "+value+". Open Quick Capture.":"");
  if(visible){
   Intent note=new Intent(ctx,QuickCapture.class).setData(Uri.parse("sliver://cover-tool/"+id+"/glance-note"))
    .putExtra(QuickCapture.LIBRARY,true).putExtra(GlanceSlot.OPEN,true)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
   if(SmartGlance.prefs(ctx).getBoolean(GlanceStack.ENABLED,false))stackTap(ctx,root,id);
   else root.setOnClickPendingIntent(R.id.widget_agenda,pending(ctx,note,true,PendingIntent.FLAG_IMMUTABLE));
  }
  return true;
 }
 private static void stackTap(Context ctx,RemoteViews view,int id){
  Intent target=new Intent(ctx,GlanceStack.class).setData(Uri.parse("sliver://cover-tool/"+id+"/glance-stack"))
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  view.setOnClickPendingIntent(R.id.widget_agenda,pending(ctx,target,true,PendingIntent.FLAG_IMMUTABLE));
 }
 private static void renderSmartGlance(Context ctx,RemoteViews view,int id,SmartGlance.State state){
  view.setViewVisibility(R.id.widget_agenda,View.VISIBLE);
  view.setTextViewText(R.id.widget_agenda_title,state.label);
  view.setTextViewText(R.id.widget_agenda_time,state.detail.isEmpty()?"":"· "+state.detail);
  view.setViewVisibility(R.id.widget_agenda_time,state.detail.isEmpty()?View.GONE:View.VISIBLE);
  view.setContentDescription(R.id.widget_agenda,state.description);
  if(SmartGlance.prefs(ctx).getBoolean(GlanceStack.ENABLED,false)){stackTap(ctx,view,id);return;}
  if(state.key==null){view.setOnClickPendingIntent(R.id.widget_agenda,null);return;}
  Intent target=new Intent(ctx,WidgetLaunch.class).setData(Uri.parse("sliver://cover-tool/"+id+"/live-activity/"+state.key))
   .putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id).putExtra(SmartGlance.TAP,state.key)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  view.setOnClickPendingIntent(R.id.widget_agenda,pending(ctx,target,true,PendingIntent.FLAG_IMMUTABLE));
 }
 static void refreshSmartGlance(Context ctx,SmartGlance.State state){
  try{
   AppWidgetManager mgr=AppWidgetManager.getInstance(ctx);if(mgr==null)return;
   SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
   for(int id:mgr.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class))){
    int layout=currentLayout(p,id);if(!CoverClockStyle.isCoverLayout(layout)||p.getBoolean(CoverCards.indexKey(id),false))continue;
    RemoteViews v=partialRoot(ctx,p,id,layout);
    if(state!=null)renderSmartGlance(ctx,v,id,state);
    else if(!renderGlance(ctx,v,id))updateAgenda(ctx,v,id,WidgetStatus.next(ctx,WidgetStatus.agendaTitles(ctx)));
    mgr.partiallyUpdateAppWidget(id,v);
   }
  }catch(RuntimeException ignored){}
 }
 static void refreshGlance(Context ctx){
  try{
   AppWidgetManager mgr=AppWidgetManager.getInstance(ctx);if(mgr==null)return;
   SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
   for(int id:mgr.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class))){
    int layout=currentLayout(p,id);if(!CoverClockStyle.isCoverLayout(layout))continue;
    RemoteViews v=partialRoot(ctx,p,id,layout);
    SmartGlance.State smart=SmartGlance.read(ctx);
    if(smart!=null){renderSmartGlance(ctx,v,id,smart);mgr.partiallyUpdateAppWidget(id,v);}
    else if(renderGlance(ctx,v,id))mgr.partiallyUpdateAppWidget(id,v);
   }
  }catch(RuntimeException ignored){}
 }
 private static void updateAgenda(Context ctx,RemoteViews root,int id,WidgetStatus.NextEvent next){
  root.setViewVisibility(R.id.widget_agenda,next==null?View.GONE:View.VISIBLE);
  if(CoverClockStyle.isCoverLayout(CoverReturnLayouts.logical(root.getLayoutId()))){
   boolean titles=WidgetStatus.agendaTitles(ctx);
   root.setTextViewText(R.id.widget_agenda_title,next==null?"":next.label(titles));
   root.setViewVisibility(R.id.widget_agenda_time,next==null||next.time.isEmpty()?View.GONE:View.VISIBLE);
   root.setTextViewText(R.id.widget_agenda_time,next==null||next.time.isEmpty()?"":"· "+next.time);
   root.setContentDescription(R.id.widget_agenda,next==null?"":next.content(titles));
   if(SmartGlance.prefs(ctx).getBoolean(GlanceStack.ENABLED,false))stackTap(ctx,root,id);
   else root.setOnClickPendingIntent(R.id.widget_agenda,next!=null&&next.eventId>0?coverEvent(ctx,id,next):coverAgenda(ctx,id));
  }else root.setTextViewText(R.id.widget_agenda,next==null?"":next.content(false));
 }
 static void refreshAutomatic(Context ctx){
  try{
   boolean power=batteryMode(ctx)==0,events=WidgetStatus.agendaEnabled(ctx);
   if(!power&&!events)return;
   AppWidgetManager mgr=AppWidgetManager.getInstance(ctx);if(mgr==null)return;
   SharedPreferences prefs=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
   java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();
   for(Class<?> provider:new Class<?>[]{CoverWidget.class,FlexWidget.class})
    for(int id:mgr.getAppWidgetIds(new ComponentName(ctx,provider)))if(currentLayout(prefs,id)!=0)ids.add(id);
   if(ids.isEmpty()||Thread.currentThread().isInterrupted())return;
   BatteryDisplay battery=power?WidgetStatus.battery(ctx):null;
   boolean coverTitle=false;
   for(int id:ids)if(CoverClockStyle.isCoverLayout(currentLayout(prefs,id))){coverTitle=true;break;}
   WidgetStatus.NextEvent next=events?WidgetStatus.next(ctx,coverTitle&&WidgetStatus.agendaTitles(ctx)):null;
   for(int id:ids){
    if(Thread.currentThread().isInterrupted())return;
    int layout=currentLayout(prefs,id);if(layout==0)continue;
    RemoteViews v=partialRoot(ctx,prefs,id,layout);
    if(battery!=null&&batteryMode(ctx)==0)updateBattery(ctx,v,battery);
    SmartGlance.State smart=CoverClockStyle.isCoverLayout(layout)?SmartGlance.read(ctx):null;
    if(smart!=null)renderSmartGlance(ctx,v,id,smart);
    else if(events&&WidgetStatus.agendaEnabled(ctx)&&(!CoverClockStyle.isCoverLayout(layout)||GlanceSlot.mode(ctx)==GlanceSlot.EVENT))updateAgenda(ctx,v,id,next);
    mgr.partiallyUpdateAppWidget(id,v);
   }
  }catch(RuntimeException ignored){}
 }
 private static void publish(Context ctx,AppWidgetManager mgr,int id,RemoteViews root,int layout){
  mgr.updateAppWidget(id,root);
  ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).edit().putInt("widget_status_version_"+id,LAYOUT_VERSION)
   .putInt("widget_status_layout_"+id,layout)
   .putInt("widget_published_root_"+id,root.getLayoutId())
   .putString("widget_pack_revision_"+id,InstalledIconPack.activeRevision(ctx)).apply();
 }
 private static PendingIntent open(Context ctx,int widget,int row,ComponentName app,boolean cover){
  Intent intent=new Intent(ctx,WidgetLaunch.class).setData(Uri.parse("sliver://widget/"+widget+"/"+row));
  intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  if(app!=null)intent.putExtra("component",app.flattenToString());
  if(cover&&app!=null)intent.putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,widget);
  return pending(ctx,intent,cover,PendingIntent.FLAG_IMMUTABLE);
 }
 private static PendingIntent pending(Context ctx,Intent intent,boolean cover,int mutability){
  Bundle options=null;
  if(cover&&"samsung".equalsIgnoreCase(android.os.Build.MANUFACTURER)){
   // Samsung documents display 1 for FlexWindow on the Flip5. Check
   // that it resembles a cover display and is accessible before requesting it.
   DisplayManager dm=ctx.getSystemService(DisplayManager.class);
   Display screen=dm==null?null:dm.getDisplay(1);
   if(screen!=null&&screen.isValid()&&screen.getState()==Display.STATE_ON){
    Point size=new Point();screen.getRealSize(size);
    ActivityManager manager=ctx.getSystemService(ActivityManager.class);
    try{
     if(Math.min(size.x,size.y)>0&&Math.max(size.x,size.y)<=1.45f*Math.min(size.x,size.y)&&manager!=null&&manager.isActivityStartAllowedOnDisplay(ctx,1,intent)){
      ActivityOptions a=ActivityOptions.makeBasic();a.setLaunchDisplayId(1);options=a.toBundle();
     }
    }catch(RuntimeException ignored){}
   }
  }
  return PendingIntent.getActivity(ctx,0,intent,PendingIntent.FLAG_UPDATE_CURRENT|mutability,options);
 }
 private static void draw(Context ctx,AppWidgetManager manager,int id,Bundle size,boolean cover){
  NavigationRetirement.apply(ctx);
  if(cover){CoverUnlockReset.watch(ctx);DynamicClockDetails.sync(ctx);}
  if(Build.VERSION.SDK_INT>=31){
   try{drawCollection(ctx,manager,id,size,cover);return;}catch(RuntimeException ignored){}
  }
  RemoteViews v=new RemoteViews(ctx.getPackageName(),R.layout.cover_widget);
  SystemIcons system=new SystemIcons(ctx);
  int height=size==null?0:size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,0);
  int limit=height<=0?(cover?4:3):height<112?0:height<146?1:height<180?2:height<215?3:4;
  v.setTextViewTextSize(R.id.widget_clock,TypedValue.COMPLEX_UNIT_SP,height>0&&height<125?31:43);
  SharedPreferences fallbackPrefs=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  boolean only=cover&&fallbackPrefs.getBoolean(CoverAllowlist.ENABLED,false);
  java.util.Set<String> allowed=fallbackPrefs.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet());
  int row=0;
  for(String pin:fallbackPrefs.getString("pins","").split("\\n")){
   if(row>=limit)break;
   ComponentName target=ComponentName.unflattenFromString(pin);if(target==null||!CoverAllowlist.allows(only,allowed,target.getPackageName()))continue;
   try{
    ActivityInfo app=ctx.getPackageManager().getActivityInfo(target,0);
    if(!app.exported||!app.enabled)continue;
    v.setContentDescription(SLOTS[row],app.loadLabel(ctx.getPackageManager()));
    int requested=AppIconSize.view(fallbackPrefs,22);
    int iconDp=Build.VERSION.SDK_INT>=31?requested:Math.min(22,requested);
    if(Build.VERSION.SDK_INT>=31){
     v.setViewLayoutWidth(ICONS[row],iconDp,TypedValue.COMPLEX_UNIT_DIP);
     v.setViewLayoutHeight(ICONS[row],iconDp,TypedValue.COMPLEX_UNIT_DIP);
     v.setViewLayoutHeight(SLOTS[row],AppIconSize.row(32,iconDp),TypedValue.COMPLEX_UNIT_DIP);
    }else{
     int inset=Math.round((22-iconDp)*ctx.getResources().getDisplayMetrics().density/2f);
     v.setViewPadding(ICONS[row],inset,inset,inset,inset);
    }
    Icon icon=system.widgetIcon(target,null,app.getIconResource(),iconDp);
    if(icon!=null)v.setImageViewIcon(ICONS[row],icon);
    v.setViewVisibility(SLOTS[row],View.VISIBLE);
    v.setOnClickPendingIntent(SLOTS[row],open(ctx,id,row+1,target,cover));
    row++;
   }catch(PackageManager.NameNotFoundException ignored){}
  }
  for(int j=row;j<ROWS.length;j++)v.setViewVisibility(SLOTS[j],View.GONE);
  manager.updateAppWidget(id,v);
 }

 private static String bucket(String s){
  String n=Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}+","").trim().toUpperCase(Locale.ROOT);
  return !n.isEmpty()&&n.charAt(0)>='A'&&n.charAt(0)<='Z'?n.substring(0,1):"#";
 }
 private static final class Entry {
  final ComponentName component;
  final String label, group;
  final ResolveInfo resolved;
  Entry(ComponentName component,String label,ResolveInfo resolved){this.component=component;this.label=label;this.group=bucket(label);this.resolved=resolved;}
 }
 private static final int[][] FONT_ROW_LAYOUTS={
  {R.layout.widget_app_row,R.layout.widget_app_row_manrope,R.layout.widget_app_row_serif,R.layout.widget_app_row_mono},
  {R.layout.widget_app_section,R.layout.widget_app_section_manrope,R.layout.widget_app_section_serif,R.layout.widget_app_section_mono},
  {R.layout.widget_cover_section,R.layout.widget_cover_section_manrope,R.layout.widget_cover_section_serif,R.layout.widget_cover_section_mono},
  {R.layout.widget_letter_page,R.layout.widget_letter_page_manrope,R.layout.widget_letter_page_serif,R.layout.widget_letter_page_mono},
  {R.layout.widget_settings_footer,R.layout.widget_settings_footer_manrope,R.layout.widget_settings_footer_serif,R.layout.widget_settings_footer_mono},
 };
 private static int widgetFontLayout(Context ctx,int plain){
  int font=SliverFonts.choice(ctx);
  if(font!=SliverFonts.DEFAULT)
   for(int[] row:FONT_ROW_LAYOUTS)if(row[0]==plain)return row[font];
  return plain;
 }
 private static RemoteViews section(Context ctx,String label,boolean cover,int accent){
  RemoteViews v=new RemoteViews(ctx.getPackageName(),widgetFontLayout(ctx,cover?R.layout.widget_cover_section:R.layout.widget_app_section));
  v.setTextViewText(R.id.widget_app_label,label);
  v.setTextColor(R.id.widget_app_label,accent);
  if(cover)v.setContentDescription(R.id.widget_app_label,"#".equals(label)?"Other app names":"Letter "+label);
  return v;
 }
 private static RemoteViews item(Context ctx,Entry app,boolean showName,SystemIcons system,int rowHeight,int labelColor,boolean cover){
  return item(ctx,app,showName,system,rowHeight,labelColor,cover,AppIconSize.view(ctx,28));
 }
 private static RemoteViews item(Context ctx,Entry app,boolean showName,SystemIcons system,int rowHeight,int labelColor,boolean cover,int iconDp){
  RemoteViews v=new RemoteViews(ctx.getPackageName(),widgetFontLayout(ctx,R.layout.widget_app_row));
  v.setTextViewText(R.id.widget_app_label,showName?app.label:"");
  v.setTextColor(R.id.widget_app_label,labelColor);
  String pkg=app.component.getPackageName();
  String notice=cover?WidgetNoticeIndex.preview(ctx,pkg):null;
  v.setViewVisibility(R.id.widget_app_label,showName&&notice==null?View.VISIBLE:View.GONE);
  v.setViewVisibility(R.id.widget_app_notice,notice==null?View.GONE:View.VISIBLE);
  v.setViewVisibility(R.id.widget_app_open_space,showName&&notice==null?View.GONE:View.VISIBLE);
  // RemoteViews can reuse the row; overwrite old badge text and tap data.
  v.setTextViewText(R.id.widget_notice_app,notice==null?"":app.label);
  v.setTextViewText(R.id.widget_notice_preview,notice==null?"":notice);
  if(notice==null){
   Intent open=new Intent().putExtra("component",app.component.flattenToString());
   v.setOnClickFillInIntent(R.id.widget_app_notice,open);
   v.setOnClickFillInIntent(R.id.widget_notice_preview,open);
   v.setOnClickFillInIntent(R.id.widget_notice_chevron,open);
   v.setOnClickFillInIntent(R.id.widget_notice_app,open);
   v.setContentDescription(R.id.widget_app_notice,"");
  }
  if(notice!=null){
   SharedPreferences noticeTheme=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
   int noticeAccent=SliverTheme.coverAccent(noticeTheme.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER),
    noticeTheme.getInt(SliverTheme.SURFACE_KEY,0),noticeTheme.getInt(SliverTheme.COVER_KEY,0),noticeTheme.getInt(SliverTheme.OPACITY_KEY,100));
   v.setTextColor(R.id.widget_notice_app,labelColor);
   v.setTextColor(R.id.widget_notice_preview,SliverTheme.mix(labelColor,noticeAccent,48));
   v.setTextColor(R.id.widget_notice_chevron,noticeAccent);
   v.setViewVisibility(R.id.widget_notice_app,rowHeight>=37?View.VISIBLE:View.GONE);
   v.setContentDescription(R.id.widget_app_notice,"Expand "+app.label+" notification preview");
   Intent openNotice=new Intent().putExtra("notification_package",pkg);
   v.setOnClickFillInIntent(R.id.widget_app_notice,openNotice);
   v.setOnClickFillInIntent(R.id.widget_notice_preview,openNotice);
   v.setOnClickFillInIntent(R.id.widget_notice_chevron,openNotice);
   v.setOnClickFillInIntent(R.id.widget_notice_app,openNotice);
  }
  v.setContentDescription(R.id.widget_app_row,app.label);
  v.setViewLayoutHeight(R.id.widget_app_row,AppIconSize.row(rowHeight,iconDp),TypedValue.COMPLEX_UNIT_DIP);
  // Set the standard size explicitly as well: hosts can reuse a previously resized row.
  v.setViewLayoutWidth(R.id.widget_app_icon,iconDp,TypedValue.COMPLEX_UNIT_DIP);
  v.setViewLayoutHeight(R.id.widget_app_icon,iconDp,TypedValue.COMPLEX_UNIT_DIP);
  Icon icon=system.widgetIcon(app.component,app.resolved,app.resolved.getIconResource(),iconDp);
  if(icon!=null)v.setImageViewIcon(R.id.widget_app_icon,icon);
  Intent openApp=new Intent().putExtra("component",app.component.flattenToString());
  v.setOnClickFillInIntent(R.id.widget_app_row,openApp);
  v.setOnClickFillInIntent(R.id.widget_app_icon,openApp);
  v.setOnClickFillInIntent(R.id.widget_app_label,openApp);
  v.setOnClickFillInIntent(R.id.widget_app_open_space,openApp);
  return v;
 }
 private static void drawCollection(Context ctx,AppWidgetManager manager,int id,Bundle size,boolean cover){
  PackageManager pm=ctx.getPackageManager();
  SharedPreferences widgetPrefs=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  boolean only=cover&&widgetPrefs.getBoolean(CoverAllowlist.ENABLED,false);
  java.util.Set<String> allowed=widgetPrefs.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet());
  String[] pins=widgetPrefs.getString("pins","").split("\n");
  HashSet<String> pinnedComponents=new HashSet<>();for(String p:pins)pinnedComponents.add(p);
  LinkedHashMap<String,Entry> byPackage=new LinkedHashMap<>();
  Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  for(ResolveInfo result:pm.queryIntentActivities(query,0)){
   ActivityInfo a=result.activityInfo;if(a==null||!a.exported||!a.enabled||ctx.getPackageName().equals(a.packageName))continue;
   if(!CoverAllowlist.allows(only,allowed,a.packageName))continue;
   ComponentName component=new ComponentName(a.packageName,a.name);
   CharSequence l=result.loadLabel(pm);String text=l==null?a.packageName:l.toString().trim();if(text.isEmpty())text=a.packageName;
   Entry old=byPackage.get(a.packageName);if(old!=null&&!pinnedComponents.contains(component.flattenToString()))continue;
   byPackage.put(a.packageName,new Entry(component,text,result));
  }
  final Collator collator=Collator.getInstance();collator.setStrength(Collator.PRIMARY);
  ArrayList<Entry> alphabet=new ArrayList<>(byPackage.values());
  alphabet.sort(new java.util.Comparator<Entry>(){public int compare(Entry a,Entry b){
   if(!a.group.equals(b.group)){if(a.group.equals("#"))return 1;if(b.group.equals("#"))return -1;return a.group.compareTo(b.group);}
   return collator.compare(a.label,b.label);
  }});
  int height=size==null?0:size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,0);
  if(cover&&height<120)height=339;
  if(height==0)height=190;
  boolean labels=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("drawer_labels",true);
  boolean compact=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("compact_rows",false);
  SystemIcons system=new SystemIcons(ctx);
  ArrayList<Entry> favorite=new ArrayList<>();
  for(String pin:pins){
   ComponentName component=ComponentName.unflattenFromString(pin);if(component==null)continue;
   Entry app=byPackage.get(component.getPackageName());if(app!=null&&component.equals(app.component))favorite.add(app);
  }
  boolean clock=widgetPrefs.getBoolean("widget_clock_enabled",true);
  int style=cover?CoverClockStyle.valid(widgetPrefs.getInt(CLOCK_SKIN,0)):CoverClockStyle.CLASSIC;
  int rawAccent=widgetPrefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER);
  int coverSurface=widgetPrefs.getInt(SliverTheme.SURFACE_KEY,0), coverFinish=widgetPrefs.getInt(SliverTheme.COVER_KEY,0),
   coverOpacity=widgetPrefs.getInt(SliverTheme.OPACITY_KEY,100);
  boolean blush=cover&&SliverTheme.lightCover(coverSurface,coverFinish,coverOpacity);
  int accent=cover?SliverTheme.coverAccent(rawAccent,coverSurface,coverFinish,coverOpacity):SliverTheme.readable(rawAccent);
  int labelColor=cover?(blush?SliverTheme.coverInk(coverSurface):SliverTheme.label(rawAccent)):0xfff6f8fd;
  if(cover&&blush&&DesignEditions.paper(coverSurface))system.setCoverOutlineInk(labelColor);
  if(cover){
   java.util.Set<String> hidden=widgetPrefs.getStringSet("hidden_cover_packages",java.util.Collections.<String>emptySet());
   if(!hidden.isEmpty()){
    java.util.Iterator<Entry> rows=alphabet.iterator();
    while(rows.hasNext()){
     Entry app=rows.next();
     if(!CoverAllowlist.visible(only,allowed,hidden,app.component.getPackageName(),pinnedComponents.contains(app.component.flattenToString())))rows.remove();
    }
   }
  }
  FavoriteGroups folders=cover&&widgetPrefs.getBoolean(FavoriteGroups.ENABLED,false)?FavoriteGroups.read(widgetPrefs):null;
  boolean showFolders=folders!=null&&folders.any();
  int group=showFolders?widgetPrefs.getInt(FavoriteGroups.selected(id),-1):-1;
  boolean groupOpen=showFolders&&folders.active(group);
  boolean tapPages=cover&&!groupOpen&&widgetPrefs.getBoolean(TapPages.ENABLED,false);
  boolean cards=cover&&!groupOpen&&!tapPages&&widgetPrefs.getBoolean(CoverCards.ENABLED,false);
  boolean scrollCards=cover&&!groupOpen&&!tapPages&&!cards&&widgetPrefs.getBoolean(CoverCards.SCROLL_CARDS,false);
  boolean favoritesScrub=cover&&!groupOpen&&!tapPages&&!cards&&(scrollCards||widgetPrefs.getBoolean(CoverCards.LIST_SCRUB,false));
  if(cards&&widgetPrefs.getBoolean(CoverCards.indexKey(id),false)){
   showIndex(ctx,manager,id,alphabet,true,widgetPrefs.getString(CoverCards.pageKey(id),CoverCards.HOME));return;
  }
  if(!cover&&widgetPrefs.getBoolean("widget_index_open_"+id,false)){
   showIndex(ctx,manager,id,alphabet,false,"");return;
  }
  String jump=widgetPrefs.getString("widget_jump_"+id,"");
  String topLetter=cover&&!groupOpen&&TapPages.mode(widgetPrefs)==0&&widgetPrefs.getBoolean(CoverExtras.JUMP,false)
   ?widgetPrefs.getString(letterTopKey(id),""):"";
  int letterStart=-1;
  if(!topLetter.isEmpty())for(int i=0;i<alphabet.size();i++){
   if(topLetter.equals(alphabet.get(i).group)){letterStart=i;break;}
  }
  boolean letterTop=letterStart>=0;
  if(!cover&&widgetPrefs.getBoolean("widget_single_cards",false)){
   try{drawPages(ctx,manager,id,cover,height,favorite,alphabet,labels,system,compact,clock,jump);return;}catch(RuntimeException ignored){}
  }
  java.util.List<String> cardKeys=java.util.Collections.singletonList(CoverCards.HOME);
  String card=CoverCards.HOME;
  int cardIndex=0,cardCount=0;
  if(cards){
   java.util.ArrayList<String> groups=new java.util.ArrayList<>();
   for(Entry app:alphabet)groups.add(app.group);
   cardKeys=CoverCards.pages(groups);
   cardIndex=CoverCards.position(cardKeys,widgetPrefs.getString(CoverCards.pageKey(id),CoverCards.HOME));
   card=cardKeys.get(cardIndex);
  }
  RemoteViews.RemoteCollectionItems.Builder data=new RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(19);
  int glance=cover?GlanceSlot.mode(ctx):GlanceSlot.EVENT;
  boolean agenda=(cover&&SmartGlance.enabled(ctx)&&SmartGlance.read(ctx)!=null)||(glance==GlanceSlot.EVENT?WidgetStatus.agendaEnabled(ctx):glance!=GlanceSlot.HIDE);
  int sharedIcon=AppIconSize.view(widgetPrefs,28);
  int drawerHeight=AppIconSize.row(compact?WidgetViewport.COMPACT_ROW:WidgetViewport.STANDARD_ROW,sharedIcon);
  boolean liveGranted=cover&&LabNotifications.granted(ctx);
  WidgetLiveMedia.Snapshot media=liveGranted?WidgetLiveMedia.snapshot(ctx):null;
  int liveHeight=media==null?0:46;
  int extraBattery=cover&&style!=CoverClockStyle.ETCH&&style!=CoverClockStyle.SPLIT&&style!=CoverClockStyle.SOLAR_SPLIT&&batteryMode(ctx)!=2&&inlineBattery(ctx,clock,CoverClockStyle.layout(style))?16:0;
  int available=WidgetViewport.withClockSpace(height,clock,style==CoverClockStyle.COMPACT,agenda)-liveHeight-extraBattery-(showFolders?FavoriteGroups.BAR_DP:0);
  int favoriteHeight=cover?WidgetViewport.favoriteRowHeight(available-(cards?48:0),favorite.size(),clock,compact,agenda):drawerHeight;
  int favoriteIcon=cover?AppIconSize.favorite(widgetPrefs):sharedIcon;
  favoriteHeight=FavoriteIcons.rowHeight(favoriteHeight,favoriteIcon);
  int row=0,targetRow="☆".equals(jump)?0:-1;
  int tapCount=1,tapPage=0,tapFavoritePages=1;
  String tapLetters=null;
  boolean tapPicking=tapPages&&widgetPrefs.getBoolean(TapPages.picker(id),false);
  RemoteViews tapPicker=null;
  if(tapPages){
   int tapFavoriteHeight=FavoriteIcons.rowHeight(drawerHeight,favoriteIcon);
   int perFavorites=TapPages.rows(available,clock,agenda,tapFavoriteHeight);
   int per=TapPages.rows(available,clock,agenda,drawerHeight);
   tapFavoritePages=Math.max(1,TapPages.count(favorite.size(),perFavorites));
   int alphabetPages=TapPages.count(alphabet.size(),per);
   tapCount=tapFavoritePages+alphabetPages+1; // final dedicated Settings page
   tapPage=TapPages.select(widgetPrefs.getInt(TapPages.key(id),0),tapCount);
   if(tapPicking)tapPicker=tapPagePicker(ctx,id,alphabet,per,tapFavoritePages,tapCount,tapPage,accent);
   else if(tapPage+1==tapCount)data.addItem(stable("settings"),settingsRow(ctx,accent));
   else{
    boolean pinned=tapPage<tapFavoritePages;
    ArrayList<Entry> pageApps=pinned?favorite:alphabet;
    int rows=pinned?perFavorites:per;
    int start=(pinned?tapPage:tapPage-tapFavoritePages)*rows;
    int end=Math.min(start+rows,pageApps.size());
    if(!pinned&&start<end){
     String first=pageApps.get(start).group,last=pageApps.get(end-1).group;
     tapLetters=first.equals(last)?first:first+"–"+last;
    }
    for(int i=start;i<end;i++){
     Entry app=pageApps.get(i);
     data.addItem(stable((pinned?"tap-favorite:":"tap-app:")+app.component.flattenToString()),
      item(ctx,app,labels,system,pinned?tapFavoriteHeight:drawerHeight,labelColor,true,pinned?favoriteIcon:sharedIcon));
    }
   }
   targetRow=0;
  }
  if(!letterTop&&!groupOpen&&!tapPages&&(!cards||card.isEmpty()))for(Entry app:favorite){
   data.addItem(stable("favorite:"+app.component.flattenToString()),item(ctx,app,false,system,favoriteHeight,labelColor,cover,favoriteIcon));row++;
  }
  if(groupOpen){
   java.util.Set<String> packages=folders.members.get(group);
   int visible=0;
   for(Entry app:alphabet)if(packages.contains(app.component.getPackageName())){
    data.addItem(stable("folder:"+app.component.flattenToString()),item(ctx,app,true,system,drawerHeight,labelColor,true,sharedIcon));visible++;
   }
   if(visible==0)data.addItem(stable("folder-empty"),section(ctx,"No cover apps available",true,accent));
  }else if(tapPages){ /* bounded page already populated above */ }else if(cards){
   if(!card.isEmpty()){
    for(Entry app:alphabet)if(card.equals(app.group)){
     data.addItem(stable("card:"+app.component.flattenToString()),item(ctx,app,labels,system,drawerHeight,labelColor,cover));cardCount++;
    }
   }
   // Settings is a distinct footer on Favorites and the final letter card.
   if(card.isEmpty()||cardIndex+1==cardKeys.size())data.addItem(stable("settings"),settingsRow(ctx,accent));
   targetRow=0;
  }else if(favoritesScrub){
   // This is deliberately a different browsing mode: the widget never holds
   // unpinned apps. The native scrub browser owns A–Z and its top alignment.
   targetRow=0;
  }else{
   int gap=cover?WidgetViewport.coverGap(available,row,clock,favoriteHeight,agenda)
    :Math.min(480,Math.max(0,height-(clock?(height<130?61:93):76)-(agenda?27:0)-row*drawerHeight+12));
   if(!letterTop&&gap>0&&!alphabet.isEmpty()){
    RemoteViews space=new RemoteViews(ctx.getPackageName(),R.layout.widget_home_gap);
    space.setViewLayoutHeight(R.id.widget_home_gap,gap,TypedValue.COMPLEX_UNIT_DIP);
    data.addItem(stable("gap"),space);row++;
   }
   int continuousHeight=WidgetViewport.continuousAppRowHeight(drawerHeight,cover,
    cover&&widgetPrefs.getBoolean(CoverCards.ROOMY_CONTINUOUS,false));
   String last="";
   // Rotate only after an explicit jump. The selected header is row zero
   // even for Z; earlier letters remain accessible below the wrap.
   int start=letterTop?letterStart:0;
   for(int i=0;i<alphabet.size();i++){
    int position=i+start;
    if(position>=alphabet.size())position-=alphabet.size();
    if(letterTop&&i>0&&position==0){
     data.addItem(stable("letter-wrap"),section(ctx,"Back to A–Z",true,accent));row++;
     last="";
    }
    Entry app=alphabet.get(position);
    if(!app.group.equals(last)){
     if(cover&&!last.isEmpty()){
      RemoteViews gapRow=new RemoteViews(ctx.getPackageName(),R.layout.widget_home_gap);
      gapRow.setViewLayoutHeight(R.id.widget_home_gap,10,TypedValue.COMPLEX_UNIT_DIP);
      data.addItem(stable("section-gap:"+app.group),gapRow);row++;
     }
     if(app.group.equals(jump))targetRow=row;
     data.addItem(stable("letter:"+app.group),section(ctx,app.group,cover,accent));row++;last=app.group;
    }
    data.addItem(stable("app:"+app.component.flattenToString()),item(ctx,app,labels,system,continuousHeight,labelColor,cover));row++;
   }
   if(letterTop&&!favorite.isEmpty()){
    data.addItem(stable("letter-favorites"),section(ctx,"Favorites",true,accent));
    for(Entry app:favorite)data.addItem(stable("favorite:"+app.component.flattenToString()),
     item(ctx,app,false,system,favoriteHeight,labelColor,true,favoriteIcon));
   }
   data.addItem(stable("settings"),settingsRow(ctx,accent));
  }
  int layout=cover?CoverClockStyle.layout(style):R.layout.cover_scroll;
  // On an explicit Continuous List reset the nested ListView already gets
  // a new ID. Switch the entire root too so the host cannot reapply its tree.
  boolean freshRoot=cover&&TapPages.mode(widgetPrefs)==0&&widgetPrefs.getBoolean(exitListKey(id),false);
  RemoteViews root=new RemoteViews(ctx.getPackageName(),freshRoot?CoverReturnLayouts.fresh(layout):layout);
  int listId=collectionViewId(widgetPrefs,id,cover);
  if(cover){
   int stableList=NavigationChoices.coverCollectionId(TapPages.mode(widgetPrefs),
    widgetPrefs.getInt(collectionEpoch(id),0),tapPage,groupOpen?group:-1);
   root.removeAllViews(R.id.widget_list_slot);
   if(tapPicker!=null)root.addView(R.id.widget_list_slot,tapPicker);
   else root.addStableView(R.id.widget_list_slot,new RemoteViews(ctx.getPackageName(),
    listId==R.id.widget_app_list_after_exit?R.layout.widget_cover_collection_after_exit:R.layout.widget_cover_collection),stableList);
  }
  if(style==CoverClockStyle.CLASSIC&&height>0&&height<130)root.setTextViewTextSize(R.id.widget_clock,TypedValue.COMPLEX_UNIT_SP,31);
  if(!tapPicking)root.setRemoteAdapter(listId,data.build());
  decorateHeader(ctx,root,id,cover,clock,widgetPrefs.getString("widget_last_letter_"+id,""));
  if(cover){
   decorateLive(ctx,root,id,media,accent);
   showFavoriteGroups(ctx,root,id,folders,groupOpen?group:-1,accent);
   if(tapPages)styleTapPages(ctx,root,id,tapPage,tapCount,tapFavoritePages,accent,tapPicking,tapLetters,widgetPrefs.getBoolean(CoverCards.ARROWS,true));
   else styleCards(ctx,root,id,cards,cardKeys,cardIndex,cardCount,accent,alphabet);
   boolean listScrub=favoritesScrub;
   boolean quick=listScrub&&!scrollCards&&widgetPrefs.getBoolean(CoverCards.QUICK_EDGE,false);
   root.setViewVisibility(R.id.widget_quick_scrub_edge,quick?View.VISIBLE:View.GONE);
   root.setViewVisibility(R.id.widget_search,scrollCards?View.GONE:View.VISIBLE);
   boolean letterJump=TapPages.mode(widgetPrefs)==0&&widgetPrefs.getBoolean(CoverExtras.JUMP,false)&&!alphabet.isEmpty();
   root.setViewVisibility(R.id.widget_list_scrub,listScrub&&!quick||letterJump?View.VISIBLE:View.GONE);
   if(letterJump){
    java.util.LinkedHashSet<String> letters=new java.util.LinkedHashSet<>();
    for(Entry app:alphabet)letters.add(app.group);
    Intent jumpIntent=new Intent(ctx,CoverLetterJump.class).setData(Uri.parse("sliver://cover-tool/"+id+"/letters"))
     .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("letters",android.text.TextUtils.join("",letters))
     .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
    root.setImageViewIcon(R.id.widget_list_scrub,Icon.createWithResource(ctx,R.drawable.widget_scrub).setTint(accent));
    root.setContentDescription(R.id.widget_list_scrub,"Jump to a letter");
    root.setOnClickPendingIntent(R.id.widget_list_scrub,pending(ctx,jumpIntent,true,PendingIntent.FLAG_IMMUTABLE));
   }
   int tool=CoverExtras.tool(widgetPrefs.getInt(CoverExtras.TOOL,0));
   java.util.ArrayList<String> recentPins=new java.util.ArrayList<>();
   for(Entry entry:favorite)recentPins.add(entry.component.getPackageName());
   java.util.HashSet<String> shownPackages=new java.util.HashSet<>(recentPins);
   for(Entry entry:alphabet)shownPackages.add(entry.component.getPackageName());
   java.util.List<String> recent=Recents.read(widgetPrefs);
   int widgetWidth=size==null?0:size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0);
   boolean fits=widgetWidth<=0||widgetWidth>=360;
   boolean showTool=fits&&((tool==CoverExtras.SWITCH&&CoverExtras.previous(recent,shownPackages)!=null)
    ||(tool==CoverExtras.SHUFFLE&&!recentPins.isEmpty()));
   root.setViewVisibility(R.id.widget_quick_tool,showTool?View.VISIBLE:View.GONE);
   if(showTool){
    root.setImageViewIcon(R.id.widget_quick_tool,Icon.createWithResource(ctx,tool==CoverExtras.SWITCH
     ?R.drawable.widget_tool_switch:R.drawable.widget_tool_dice).setTint(accent));
    root.setContentDescription(R.id.widget_quick_tool,tool==CoverExtras.SWITCH?"Switch to previous app":"Open a random Favorite");
    Intent action=new Intent(ctx,WidgetLaunch.class).setData(Uri.parse("sliver://cover-tool/"+id+"/quick-tool/"+tool))
     .putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id).putExtra(CoverExtras.ACTION,tool).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    root.setOnClickPendingIntent(R.id.widget_quick_tool,pending(ctx,action,true,PendingIntent.FLAG_IMMUTABLE));
   }
   if(listScrub){
    java.util.ArrayList<String> groups=new java.util.ArrayList<>();for(Entry app:alphabet)groups.add(app.group);
    java.util.List<String> listKeys=CoverCards.pages(groups);
    if(listKeys.size()==1)listKeys=java.util.Arrays.asList(CoverCards.HOME,CoverCards.OTHERS);
    int current=CoverCards.position(listKeys,widgetPrefs.getString("widget_last_letter_"+id,""));
    root.setImageViewIcon(R.id.widget_list_scrub,Icon.createWithResource(ctx,R.drawable.widget_scrub).setTint(accent));
    root.setContentDescription(R.id.widget_list_scrub,scrollCards?"Open Scroll Cards":"Scrub through app letters");
    java.util.List<Entry> scrubPins=!scrollCards&&widgetPrefs.getBoolean(CoverCards.SCRUB_FAVORITES,false)?
     favorite:java.util.Collections.<Entry>emptyList();
    PendingIntent panel=scrubPending(ctx,id,listKeys,current,alphabet,!scrollCards,quick,scrubPins);
    if(quick)root.setOnClickPendingIntent(R.id.widget_quick_scrub_edge,panel);
    else root.setOnClickPendingIntent(R.id.widget_list_scrub,panel);
   }
   int finish=SliverTheme.finish(widgetPrefs.getInt(SliverTheme.COVER_KEY,0));
   int opacity=SliverTheme.opacity(widgetPrefs.getInt(SliverTheme.OPACITY_KEY,100));
   boolean creamGradient=SliverTheme.creamGradient(coverSurface,finish)&&opacity>0;
   boolean orbit=SliverTheme.orbitGlow(coverSurface,finish)&&opacity>0;
   root.setInt(R.id.widget_cover_surface,"setBackgroundColor",creamGradient?0:SliverTheme.backdrop(coverSurface,rawAccent,finish,opacity));
   root.setViewVisibility(R.id.widget_cover_gradient,creamGradient||orbit?View.VISIBLE:View.GONE);
   if(orbit){
    root.setImageViewResource(R.id.widget_cover_gradient,R.drawable.widget_orbit_soft);
    root.setInt(R.id.widget_cover_gradient,"setImageAlpha",SliverTheme.orbitAlpha(opacity));
   }else if(creamGradient){
    root.setImageViewResource(R.id.widget_cover_gradient,R.drawable.widget_cream_gradient);
    root.setInt(R.id.widget_cover_gradient,"setImageAlpha",SliverTheme.creamGradientAlpha(finish,opacity));
   }
   WidgetWallpaper.apply(ctx,root,finish==SliverTheme.PHOTO?opacity:0);
   int edition=DesignEditions.artwork(coverSurface,finish,opacity);
   root.setViewVisibility(R.id.widget_edition_art,edition==0?View.GONE:View.VISIBLE);
   if(edition!=0){
    root.setImageViewResource(R.id.widget_edition_art,edition);
    root.setInt(R.id.widget_edition_art,"setImageAlpha",255*opacity/100);
   }
   boolean showSky=SliverTheme.pixelArt(coverSurface,coverFinish,coverOpacity);
   root.setViewVisibility(R.id.widget_pixel_sky,showSky?View.VISIBLE:View.GONE);
   if(showSky)root.setImageViewResource(R.id.widget_pixel_sky,
    coverSurface==SliverTheme.CREAM_SURFACE?R.drawable.widget_cream_sky:coverSurface==SliverTheme.MAUVE_SURFACE?R.drawable.widget_mauve_sky:coverSurface==SliverTheme.STRAWBERRY_SURFACE?R.drawable.widget_strawberry_sky:R.drawable.widget_pixel_sky);
   boolean neutralClock=SliverTheme.whiteClock(coverSurface);
   if(neutralClock||blush||widgetPrefs.getBoolean(SliverTheme.TINT_KEY,false))
    for(int viewId:CoverClockStyle.tintExtras(style))root.setTextColor(viewId,neutralClock?0xffffffff:accent);
   int[] taps=CoverClockStyle.tapExtras(style);
   if(taps.length>0){
    PendingIntent agendaTap=coverAgenda(ctx,id);
    for(int viewId:taps)root.setOnClickPendingIntent(viewId,agendaTap);
   }
  }
  // One UI can restore a recycled ListView's old scroll even after replacing
  // its collection. Anchor explicit resets to the first Favorites row.
  if(!letterTop&&!tapPicking&&(targetRow>0||targetRow==0&&(!cover||"☆".equals(jump))))
   root.setScrollPosition(listId,targetRow);
  Intent target=new Intent(ctx,WidgetLaunch.class).setData(Uri.parse("sliver://collection/"+id)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  if(cover)target.putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id);
  if(!tapPicking)root.setPendingIntentTemplate(listId,pending(ctx,target,cover,PendingIntent.FLAG_MUTABLE));
  publish(ctx,manager,id,root,layout);
  if(!jump.isEmpty())widgetPrefs.edit().remove("widget_jump_"+id).apply();
 }
 private static long stable(String value){
  long hash=0xcbf29ce484222325L;
  for(int i=0;i<value.length();i++){hash^=value.charAt(i);hash*=0x100000001b3L;}
  return hash&Long.MAX_VALUE;
 }
 private static RemoteViews settingsRow(Context ctx,int accent){
  RemoteViews v=new RemoteViews(ctx.getPackageName(),widgetFontLayout(ctx,R.layout.widget_settings_footer));
  v.setImageViewIcon(R.id.widget_settings_icon,Icon.createWithResource(ctx,R.drawable.widget_gear).setTint(accent));
  v.setTextColor(R.id.widget_settings_label,accent);v.setTextColor(R.id.widget_settings_arrow,accent);
  v.setOnClickFillInIntent(R.id.widget_settings_footer,new Intent().putExtra("settings",true));
  return v;
 }
 private static final int[] PAGE_ROWS={R.id.pager_row_0,R.id.pager_row_1,R.id.pager_row_2,R.id.pager_row_3,R.id.pager_row_4,R.id.pager_row_5};
 private static final int[] PAGE_ICONS={R.id.pager_icon_0,R.id.pager_icon_1,R.id.pager_icon_2,R.id.pager_icon_3,R.id.pager_icon_4,R.id.pager_icon_5};
 private static final int[] PAGE_NAMES={R.id.pager_name_0,R.id.pager_name_1,R.id.pager_name_2,R.id.pager_name_3,R.id.pager_name_4,R.id.pager_name_5};
 private static RemoteViews page(Context ctx,String indicator){
  RemoteViews v=new RemoteViews(ctx.getPackageName(),widgetFontLayout(ctx,R.layout.widget_letter_page));
  v.setTextViewText(R.id.widget_page_indicator,indicator);
  return v;
 }
 private static final class Page {
  final String label,group;
  final ArrayList<Entry> entries;
  final boolean names, settings;
  Page(String group,String label,ArrayList<Entry> entries,boolean names,boolean settings){this.group=group;this.label=label;this.entries=entries;this.names=names;this.settings=settings;}
 }
 private static void addPages(ArrayList<Page> out,String key,ArrayList<Entry> entries,int per,boolean names){
  int total=Math.max(1,(entries.size()+per-1)/per);
  for(int n=0;n<total;n++){
   ArrayList<Entry> part=new ArrayList<>();
   for(int i=n*per;i<entries.size()&&i<(n+1)*per;i++)part.add(entries.get(i));
   out.add(new Page(key,total==1?key:key+"   "+(n+1)+"/"+total,part,names,false));
  }
 }
 private static PendingIntent navigate(Context ctx,int id,int page){
  Intent i=new Intent(ctx,WidgetPageNav.class).setData(Uri.parse("sliver://widget-page/"+id+"/"+page));
  i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);i.putExtra("page",page);
  return PendingIntent.getBroadcast(ctx,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 private static void drawPages(Context ctx,AppWidgetManager manager,int id,boolean cover,int height,ArrayList<Entry> favorites,
                               ArrayList<Entry> alphabet,boolean labels,SystemIcons system,boolean compact,boolean clock,String jump){
  int iconDp=AppIconSize.view(ctx,28);
  int pageRow=AppIconSize.row(compact?32:37,iconDp);
  int per=Math.max(1,Math.min(6,(height-(clock?(height<145?126:165):126)-(WidgetStatus.agendaEnabled(ctx)?27:0))/pageRow));
  ArrayList<Page> pages=new ArrayList<>();
  addPages(pages,"☆",favorites,per,false);
  LinkedHashMap<String,ArrayList<Entry>> groups=new LinkedHashMap<>();
  for(Entry app:alphabet){
   ArrayList<Entry> items=groups.get(app.group);
   if(items==null){items=new ArrayList<>();groups.put(app.group,items);}
   items.add(app);
  }
  for(java.util.Map.Entry<String,ArrayList<Entry>> group:groups.entrySet())addPages(pages,group.getKey(),group.getValue(),per,labels);
  pages.add(new Page("settings","",new ArrayList<Entry>(),true,true));
  int index=Math.max(0,Math.min(pages.size()-1,ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt("widget_page_"+id,0)));
  if(!jump.isEmpty()){
   for(int i=0;i<pages.size();i++)if(jump.equals(pages.get(i).group)){index=i;break;}
   ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).edit().putInt("widget_page_"+id,index).remove("widget_jump_"+id).apply();
  }
  Page info=pages.get(index);
  RemoteViews v=page(ctx,info.label);
  for(int i=0;i<info.entries.size();i++){
   Entry entry=info.entries.get(i);
   v.setViewVisibility(PAGE_ROWS[i],View.VISIBLE);
   v.setViewLayoutHeight(PAGE_ROWS[i],pageRow,TypedValue.COMPLEX_UNIT_DIP);
   v.setViewLayoutWidth(PAGE_ICONS[i],iconDp,TypedValue.COMPLEX_UNIT_DIP);
   v.setViewLayoutHeight(PAGE_ICONS[i],iconDp,TypedValue.COMPLEX_UNIT_DIP);
   v.setViewVisibility(PAGE_NAMES[i],info.names?View.VISIBLE:View.GONE);
   v.setTextViewText(PAGE_NAMES[i],info.names?entry.label:"");
   v.setContentDescription(PAGE_ROWS[i],entry.label);
   Icon icon=system.widgetIcon(entry.component,entry.resolved,entry.resolved.getIconResource(),iconDp);
   if(icon!=null)v.setImageViewIcon(PAGE_ICONS[i],icon);
   v.setOnClickPendingIntent(PAGE_ROWS[i],open(ctx,id,i+1,entry.component,cover));
  }
  if(info.settings){
   v.setViewVisibility(PAGE_ROWS[0],View.VISIBLE);
   v.setImageViewResource(PAGE_ICONS[0],R.drawable.widget_gear);
   v.setTextViewText(PAGE_NAMES[0],"Sliver settings");
   v.setContentDescription(PAGE_ROWS[0],"Sliver settings");
   Intent settings=new Intent(ctx,WidgetLaunch.class).setData(Uri.parse("sliver://widget-settings/"+id))
    .putExtra("settings",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   v.setOnClickPendingIntent(PAGE_ROWS[0],pending(ctx,settings,cover,PendingIntent.FLAG_IMMUTABLE));
  }
  RemoteViews root=new RemoteViews(ctx.getPackageName(),R.layout.cover_pages);
  if(height<145)root.setTextViewTextSize(R.id.widget_clock,TypedValue.COMPLEX_UNIT_SP,29);
  decorateHeader(ctx,root,id,cover,clock,info.group);
  root.removeAllViews(R.id.widget_page_slot);root.addView(R.id.widget_page_slot,v);
  root.setTextViewText(R.id.widget_page_count,(index+1)+" / "+pages.size());
  root.setViewVisibility(R.id.widget_page_prev,index==0?View.INVISIBLE:View.VISIBLE);
  root.setViewVisibility(R.id.widget_page_next,index+1>=pages.size()?View.INVISIBLE:View.VISIBLE);
  root.setViewVisibility(R.id.widget_page_end,index+1>=pages.size()?View.INVISIBLE:View.VISIBLE);
  root.setOnClickPendingIntent(R.id.widget_page_prev,navigate(ctx,id,Math.max(0,index-1)));
  root.setOnClickPendingIntent(R.id.widget_page_next,navigate(ctx,id,Math.min(pages.size()-1,index+1)));
  root.setOnClickPendingIntent(R.id.widget_page_end,navigate(ctx,id,pages.size()-1));
  publish(ctx,manager,id,root,R.layout.cover_pages);
 }
 private static final int[] LETTERS={R.id.widget_letter_a,R.id.widget_letter_b,R.id.widget_letter_c,R.id.widget_letter_d,R.id.widget_letter_e,R.id.widget_letter_f,R.id.widget_letter_g,R.id.widget_letter_h,R.id.widget_letter_i,R.id.widget_letter_j,R.id.widget_letter_k,R.id.widget_letter_l,R.id.widget_letter_m,R.id.widget_letter_n,R.id.widget_letter_o,R.id.widget_letter_p,R.id.widget_letter_q,R.id.widget_letter_r,R.id.widget_letter_s,R.id.widget_letter_t,R.id.widget_letter_u,R.id.widget_letter_v,R.id.widget_letter_w,R.id.widget_letter_x,R.id.widget_letter_y,R.id.widget_letter_z,R.id.widget_letter_misc};
 private static PendingIntent nav(Context ctx,int id,String request,String letter){
  Intent i=new Intent(ctx,WidgetPageNav.class).setData(Uri.parse("sliver://cover-nav/"+id+"/"+request+(letter==null?"":"/"+Uri.encode(letter))));
  i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);i.putExtra("nav",request);if(letter!=null)i.putExtra("letter",letter);
  return PendingIntent.getBroadcast(ctx,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 private static PendingIntent coverAgenda(Context ctx,int id){
  Intent i=new Intent(ctx,CoverTools.class).setData(Uri.parse("sliver://cover-tool/"+id+"/agenda"))
   .putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  return pending(ctx,i,true,PendingIntent.FLAG_IMMUTABLE);
 }
 private static PendingIntent coverEvent(Context ctx,int id,WidgetStatus.NextEvent next){
  Intent i=new Intent(ctx,CoverTools.class).setData(Uri.parse("sliver://cover-tool/"+id+"/event/"+next.eventId+"/"+next.begin))
   .putExtra(CoverTools.EXTRA_EVENT_ID,next.eventId).putExtra(CoverTools.EXTRA_EVENT_START,next.begin)
   .putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  return pending(ctx,i,true,PendingIntent.FLAG_IMMUTABLE);
 }
 private static void decorateLive(Context ctx,RemoteViews root,int id,WidgetLiveMedia.Snapshot state,int accent){
  root.setViewVisibility(R.id.widget_live_controls,state==null?View.GONE:View.VISIBLE);
  if(state==null)return;
  boolean titled=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean("widget_media_title",false)
   &&state.title!=null&&!state.title.trim().isEmpty();
  root.setTextViewText(R.id.widget_media_title,titled?state.title:"Now Playing");
  root.setTextColor(R.id.widget_media_title,accent);
  String status=state.playing?"Playing":"Paused";
  if(titled&&state.artist!=null)status=state.artist+" · "+status;
  root.setTextViewText(R.id.widget_media_state,status);
  root.setTextColor(R.id.widget_media_state,accent);
  root.setViewVisibility(R.id.widget_media_state,titled||!state.playing?View.VISIBLE:View.GONE);
  root.setContentDescription(R.id.widget_live_media,"Open current player");
  Intent media=new Intent(ctx,WidgetMedia.class).setData(Uri.parse("sliver://cover-tool/"+id+"/live-media"))
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  root.setOnClickPendingIntent(R.id.widget_live_media,pending(ctx,media,true,PendingIntent.FLAG_IMMUTABLE));
  mediaControl(ctx,root,id,state,R.id.widget_media_prev,"previous","Previous track",R.drawable.widget_player_previous,state.canPrevious,accent);
  mediaControl(ctx,root,id,state,R.id.widget_media_toggle,"toggle",state.playing?"Pause":"Play",state.playing?R.drawable.widget_player_pause:R.drawable.widget_player_play,state.canToggle,accent);
  mediaControl(ctx,root,id,state,R.id.widget_media_next,"next","Next track",R.drawable.widget_player_next,state.canNext,accent);
  mediaControl(ctx,root,id,state,R.id.widget_media_dismiss,"dismiss","Dismiss paused track",R.drawable.widget_player_dismiss,!state.playing,accent);
 }
 private static void mediaControl(Context ctx,RemoteViews root,int id,WidgetLiveMedia.Snapshot state,int view,String cmd,String description,int icon,boolean shown,int accent){
  root.setViewVisibility(view,shown?View.VISIBLE:View.GONE);
  if(!shown)return;
  root.setImageViewIcon(view,Icon.createWithResource(ctx,icon).setTint(accent));
  root.setContentDescription(view,description);
  Intent tap=new Intent(ctx,WidgetMediaAction.class).setData(Uri.parse("sliver://media-control/"+id+"/"+state.key+"/"+cmd))
   .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("track",state.key)
   .putExtra("command",cmd).putExtra("playing",state.playing);
  root.setOnClickPendingIntent(view,PendingIntent.getBroadcast(ctx,0,tap,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
 }
 private static void decorateHeader(Context ctx,RemoteViews root,int id,boolean cover,boolean clock,String letter){
  SharedPreferences theme=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  int rawAccent=theme.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER), surface=theme.getInt(SliverTheme.SURFACE_KEY,0),
   finish=theme.getInt(SliverTheme.COVER_KEY,0),opacity=theme.getInt(SliverTheme.OPACITY_KEY,100);
  boolean blush=cover&&SliverTheme.lightCover(surface,finish,opacity);
  int accent=cover?SliverTheme.coverAccent(rawAccent,surface,finish,opacity):SliverTheme.readable(rawAccent);
  boolean neutralClock=cover&&SliverTheme.whiteClock(surface);
  root.setTextColor(R.id.widget_date,neutralClock?0xffffffff:accent);
  root.setTextColor(R.id.widget_battery,accent);
  if(cover){
   int halo=WallpaperHalo.alpha(theme.getInt(WallpaperHalo.INTENSITY,WallpaperHalo.DEFAULT));
   boolean showHalo=theme.getBoolean(WallpaperHalo.ENABLED,false)&&halo>0;
   root.setViewVisibility(R.id.widget_wallpaper_halo,showHalo?View.VISIBLE:View.GONE);
   if(showHalo){
    root.setImageViewResource(R.id.widget_wallpaper_halo,WallpaperHalo.art(blush,WallpaperHalo.design(theme.getInt(WallpaperHalo.STYLE,0))));
    root.setInt(R.id.widget_wallpaper_halo,"setImageAlpha",halo);
   }
   root.setTextColor(R.id.widget_agenda_title,accent);
   root.setTextColor(R.id.widget_agenda_time,accent);
  }else root.setTextColor(R.id.widget_agenda,accent);
  if(neutralClock||blush||theme.getBoolean(SliverTheme.TINT_KEY,false))root.setTextColor(R.id.widget_clock,cover?SliverTheme.clockAccent(accent,surface,finish,opacity):accent);
  root.setViewVisibility(R.id.widget_clock,clock?View.VISIBLE:View.GONE);
  root.setViewVisibility(R.id.widget_date,clock?View.VISIBLE:View.GONE);
  if(cover){
   int clockStyle=CoverClockStyle.valid(theme.getInt(CLOCK_SKIN,0));
   if(CoverClockStyle.isCoverLayout(CoverReturnLayouts.logical(root.getLayoutId()))&&CoverClockStyle.layout(clockStyle)==CoverReturnLayouts.logical(root.getLayoutId()))
    DynamicClockDetails.widget(ctx,root,clockStyle,clock,accent,blush);
   root.setTextColor(R.id.widget_favorites_fallback,accent);
   root.setImageViewIcon(R.id.widget_search,Icon.createWithResource(ctx,R.drawable.widget_search_icon).setTint(accent));
   root.setViewVisibility(R.id.widget_clock_block,clock?View.VISIBLE:View.GONE);
   root.setViewVisibility(R.id.widget_favorites_fallback,clock?View.GONE:View.VISIBLE);
   PendingIntent favorites=nav(ctx,id,"favorites",null);
   root.setOnClickPendingIntent(R.id.widget_clock,coverAgenda(ctx,id));
   root.setOnClickPendingIntent(R.id.widget_favorites_fallback,favorites);
  }else{
   root.setOnClickPendingIntent(R.id.widget_alphabet_shortcut,nav(ctx,id,"index",null));
   root.setOnClickPendingIntent(R.id.widget_home_shortcut,nav(ctx,id,"favorites",null));
   if(letter!=null&&letter.matches("[A-Z#]")){
    root.setTextViewText(R.id.widget_alphabet_shortcut,letter+" ⌄");
    root.setContentDescription(R.id.widget_alphabet_shortcut,"Selected letter "+letter+". Choose another letter.");
   }
  }
  boolean battery=batteryMode(ctx)!=2;
  boolean inline=inlineBattery(ctx,clock,CoverReturnLayouts.logical(root.getLayoutId()));
  root.setViewVisibility(R.id.widget_battery,battery&&!inline?View.VISIBLE:View.GONE);
  if(cover){
   root.setViewVisibility(R.id.widget_battery_inline,battery&&inline?View.VISIBLE:View.GONE);
   if(CoverReturnLayouts.logical(root.getLayoutId())==R.layout.cover_home_split||CoverReturnLayouts.logical(root.getLayoutId())==R.layout.cover_home_solar_split)root.setViewVisibility(R.id.widget_split_battery_gap,battery&&inline?View.VISIBLE:View.GONE);
   root.setTextColor(R.id.widget_battery_inline,accent);
  }
  if(battery){
   root.setOnClickPendingIntent(inline?R.id.widget_battery_inline:R.id.widget_battery,nav(ctx,id,"battery",null));
   updateBattery(ctx,root);
  }
  if(cover){
   PixelWidgetClock.sync(ctx);
   if(PixelWidgetClock.style(CoverReturnLayouts.logical(root.getLayoutId()))>=0){
    root.setOnClickPendingIntent(R.id.widget_pixel_time,coverAgenda(ctx,id));
    PixelWidgetClock.apply(ctx,root,clock,false);
   }
  }
  PendingIntent cal;
  if(cover)cal=coverAgenda(ctx,id);
  else{
   Intent calendar=new Intent(ctx,WidgetLaunch.class).setData(Uri.parse("sliver://widget-calendar/"+id))
    .putExtra("calendar",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   cal=pending(ctx,calendar,false,PendingIntent.FLAG_IMMUTABLE);
  }
  root.setOnClickPendingIntent(R.id.widget_date,cal);if(!cover)root.setOnClickPendingIntent(R.id.widget_agenda,cal);
  if(cover){
   boolean capture=theme.getBoolean(QuickCapture.ENABLED,false);
   root.setViewVisibility(R.id.widget_quick_capture,capture?View.VISIBLE:View.GONE);
   if(capture){
    root.setImageViewIcon(R.id.widget_quick_capture,Icon.createWithResource(ctx,R.drawable.widget_capture_icon).setTint(accent));
    Intent jot=new Intent(ctx,QuickCapture.class).setData(Uri.parse("sliver://cover-tool/"+id+"/quick-capture"))
     .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
    root.setOnClickPendingIntent(R.id.widget_quick_capture,pending(ctx,jot,true,PendingIntent.FLAG_IMMUTABLE));
   }
   Intent search=new Intent(ctx,WidgetSearch.class).setData(Uri.parse("sliver://widget-search/"+id))
    .putExtra(WidgetLaunch.EXTRA_RESET_WIDGET_ID,id)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_TASK_ON_HOME);
   root.setOnClickPendingIntent(R.id.widget_search,pending(ctx,search,true,PendingIntent.FLAG_IMMUTABLE));
  }
  updateAgenda(ctx,root,id);
 }
 private static final int[] GROUP_BUTTONS={R.id.widget_favorite_group_0,R.id.widget_favorite_group_1,
  R.id.widget_favorite_group_2,R.id.widget_favorite_group_3,R.id.widget_favorite_group_4};
 private static void showFavoriteGroups(Context ctx,RemoteViews root,int id,FavoriteGroups folders,int current,int accent){
  boolean shown=folders!=null&&folders.any();
  root.setViewVisibility(R.id.widget_favorite_group_bar,shown?View.VISIBLE:View.GONE);
  if(!shown)return;
  for(int i=0;i<GROUP_BUTTONS.length;i++){
   int button=GROUP_BUTTONS[i],slot=i-1;
   boolean on=i==0||folders.active(slot);
   root.setViewVisibility(button,on?View.VISIBLE:View.GONE);
   if(!on)continue;
   String name=i==0?"Favorites":folders.names[slot];
   boolean active=slot==current;
   root.setTextViewText(button,name);
   root.setContentDescription(button,name+(active?", selected":""));
   root.setTextColor(button,accent);
   root.setInt(button,"setBackgroundColor",active?(accent&0x00ffffff)|0x24000000:0);
   root.setOnClickPendingIntent(button,nav(ctx,id,FavoriteGroups.ACTION,Integer.toString(slot)));
  }
 }
 private static void styleTapPages(Context ctx,RemoteViews root,int id,int page,int count,int favoritePages,int accent,boolean picking,String letters,boolean arrows){
  root.setViewVisibility(R.id.widget_card_controls,View.VISIBLE);
  int[] controls={R.id.widget_card_home,R.id.widget_card_prev,R.id.widget_card_picker,R.id.widget_card_next};
  for(int button:controls)root.setTextColor(button,accent);
  String heading=page<favoritePages?"Favorites":page+1==count?"Settings":letters==null?"All apps":letters;
  root.setTextViewText(R.id.widget_card_picker,picking?"Done":heading+" · "+(page+1)+"/"+count+"  ⌄");
  root.setContentDescription(R.id.widget_card_picker,picking?"Close page picker":heading+", page "+(page+1)+" of "+count+". Jump to a letter");
  root.setOnClickPendingIntent(R.id.widget_card_picker,nav(ctx,id,picking?TapPages.CLOSE_PICKER:TapPages.OPEN_PICKER,null));
  root.setOnClickPendingIntent(R.id.widget_card_home,nav(ctx,id,"favorites",null));
  root.setContentDescription(R.id.widget_card_home,"First Favorites page");
  tapPageArrow(ctx,root,id,R.id.widget_card_prev,page-1,!picking&&page>0,accent,"Previous page");
  tapPageArrow(ctx,root,id,R.id.widget_card_next,page+1,!picking&&page+1<count,accent,"Next page");
  if(!arrows){
   root.setViewVisibility(R.id.widget_card_prev,View.GONE);
   root.setViewVisibility(R.id.widget_card_next,View.GONE);
  }
 }
 private static RemoteViews tapPagePicker(Context ctx,int id,ArrayList<Entry> alphabet,int rows,int favorites,int count,int current,int accent){
  RemoteViews v=new RemoteViews(ctx.getPackageName(),R.layout.widget_tap_page_picker);
  java.util.Map<String,Integer> pages=new java.util.HashMap<>();
  for(int i=0;i<alphabet.size();i++)pages.putIfAbsent(alphabet.get(i).group,TapPages.appPage(i,rows,favorites));
  String keys="ABCDEFGHIJKLMNOPQRSTUVWXYZ#";
  for(int i=0;i<keys.length();i++){
   String letter=keys.substring(i,i+1);
   Integer page=pages.get(letter);
   v.setTextColor(LETTERS[i],page==null?(accent&0x00ffffff)|0x48000000:accent);
   if(page!=null){
    if(page==current)v.setInt(LETTERS[i],"setBackgroundColor",(accent&0x00ffffff)|0x24000000);
    v.setOnClickPendingIntent(LETTERS[i],nav(ctx,id,TapPages.ACTION,Integer.toString(page)));
   }
   v.setContentDescription(LETTERS[i],page==null?"No apps under "+letter:letter.equals("#")?"Jump to other app names":"Jump to "+letter);
  }
  v.setTextColor(R.id.widget_letter_close,accent);
  v.setContentDescription(R.id.widget_letter_close,"Jump to the Sliver Settings page");
  v.setOnClickPendingIntent(R.id.widget_letter_close,nav(ctx,id,TapPages.ACTION,Integer.toString(count-1)));
  return v;
 }
 private static void tapPageArrow(Context ctx,RemoteViews root,int id,int view,int target,boolean enabled,int accent,String description){
  root.setViewVisibility(view,View.VISIBLE);
  root.setTextColor(view,enabled?accent:(accent&0x00ffffff)|0x55000000);
  root.setOnClickPendingIntent(view,enabled?nav(ctx,id,TapPages.ACTION,Integer.toString(target)):null);
  root.setContentDescription(view,description+(enabled?"":" unavailable"));
 }
 private static void styleCards(Context ctx,RemoteViews root,int id,boolean cards,java.util.List<String> pages,int selected,int count,int accent,ArrayList<Entry> alphabet){
  root.setViewVisibility(R.id.widget_card_controls,cards?View.VISIBLE:View.GONE);
  if(!cards)return;
  SharedPreferences prefs=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  boolean arrows=prefs.getBoolean(CoverCards.ARROWS,true),picker=prefs.getBoolean(CoverCards.PICKER,true);
  boolean any=pages.size()>1;
  String current=pages.get(selected);
  root.setTextViewText(R.id.widget_card_picker,!any?"No letters":current.isEmpty()?"Scrub  ⌄":current+"  ·  "+count+(count==1?" app":" apps")+"  ⌄");
  root.setContentDescription(R.id.widget_card_picker,current.isEmpty()?"Open letter scrub":("Letter "+current+", "+count+" apps. Open letter scrub."));
  if(!any){root.setOnClickPendingIntent(R.id.widget_card_picker,picker?nav(ctx,id,"index",null):null);root.setContentDescription(R.id.widget_card_picker,"No letter cards");}
  else root.setOnClickPendingIntent(R.id.widget_card_picker,scrubPending(ctx,id,pages,selected,alphabet));
  root.setOnClickPendingIntent(R.id.widget_card_home,nav(ctx,id,"favorites",null));
  root.setContentDescription(R.id.widget_card_home,"Back to Favorites");
  int[] buttons={R.id.widget_card_home,R.id.widget_card_prev,R.id.widget_card_picker,R.id.widget_card_next};
  for(int button:buttons)root.setTextColor(button,accent);
  root.setViewVisibility(R.id.widget_card_prev,!arrows?View.GONE:selected>0?View.VISIBLE:View.INVISIBLE);
  root.setViewVisibility(R.id.widget_card_next,!arrows?View.GONE:selected+1<pages.size()?View.VISIBLE:View.INVISIBLE);
  if(arrows&&selected>0)cardArrow(ctx,root,id,R.id.widget_card_prev,pages.get(selected-1),false);
  if(arrows&&selected+1<pages.size())cardArrow(ctx,root,id,R.id.widget_card_next,pages.get(selected+1),true);
 }
 private static PendingIntent scrubPending(Context ctx,int id,java.util.List<String> pages,int selected,ArrayList<Entry> alphabet){
  return scrubPending(ctx,id,pages,selected,alphabet,false,false,java.util.Collections.<Entry>emptyList());
 }
 private static PendingIntent scrubPending(Context ctx,int id,java.util.List<String> pages,int selected,ArrayList<Entry> alphabet,boolean quiet,boolean quick,java.util.List<Entry> scrubPins){
  StringBuilder keys=new StringBuilder();
  if(!scrubPins.isEmpty())keys.append(CoverCards.PIN_GROUP);
  for(int i=1;i<pages.size();i++)keys.append(pages.get(i));
  int[] totals=new int[keys.length()];String[] labels=new String[keys.length()*CoverCards.PREVIEW_ROWS],components=new String[labels.length];
  for(Entry pin:scrubPins)addScrubPreview(pin,0,totals,labels,components);
  for(Entry entry:alphabet){
   int i=keys.indexOf(entry.group);if(i<0)continue;
   addScrubPreview(entry,i,totals,labels,components);
  }
  Intent scrub=new Intent(ctx,quiet?QuickCardScrub.class:CardScrub.class)
   .setData(Uri.parse("sliver://cover-tool/"+id+(quick?"/quick-scrub":quiet?"/favorites-scrub":"/scrub")))
   .putExtra("sliver_quick_entry",quick)
   .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra(CardScrub.KEYS,keys.toString())
   .putExtra(CardScrub.COUNTS,totals).putExtra(CardScrub.PREVIEW_LABELS,labels).putExtra(CardScrub.PREVIEW_COMPONENTS,components).putExtra(CardScrub.CURRENT,scrubPins.isEmpty()?Math.max(0,selected-1):0)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_TASK_ON_HOME);
  if(quiet)scrub.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
  return pending(ctx,scrub,true,PendingIntent.FLAG_IMMUTABLE);
 }
 private static void addScrubPreview(Entry entry,int group,int[] totals,String[] labels,String[] components){
  int item=totals[group]++;
  if(item>=CoverCards.PREVIEW_ROWS)return;
  String label=entry.label;
  if(label.length()>80)label=label.substring(0,label.offsetByCodePoints(0,Math.min(79,label.codePointCount(0,label.length()))))+"…";
  int index=group*CoverCards.PREVIEW_ROWS+item;
  labels[index]=label;components[index]=entry.component.flattenToString();
 }
 private static void cardArrow(Context ctx,RemoteViews root,int id,int button,String group,boolean next){
  root.setContentDescription(button,group.isEmpty()?"Back to Favorites":(next?"Next letter: ":"Previous letter: ")+group);
  root.setOnClickPendingIntent(button,nav(ctx,id,group.isEmpty()?"favorites":"letter",group.isEmpty()?null:group));
 }
 private static void showIndex(Context ctx,AppWidgetManager manager,int id,ArrayList<Entry> apps,boolean cover,String selected){
  HashSet<String> available=new HashSet<>();for(Entry a:apps)available.add(a.group);
  RemoteViews v=new RemoteViews(ctx.getPackageName(),R.layout.widget_alphabet_picker);
  SharedPreferences prefs=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  int accent=SliverTheme.readable(prefs.getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER));
  if(cover)v.setInt(R.id.widget_letter_picker_root,"setBackgroundColor",SliverTheme.background(prefs.getInt(SliverTheme.SURFACE_KEY,0)));
  String keys="ABCDEFGHIJKLMNOPQRSTUVWXYZ#";
  for(int i=0;i<keys.length();i++){
   String letter=keys.substring(i,i+1);
   if(available.contains(letter)){
    if(cover)v.setTextColor(LETTERS[i],accent);
    if(cover&&selected.equals(letter))v.setInt(LETTERS[i],"setBackgroundColor",SliverTheme.mix(SliverTheme.background(prefs.getInt(SliverTheme.SURFACE_KEY,0)),accent,19));
    v.setContentDescription(LETTERS[i],letter.equals("#")?"Other app names":(selected.equals(letter)?"Current letter: ":"Jump to ")+letter);
    v.setOnClickPendingIntent(LETTERS[i],nav(ctx,id,"letter",letter));
   }else{
    v.setTextColor(LETTERS[i],0x665e6a80);
    v.setContentDescription(LETTERS[i],"No apps under "+letter);
   }
  }
  v.setContentDescription(R.id.widget_letter_close,"Close alphabet picker");
  v.setOnClickPendingIntent(R.id.widget_letter_close,nav(ctx,id,"close",null));
  manager.updateAppWidget(id,v);
 }
}
