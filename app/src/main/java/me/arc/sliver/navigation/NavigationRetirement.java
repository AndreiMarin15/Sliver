package me.arc.sliver.navigation;

import me.arc.sliver.CoverWidget;
import me.arc.sliver.FlexWidget;
import me.arc.sliver.TapPages;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

public final class NavigationRetirement {
 private NavigationRetirement(){}
 public static void apply(Context ctx){
  SharedPreferences p=ctx.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  boolean oldLetter=p.getBoolean(CoverCards.ENABLED,false),oldScroll=p.getBoolean(CoverCards.SCROLL_CARDS,false);
  boolean oldInner=p.getBoolean("widget_single_cards",false);
  if(!oldLetter&&!oldScroll&&!oldInner)return;
  int next=NavigationChoices.fromFlags(p.getBoolean(TapPages.ENABLED,false),
   p.getBoolean(CoverCards.LIST_SCRUB,false),oldLetter,oldScroll);
  SharedPreferences.Editor edit=p.edit().remove(CoverCards.ENABLED).remove(CoverCards.SCROLL_CARDS).remove("widget_single_cards");
  if(oldLetter||oldScroll)edit.putBoolean(CoverCards.LIST_SCRUB,next==2);
  AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
  if(manager!=null){
   if(oldLetter||oldScroll)for(int id:manager.getAppWidgetIds(new ComponentName(ctx,FlexWidget.class)))
    edit.remove(CoverCards.indexKey(id)).remove(CoverCards.pageKey(id))
     .remove("widget_last_letter_"+id).putString("widget_jump_"+id,"☆");
   if(oldInner)for(int id:manager.getAppWidgetIds(new ComponentName(ctx,CoverWidget.class)))
    edit.remove("widget_index_open_"+id).remove("widget_page_"+id).remove("widget_last_letter_"+id).putString("widget_jump_"+id,"☆");
  }
  edit.apply();
 }
}
