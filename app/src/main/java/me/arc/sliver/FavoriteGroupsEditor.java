package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.favorites.FavoriteGroups;
import me.arc.sliver.settings.SettingsRhythm;
import me.arc.sliver.settings.SettingsSurface;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

/** A private local settings panel; folder memberships are independent of regular Favorites. */
public final class FavoriteGroupsEditor extends Activity {
 private FavoriteGroups groups;
 private final ArrayList<String> packages=new ArrayList<>(),labels=new ArrayList<>();
 private final EditText[] names=new EditText[FavoriteGroups.LIMIT];
 private SharedPreferences prefs;
 private PopupStyle ui;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private GradientDrawable rounded(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));return d;}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private TextView line(String text,int sp,int color){TextView v=new TextView(this);v.setText(text);v.setTextSize(sp);v.setTextColor(color);return v;}
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  prefs=getSharedPreferences("sliver",MODE_PRIVATE);groups=FavoriteGroups.read(prefs);
  ui=new PopupStyle(this);
  loadApps();
  SettingsSurface surface=new SettingsSurface(this,ui,"Favorites groups","Keep apps together without changing your regular Favorites.");
  LinearLayout root=surface.content;
  final Switch enabled=new Switch(this);enabled.setText("Show groups on the cover");enabled.setTextColor(ui.ink);
  enabled.setChecked(prefs.getBoolean(FavoriteGroups.ENABLED,false));enabled.setMinHeight(dp(48));root.addView(enabled);
  surface.section(root,"GROUPS");
  LinearLayout cards=column();root.addView(cards);
  for(int i=0;i<FavoriteGroups.LIMIT;i++){
   final int slot=i;
   LinearLayout card=column();card.setPadding(dp(9),dp(5),dp(9),dp(2));card.setBackground(ui.fill(ui.raised,SettingsRhythm.CORNER));
   LinearLayout.LayoutParams row=new LinearLayout.LayoutParams(-1,-2);row.bottomMargin=dp(6);cards.addView(card,row);
   EditText name=new EditText(this);name.setSingleLine(true);name.setTextColor(ui.ink);name.setHintTextColor(ui.muted);name.setMinHeight(dp(48));name.setPaddingRelative(dp(10),dp(6),dp(10),dp(6));name.setBackground(ui.ripple(ui.base,12));
   name.setHint(FavoriteGroups.DEFAULT_NAMES[i]);name.setText(groups.names[i]);name.setContentDescription("Group "+(i+1)+" name");
   name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(28)});card.addView(name);names[i]=name;
   final TextView choose=ui.button(choiceCaption(slot),false,()->{});
   choose.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);card.addView(choose);
   SliverPress.control(choose,false,v->pick(slot,choose));
  }
  SettingsSurface.footer(surface.root,ui,ui.dp(SettingsRhythm.pageInset(ui.compact)),"Cancel",this::finish,"Save groups",()->{
   for(int j=0;j<names.length;j++)groups.names[j]=names[j].getText().toString();
   if(!groups.save(prefs,enabled.isChecked())){SliverPanel.banner(FavoriteGroupsEditor.this,"Couldn’t save groups.");return;}
   CoverWidget.refreshAll(FavoriteGroupsEditor.this);finish();
  });
  root.setFocusableInTouchMode(true);root.requestFocus();
 }
 private String choiceCaption(int slot){int n=groups.members.get(slot).size();return n==0?"Choose apps":n+" selected · Edit";}
 private void pick(final int slot,final TextView button){
  final LinkedHashSet<String> draft=new LinkedHashSet<>(groups.members.get(slot));
  boolean[] checked=new boolean[packages.size()];
  for(int j=0;j<checked.length;j++)checked[j]=draft.contains(packages.get(j));
  new AlertDialog.Builder(this).setTitle("Choose group apps")
   .setMultiChoiceItems(labels.toArray(new String[0]),checked,new android.content.DialogInterface.OnMultiChoiceClickListener(){
    public void onClick(android.content.DialogInterface dialog,int i,boolean selected){
     if(selected)draft.add(packages.get(i));else draft.remove(packages.get(i));
    }
   }).setNegativeButton("Cancel",null).setPositiveButton("Done",new android.content.DialogInterface.OnClickListener(){
    public void onClick(android.content.DialogInterface d,int which){
     if(draft.size()>200){SliverPanel.banner(FavoriteGroupsEditor.this,"Choose up to 200 apps per group.");return;}
     groups.members.set(slot,draft);button.setText(choiceCaption(slot));
    }
   }).show();
 }
 private void loadApps(){
  final java.text.Collator sort=java.text.Collator.getInstance();
  ArrayList<Map.Entry<String,String>> result=new ArrayList<>();
  LinkedHashMap<String,String> found=new LinkedHashMap<>();
  for(ResolveInfo r:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   if(r.activityInfo==null||!r.activityInfo.exported||!r.activityInfo.enabled)continue;
   String pkg=r.activityInfo.packageName;
   if(pkg.equals(getPackageName())||found.containsKey(pkg))continue;
   CharSequence label=r.loadLabel(getPackageManager());found.put(pkg,label==null?pkg:label.toString());
  }
  result.addAll(found.entrySet());
  Collections.sort(result,new Comparator<Map.Entry<String,String>>(){public int compare(Map.Entry<String,String> a,Map.Entry<String,String> b){return sort.compare(a.getValue(),b.getValue());}});
  for(Map.Entry<String,String> item:result){packages.add(item.getKey());labels.add(item.getValue());}
 }
}
