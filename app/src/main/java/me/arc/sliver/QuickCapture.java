package me.arc.sliver;

import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.nowbar.GlancePanelMotion;
import me.arc.sliver.ui.SliverGlyph;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;

/** Local, private notes for things that are quicker to jot down on the cover. */
public final class QuickCapture extends Activity {
 public static final String ENABLED="quick_capture_enabled", NOTES="quick_capture_notes", LIBRARY="saved_notes";
 private static final int MAX_NOTES=48, MAX_LENGTH=1200;
 private SharedPreferences prefs;
 private EditText input;
 private String draft="";
 private boolean library, ready, saving;
 private int editing=-1;
 private int drawnPage=-1;
 private boolean noteListEdited;
 private PopupStyle style;

 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  prefs=getSharedPreferences("sliver",MODE_PRIVATE);
  library=getIntent().getBooleanExtra(LIBRARY,false);
  if(getIntent().getBooleanExtra(GlanceSlot.OPEN,false)&&unlocked()){
   JSONArray items=notes();int index=GlanceSlot.index(items,prefs.getString(GlanceSlot.PIN,""));
   if(index>=0){editing=index;draft=items.optString(index,"");library=false;}
  }
 }
 @Override public void onResume(){super.onResume();render(!library);}
 @Override public void onPause(){
  if(input!=null)draft=input.getText().toString();
  input=null;setContentView(new View(this));
  super.onPause();
 }
 private boolean unlocked(){
  KeyguardManager lock=getSystemService(KeyguardManager.class);
  return lock!=null&&!lock.isDeviceLocked()&&!lock.isKeyguardLocked();
 }
 private int dp(int a){return Math.round(getResources().getDisplayMetrics().density*a);}
 private SliverGlyph glyph(int symbol,String label,boolean primary,Runnable run){
  SliverGlyph v=new SliverGlyph(this,symbol,primary?style.onAccent:style.ink);
  v.circle(primary?style.accent:style.raised,0x26000000);v.action(label,run);
  return v;
 }
 private void addGlyph(LinearLayout row,SliverGlyph v,boolean gap){
  LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(48),dp(48));
  if(gap)size.setMarginStart(dp(7));row.addView(v,size);
 }
 private void leave(){
  if(saving)return;
  if(!unlocked()){finish();return;}
  if(!library&&input!=null)draft=input.getText().toString();
  if(library&&!getIntent().getBooleanExtra(LIBRARY,false)){library=false;render(false);return;}
  if(!library&&editing>=0){hideKeyboard();library=true;render(false);return;}
  if(!draft.trim().isEmpty()){
   SliverPanel.show(this,"Discard draft?","This note hasn’t been saved.",false,
    new SliverPanel.Action("Keep writing",true,null),SliverPanel.Action.destructive("Discard",new Runnable(){public void run(){draft="";finish();}}));
  }else finish();
 }
 private void render(final boolean focus){
  if(isFinishing()||isDestroyed())return;
  style=new PopupStyle(this);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(style.base);
  root.setPadding(dp(14),dp(9),dp(14),dp(10));root.setFocusableInTouchMode(true);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  top.setPadding(0,0,0,dp(7));
  boolean isUnlocked=unlocked();
  addGlyph(top,glyph(library||editing>=0?SliverGlyph.BACK:SliverGlyph.CLOSE,
   library||editing>=0?"Back":"Close",false,new Runnable(){public void run(){leave();}}),false);
  String heading=library?"Notes":editing>=0?"Edit note":"Quick Capture";
  TextView title=style.title(heading,17);title.setMaxLines(1);title.setGravity(Gravity.CENTER);
  top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  final SliverGlyph save;
  if(isUnlocked&&library){
   addGlyph(top,glyph(SliverGlyph.WRITE,draft.trim().isEmpty()?"New note":"Continue draft",true,new Runnable(){public void run(){library=false;render(true);}}),false);
   save=null;
  }else if(isUnlocked){
   if(editing<0)addGlyph(top,glyph(SliverGlyph.NOTES,"Saved notes",false,new Runnable(){public void run(){
    if(input!=null)draft=input.getText().toString();hideKeyboard();library=true;render(false);
   }}),false);
   save=glyph(SliverGlyph.DONE,"Save note",true,new Runnable(){public void run(){save();}});
   addGlyph(top,save,editing<0);
  }else{save=null;}
  root.addView(top,new LinearLayout.LayoutParams(-1,-2));
  ScrollView sc=new ScrollView(this);sc.setFillViewport(!library);sc.setClipToPadding(false);
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(6),dp(4),dp(6),dp(12));
  sc.addView(page,new ScrollView.LayoutParams(-1,-2));
  root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  setContentView(root);
  input=null;ready=false;
  if(!isUnlocked){
   TextView prompt=style.text("Unlock to use Quick Capture.",15,style.muted);prompt.setPadding(0,dp(8),0,dp(8));
   page.addView(prompt);
   page.addView(style.button("Unlock",true,new Runnable(){public void run(){
    KeyguardManager k=getSystemService(KeyguardManager.class);
    if(k!=null)k.requestDismissKeyguard(QuickCapture.this,new KeyguardManager.KeyguardDismissCallback(){
     @Override public void onDismissSucceeded(){render(!library);}
    });
   }}));return;
  }
  ready=true;
  int currentPage=library?0:editing>=0?2:1;
  if(drawnPage>=0&&drawnPage!=currentPage)GlancePanelMotion.note(sc,currentPage!=0);
  else if(noteListEdited)GlancePanelMotion.state(sc);
  drawnPage=currentPage;noteListEdited=false;
  if(library){drawLibrary(page);return;}
  input=new EditText(this);input.setSaveEnabled(false);input.setTextColor(style.ink);input.setHintTextColor(style.muted);
  input.setHint("A thought, a place, a reminder…");input.setContentDescription("Note text");input.setText(draft);input.setTextSize(17);
  input.setMinLines(3);input.setGravity(Gravity.TOP|Gravity.START);input.setLineSpacing(dp(4),1f);
  input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_LENGTH)});
  input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
  input.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  input.setSelection(input.length());
  input.setPadding(dp(3),dp(11),dp(3),dp(6));input.setBackground(null);
  page.addView(input,new LinearLayout.LayoutParams(-1,-2));
  updateSave(save,input.getText());
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){updateSave(save,s);}
   public void afterTextChanged(android.text.Editable value){}
  });
  if(focus){
   final EditText field=input;field.requestFocus();
   field.postDelayed(new Runnable(){public void run(){
    if(field==input&&ready&&unlocked()&&!isFinishing()){
     InputMethodManager ime=getSystemService(InputMethodManager.class);
     if(ime!=null)ime.showSoftInput(field,InputMethodManager.SHOW_IMPLICIT);
    }
   }},145);
  }
 }
 private void updateSave(SliverGlyph save,CharSequence text){
  if(save==null)return;
  boolean enabled=!text.toString().trim().isEmpty();
  save.setEnabled(enabled);save.setAlpha(enabled?1f:.43f);
 }
 private JSONArray notes(){
  try{return new JSONArray(prefs.getString(NOTES,"[]"));}catch(JSONException|RuntimeException invalid){return new JSONArray();}
 }
 private void save(){
  if(saving||!ready||!unlocked()||input==null)return;
  String value=input.getText().toString().trim();
  if(value.isEmpty()){SliverPanel.banner(this,"Write a note first.");return;}
  JSONArray old=notes(),updated=new JSONArray();
  if(editing<0&&old.length()>=MAX_NOTES){SliverPanel.banner(this,"Delete a saved note to make room.");return;}
  updated.put(value);
  for(int i=0;i<old.length();i++)if(i!=editing)updated.put(old.optString(i,""));
  String pin=prefs.getString(GlanceSlot.PIN,"");
  if(!write(updated))return;
  if(editing>=0&&!pin.isEmpty()&&pin.equals(GlanceSlot.hash(old.optString(editing,"")))){
   prefs.edit().putString(GlanceSlot.PIN,GlanceSlot.hash(value)).apply();GlanceSlot.edited(this);
  }
  SliverPress.confirmed(getCurrentFocus());
  draft="";hideKeyboard();
  if(editing>=0){editing=-1;library=true;render(false);SliverPanel.banner(this,"Note saved.");}
  else{
   saving=true;input.setEnabled(false);
   SliverPanel.banner(this,"Note saved.");
   getWindow().getDecorView().postDelayed(new Runnable(){public void run(){if(!isFinishing())finish();}},230);
  }
 }
 private boolean write(JSONArray data){
  String value=data.toString();
  if(value.length()>100000||!prefs.edit().putString(NOTES,value).commit()){
   SliverPanel.banner(this,"Couldn’t save the note. Your draft is still here.");return false;
  }
  noteListEdited=true;
  return true;
 }
 private void drawLibrary(LinearLayout page){
  JSONArray saved=notes();
  if(saved.length()==0){
   TextView empty=style.text("No notes yet",20,style.ink);
   empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(26),0,dp(4));page.addView(empty);
   TextView tip=style.text("Tap the compose icon to capture your first thought.",14,style.muted);
   tip.setGravity(Gravity.CENTER);page.addView(tip);return;
  }
  for(int i=0;i<Math.min(MAX_NOTES,saved.length());i++){
   final int index=i;final String value=saved.optString(i,"");if(value.isEmpty())continue;
   LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
   row.setPadding(dp(11),dp(5),dp(4),dp(5));row.setBackground(style.fill(style.raised,15));
   LinearLayout.LayoutParams bounds=new LinearLayout.LayoutParams(-1,-2);bounds.bottomMargin=dp(6);page.addView(row,bounds);
   TextView preview=style.text(value,15,style.ink);preview.setMaxLines(3);preview.setEllipsize(android.text.TextUtils.TruncateAt.END);
   preview.setMinHeight(dp(48));preview.setGravity(Gravity.CENTER_VERTICAL);preview.setBackground(style.ripple(0,12));
   preview.setOnClickListener(new View.OnClickListener(){public void onClick(View v){openNote(index,value);}});
   preview.setFocusable(true);row.addView(preview,new LinearLayout.LayoutParams(0,-2,1));
   SliverGlyph more=new SliverGlyph(this,SliverGlyph.MORE,style.muted);
   more.circle(0,0x22ffffff);more.action("More note actions",new Runnable(){public void run(){noteActions(index,value);}});
   addGlyph(row,more,false);
  }
 }
 private void openNote(int index,String value){
  if(!unlocked())return;
  if(!draft.trim().isEmpty()&&editing!=index){SliverPanel.banner(this,"Save your current draft before opening another note.");return;}
  if(editing!=index)draft=value;
  editing=index;library=false;render(false);
 }
 private void noteActions(final int index,final String value){
  if(!unlocked())return;
  SliverPanel.show(this,"Note actions",null,true,
   new SliverPanel.Action(GlanceSlot.hash(value).equals(prefs.getString(GlanceSlot.PIN,""))?"Unpin from Glance":"Pin to Glance",false,new Runnable(){public void run(){
    if(!unlocked())return;
    String key=GlanceSlot.hash(value);
    if(key.equals(prefs.getString(GlanceSlot.PIN,""))){
     prefs.edit().remove(GlanceSlot.PIN).apply();SliverPanel.banner(QuickCapture.this,"Unpinned from Glance.");
    }else{
     prefs.edit().putString(GlanceSlot.PIN,key).apply();SliverPanel.banner(QuickCapture.this,"Pinned to Glance.");
    }
    GlanceSlot.edited(QuickCapture.this);
   }}),
   new SliverPanel.Action("Copy note",false,new Runnable(){public void run(){copy(value);}}),
   new SliverPanel.Action("Delete note…",false,new Runnable(){public void run(){confirmDelete(index,value);}}));
 }
 private void copy(String value){
  if(!unlocked())return;
  ClipboardManager manager=getSystemService(ClipboardManager.class);
  if(manager==null)return;
  ClipData clip=ClipData.newPlainText("Sliver note",value);
  PersistableBundle flags=new PersistableBundle();flags.putBoolean("android.content.extra.IS_SENSITIVE",true);
  clip.getDescription().setExtras(flags);manager.setPrimaryClip(clip);
  SliverPanel.banner(this,"Copied.");
 }
 private void confirmDelete(final int index,final String value){
  if(!unlocked())return;
  SliverPanel.show(this,"Delete note?","This removes the note from this device.",false,
   new SliverPanel.Action("Cancel",true,null),SliverPanel.Action.destructive("Delete",new Runnable(){public void run(){
    if(!unlocked())return;
    JSONArray items=notes();if(!value.equals(items.optString(index,"")))return;
    items.remove(index);
    if(write(items)){
     String pin=prefs.getString(GlanceSlot.PIN,"");
     if(!pin.isEmpty()&&pin.equals(GlanceSlot.hash(value))&&GlanceSlot.index(items,pin)<0){
      prefs.edit().remove(GlanceSlot.PIN).apply();GlanceSlot.edited(QuickCapture.this);
     }
     if(editing==index){editing=-1;draft="";}else if(editing>index)editing--;render(false);}
   }}));
 }
 private void hideKeyboard(){
  InputMethodManager ime=getSystemService(InputMethodManager.class);
  View view=getCurrentFocus();
  if(ime!=null&&view!=null)ime.hideSoftInputFromWindow(view.getWindowToken(),0);
 }
 @Override public void onBackPressed(){leave();}
}
