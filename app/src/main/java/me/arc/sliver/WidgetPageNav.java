package me.arc.sliver;

import me.arc.sliver.favorites.FavoriteGroups;
import me.arc.sliver.navigation.CoverCards;
import me.arc.sliver.navigation.NavigationRetirement;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class WidgetPageNav extends BroadcastReceiver {
 @Override public void onReceive(Context context,Intent intent){
  NavigationRetirement.apply(context);
  SharedPreferences p=context.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())){
   SharedPreferences.Editor upgrade=p.edit();
   AppWidgetManager widgets=AppWidgetManager.getInstance(context);
   if(widgets!=null)for(int widget:widgets.getAppWidgetIds(new android.content.ComponentName(context,FlexWidget.class)))
    upgrade.remove("widget_index_open_"+widget).remove("widget_last_letter_"+widget).remove(CoverCards.pageKey(widget)).remove(CoverCards.indexKey(widget)).remove(TapPages.key(widget)).remove(TapPages.picker(widget)).remove(FavoriteGroups.selected(widget)).putString("widget_jump_"+widget,"☆");
   upgrade.remove("cover_consent").remove("cover_wake_opt_in").remove("cover_home_opt_in")
       .remove("cover_home_package").remove("cover_home_class").remove("cover_calibrate_until").apply();
   CoverWidget.refreshAll(context);return;
  }
  int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
  if(id<0)return;
  AppWidgetManager mgr=AppWidgetManager.getInstance(context);
  AppWidgetProviderInfo info=mgr==null?null:mgr.getAppWidgetInfo(id);
  if(info==null||info.provider==null||!context.getPackageName().equals(info.provider.getPackageName()))return;
  String name=info.provider.getClassName();
  if(!CoverWidget.class.getName().equals(name)&&!FlexWidget.class.getName().equals(name))return;
  String action=intent.getStringExtra("nav");
  boolean cover=FlexWidget.class.getName().equals(name);
  if("battery".equals(action)){if(!CoverWidget.refreshStatus(context,id,true))CoverWidget.renderOne(context,id);WidgetStatusJob.sync(context);return;}
  if(cover){
   if(FavoriteGroups.ACTION.equals(action)){
    if(!p.getBoolean(FavoriteGroups.ENABLED,false))return;
    int slot;try{slot=Integer.parseInt(intent.getStringExtra("letter"));}catch(NumberFormatException invalid){return;}
    if(slot!=-1&&!FavoriteGroups.read(p).active(slot))return;
    SharedPreferences.Editor update=p.edit().remove(CoverCards.indexKey(id)).remove(CoverCards.pageKey(id)).remove(TapPages.key(id)).remove(TapPages.picker(id)).putString("widget_jump_"+id,"☆");
    if(slot==-1)update.remove(FavoriteGroups.selected(id));else update.putInt(FavoriteGroups.selected(id),slot);
    update.apply();CoverWidget.renderOne(context,id);return;
   }
   if(p.getBoolean(TapPages.ENABLED,false)){
    if("favorites".equals(action)){
     p.edit().remove(TapPages.key(id)).remove(TapPages.picker(id)).apply();
    }else if(TapPages.OPEN_PICKER.equals(action)){
     p.edit().putBoolean(TapPages.picker(id),true).apply();
    }else if(TapPages.CLOSE_PICKER.equals(action)){
     p.edit().remove(TapPages.picker(id)).apply();
    }else if(TapPages.ACTION.equals(action)){
     String raw=intent.getStringExtra("letter");
     int target;try{target=Integer.parseInt(raw);}catch(NumberFormatException invalid){return;}
     if(target<0||target>100000)return;
     p.edit().putInt(TapPages.key(id),target).remove(TapPages.picker(id)).apply();
    }else return;
    CoverWidget.renderOne(context,id);return;
   }
   if(p.getBoolean(CoverCards.ENABLED,false)){
    SharedPreferences.Editor card=p.edit();
    if("index".equals(action)){if(!p.getBoolean(CoverCards.PICKER,true))return;card.putBoolean(CoverCards.indexKey(id),true);}
    else if("close".equals(action))card.remove(CoverCards.indexKey(id));
    else if("favorites".equals(action)){
     if(CoverWidget.scrollToFavorites(context,id))return;
     card.remove(CoverCards.indexKey(id)).remove(CoverCards.pageKey(id));
    }else if("letter".equals(action)){
     String letter=intent.getStringExtra("letter");if(letter==null||!letter.matches("[A-Z#]"))return;
     card.remove(CoverCards.indexKey(id)).putString(CoverCards.pageKey(id),letter);
    }else return;
    card.apply();CoverWidget.renderOne(context,id);return;
   }
   if("favorites".equals(action)&&!CoverWidget.scrollToFavorites(context,id))CoverWidget.renderOne(context,id);
   return;
  }
  SharedPreferences.Editor edit=p.edit();
  if("index".equals(action))edit.putBoolean("widget_index_open_"+id,true);
  else if("close".equals(action))edit.remove("widget_index_open_"+id);
  else if("favorites".equals(action))edit.remove("widget_index_open_"+id).putInt("widget_page_"+id,0).putString("widget_jump_"+id,"☆").remove("widget_last_letter_"+id);
  else if("letter".equals(action)){
   String letter=intent.getStringExtra("letter");if(letter==null||!letter.matches("[A-Z#]"))return;
   edit.remove("widget_index_open_"+id).putString("widget_jump_"+id,letter).putString("widget_last_letter_"+id,letter);
  }else{
   int page=intent.getIntExtra("page",-1);if(page<0||page>1024)return;
   edit.remove("widget_index_open_"+id).putInt("widget_page_"+id,page);
  }
  edit.apply();CoverWidget.renderOne(context,id);
 }
}
