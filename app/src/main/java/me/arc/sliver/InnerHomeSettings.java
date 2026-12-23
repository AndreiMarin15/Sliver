package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.SliverPanel;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** The inner launcher is previewable before the user selects it as Android Home. */
public final class InnerHomeSettings extends Activity {
 private SharedPreferences prefs;
 private PopupStyle ui;
 private InnerSurface.Profile profile;
 @Override protected void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("sliver",MODE_PRIVATE);profile=new InnerSurface.Profile(prefs);}
 @Override protected void onResume(){super.onResume();render();}
 private void render(){
  ui=new PopupStyle(this);
  SettingsSurface surface=new SettingsSurface(this,ui,"Inner screen launcher",
   "Optional and separate from Direct Cover. Preview it before changing Android’s Home app.");
  LinearLayout page=surface.content;
  RoleManager roles=getSystemService(RoleManager.class);
  boolean available=roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_HOME),held=available&&roles.isRoleHeld(RoleManager.ROLE_HOME);
  LinearLayout home=surface.group(page,"DEFAULT HOME");
  home.addView(ui.title(held?"Sliver is your Home app":"Try Sliver before switching",19));
  info(home,held?"You can switch back to Niagara at any time.":"Preview the inner layout without replacing Niagara.");
  action(home,"Preview inner screen",!held,()->startActivity(new Intent(this,SliverInnerHome.class)));
  action(home,held?"Change default Home app":"Choose Sliver as default",held,()->{
   try{
    if(available&&!held)startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME),51);
    else startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
   }catch(RuntimeException denied){SliverPanel.banner(this,"Open Android Settings → Default apps → Home app.");}
  });
  LinearLayout look=surface.group(page,"LAYOUT");
  info(look,"These options only change the inner screen. Direct Cover keeps its own layout.");
  Switch grid=new Switch(this);grid.setText("Use Grid Home");grid.setTextColor(ui.ink);grid.setMinHeight(ui.dp(50));
  grid.setChecked(profile.getBoolean(CoverGridPolicy.ENABLED,false));grid.setOnCheckedChangeListener((v,on)->profile.edit().putBoolean(CoverGridPolicy.ENABLED,on).apply());look.addView(grid);
  info(look,"Grid uses swipe-up for All apps. A–Z uses the edge arc and swipe-up to search.");
  action(look,"Clock style",false,()->startActivity(panel(WidgetSettings.class).putExtra(WidgetSettings.PICK_CLOCK,true)));
  action(look,"Now Bar & bottom slot",false,()->startActivity(panel(CoverShortcutsSettings.class)));
  action(look,"Grid Home widgets",false,()->startActivity(panel(CoverGridWidgetSettings.class)));
  toggle(look,"Use system wallpaper",InnerHomePrefs.WALLPAPER,false);
  action(look,"Choose Sliver wallpaper",false,()->startActivity(panel(DirectCoverWallpaperSettings.class)));
  toggle(look,"Hide Android status bar on Home","inner_home_hide_status_bar",false);
  info(look,"Only hides the top system bar on unfolded Home. All apps and Search keep it.");
  info(look,"Turn off system wallpaper to see the edition’s own art. The cover can keep a different wallpaper.");
  toggle(look,"Show clock",InnerHomePrefs.CLOCK,true);
  toggle(look,"Show Favorite names",InnerHomePrefs.NAMES,false);
  toggle(look,"Show next event under the clock",InnerHomePrefs.AGENDA,true);
  toggle(look,"Use Sliver’s selected icon pack",InnerHomePrefs.SHARED_ICONS,true);
  LinearLayout favorites=surface.group(page,"FAVORITES");
  info(favorites,"Tap or drag the right edge to browse apps. Touch and hold an app to pin it.");
  action(favorites,"Choose Favorites",false,()->startActivity(panel(WidgetSettings.class).putExtra(WidgetSettings.PICK_FAVORITES,true)));
  action(favorites,"Copy cover Favorites",false,()->{
   String pins=prefs.getString(InnerHomePrefs.PINS,"");
   String combined=InnerHomePrefs.merge(pins,prefs.getString("pins",""));
   if(combined.equals(pins)){SliverPanel.banner(this,"No new cover Favorites to copy.");return;}
   prefs.edit().putString(InnerHomePrefs.PINS,combined).apply();
   SliverPanel.banner(this,"Cover Favorites copied. Your current Favorites were kept.");
  });
  LinearLayout notices=surface.group(page,"NOTIFICATIONS");
  toggle(notices,"Show inline notification previews",InnerHomePrefs.INLINE,true);
  info(notices,"Swipe down on Favorites for notifications, or swipe right on an app for its alerts.");
  action(notices,"Notification access and controls",false,()->startActivity(new Intent(this,SliverLab.class)));
  LinearLayout cover=surface.group(page,"OTHER SCREEN");
  action(cover,"Direct Cover settings",false,()->startActivity(new Intent(this,DirectCoverSetup.class)));
 }
 private Intent panel(Class<?> activity){return new Intent(this,activity).putExtra(InnerSurface.EXTRA,true);}
 private void info(LinearLayout where,String s){
  TextView t=ui.text(s,13,ui.muted);t.setPadding(0,ui.dp(8),0,ui.dp(9));where.addView(t);
 }
 private void action(LinearLayout box,String s,boolean primary,Runnable run){
  TextView t=ui.button(s,primary,run);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=ui.dp(7);box.addView(t,p);
 }
 private void toggle(LinearLayout box,String label,String key,boolean initial){
  Switch sw=new Switch(this);sw.setText(label);sw.setTextColor(ui.ink);sw.setMinHeight(ui.dp(50));
  sw.setChecked(prefs.getBoolean(key,initial));sw.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(key,on).apply());
  box.addView(sw,new LinearLayout.LayoutParams(-1,-2));
 }
}
