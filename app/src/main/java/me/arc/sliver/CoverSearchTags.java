package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.ui.SliverPanel;
import android.app.*;
import android.content.*;
import android.text.InputFilter;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import org.json.*;
final class CoverSearchTags {
 static final String KEY="cover_search_tags";
 private static JSONObject read(SharedPreferences prefs){
  try{return new JSONObject(prefs.getString(KEY,"{}"));}catch(JSONException bad){return new JSONObject();}
 }
 private final JSONObject values;
 CoverSearchTags(Context c){values=read(c.getSharedPreferences("sliver",Context.MODE_PRIVATE));}
 boolean matches(String pkg,String q){
  if(q.startsWith("#"))q=q.substring(1).trim();
  if(q.isEmpty())return false;
  for(String word:values.optString(pkg).split(","))if(WidgetSearch.normalize(word).contains(q))return true;
  return false;
 }
 static void edit(final Activity host,final String pkg,String title,final Runnable changed){
  final SharedPreferences prefs=host.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  final Dialog d=new Dialog(host);PopupStyle style=new PopupStyle(host);style.prepare(d,true,true,true);
  LinearLayout panel=style.frame("Search tags");style.grip(panel,new Runnable(){public void run(){d.dismiss();}});
  panel.addView(style.title("Search tags",22));panel.addView(style.text(title+" · separate terms with commas",14,style.muted));
  final EditText input=new EditText(host);
  input.setSingleLine(true);input.setHint("gba, games");input.setTextColor(style.ink);input.setHintTextColor(style.muted);
  input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);
  input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(160)});
  input.setText(read(prefs).optString(pkg));input.setSelection(input.length());
  panel.addView(input,new LinearLayout.LayoutParams(-1,style.dp(47)));
  Runnable save=new Runnable(){public void run(){
   JSONObject all=read(prefs);String tags=input.getText().toString().trim();
   try{if(tags.isEmpty())all.remove(pkg);else all.put(pkg,tags);}catch(JSONException invalid){return;}
   if(all.toString().length()>24000){SliverPanel.banner(host,"Remove some tags before adding more.");return;}
   prefs.edit().putString(KEY,all.toString()).apply();d.dismiss();changed.run();
  }};
  panel.addView(style.button("Save tags",true,save));
  panel.addView(style.button("Cancel",false,new Runnable(){public void run(){d.dismiss();}}));
  style.present(d,panel,true);
 }
}
