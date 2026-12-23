package me.arc.sliver;

import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.appearance.SliverFonts;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.nowbar.WidgetLiveMedia;
import me.arc.sliver.ui.SliverPress;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Sliver-owned grid cards. Neither widget allocates a system app-widget ID. */
final class GridNativeWidget extends LinearLayout {
 private final ScrubPalette palette;
 private final int id;
 private final boolean preview;
 private TextView heading,subtitle;
 private LinearLayout controls;
 private WidgetLiveMedia.Snapshot displayed;
 private boolean drawn,previousAvailability,controlsActive=true;
 static String name(int id){return id==CoverGridPolicy.NATIVE_CLOCK?"Clock":"Now Playing";}
 static String summary(int id){
  return id==CoverGridPolicy.NATIVE_CLOCK?"Time and date in your selected cover clock style":
   "Track, artist, and playback controls";
 }
 GridNativeWidget(Context c,ScrubPalette palette,int id,boolean preview){
  super(c);this.palette=palette;this.id=id;this.preview=preview;
  setOrientation(VERTICAL);setGravity(Gravity.CENTER_VERTICAL);
  setPadding(dp(15),dp(7),dp(15),dp(7));
  if(preview)setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  if(id==CoverGridPolicy.NATIVE_CLOCK)clock();else media();
 }
 private void clock(){refreshClock();}
 void refreshClock(){
  if(id!=CoverGridPolicy.NATIVE_CLOCK)return;
  removeAllViews();
  View face=GridClockFace.create(getContext(),palette,preview);
  if(face!=null)addView(face,new LayoutParams(-1,-2));
 }
 private void media(){
  heading=text(preview?"Sample track":"Now Playing",17,palette.ink,670);
  subtitle=text(preview?"Sample artist":"",12,palette.dim,540);
  subtitle.setPadding(0,dp(3),0,dp(2));addView(heading);addView(subtitle);
  controls=new LinearLayout(getContext());controls.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
  addView(controls,new LayoutParams(-1,dp(47)));
  if(preview){
   button(R.drawable.widget_player_previous,"Previous track","previous",null);
   button(R.drawable.widget_player_play,"Play","toggle",null);
   button(R.drawable.widget_player_next,"Next track","next",null);
  }
 }
 void setControlsActive(boolean active){controlsActive=active;}
 void updateMedia(){
  if(preview||id!=CoverGridPolicy.NATIVE_MEDIA||!isAttachedToWindow()||!isShown())return;
  Context c=getContext();
  SharedPreferences p=c.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  boolean available=LabNotifications.unlocked(c)&&p.getBoolean(SliverLab.WIDGET_MEDIA,false)&&LabNotifications.granted(c);
  WidgetLiveMedia.Snapshot state=available?WidgetLiveMedia.snapshot(c):null;
  if(drawn&&available==previousAvailability&&(state==null?displayed==null:state.same(displayed)))return;
  shown(state,available);
 }
 private void shown(WidgetLiveMedia.Snapshot state,boolean available){
  drawn=true;previousAvailability=available;displayed=state;
  heading.setText(state!=null&&!TextUtils.isEmpty(state.title)?state.title:"Now Playing");
  if(state==null)subtitle.setText(available?"Start playing audio to see controls":"Enable Now Playing in Sliver settings");
  else subtitle.setText(!TextUtils.isEmpty(state.artist)?state.artist:state.playing?"Playing":"Paused");
  controls.removeAllViews();controls.setVisibility(state!=null?VISIBLE:GONE);
  if(state==null)return;
  if(state.canPrevious)button(R.drawable.widget_player_previous,"Previous track","previous",state.key);
  if(state.canToggle)button(state.playing?R.drawable.widget_player_pause:R.drawable.widget_player_play,state.playing?"Pause":"Play","toggle",state.key);
  if(state.canNext)button(R.drawable.widget_player_next,"Next track","next",state.key);
  if(!state.playing)button(R.drawable.widget_player_dismiss,"Dismiss paused track","dismiss",state.key);
 }
 private void button(int art,String label,String action,String token){
  ImageView button=new ImageView(getContext());button.setImageResource(art);
  button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);button.setColorFilter("toggle".equals(action)?palette.ink:palette.dim);
  button.setContentDescription(label);button.setTooltipText(label);
  button.setBackgroundResource(R.drawable.widget_press_feedback);
  if(!preview)SliverPress.control(button,true,v->{
   if(controlsActive&&InnerSurface.live(getContext()))WidgetLiveMedia.action(getContext(),action,token);
  });
  controls.addView(button,new LayoutParams(dp(45),dp(45)));
 }
 private TextView text(String s,int size,int color,int weight){
  TextView text=new TextView(getContext());text.setText(s);text.setTextSize(size);text.setTextColor(color);
  text.setSingleLine(true);text.setEllipsize(TextUtils.TruncateAt.END);text.setIncludeFontPadding(false);SliverFonts.apply(text,weight);return text;
 }
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
