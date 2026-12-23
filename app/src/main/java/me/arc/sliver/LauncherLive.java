package me.arc.sliver;

import me.arc.sliver.ui.SliverPanel;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.media.MediaMetadata;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.List;

/** Foreground-only live cards. No timer, session access uses the existing Android grant. */
final class LauncherLive extends LinearLayout {
 static final String NOW_PLAYING="launcher_now_playing";
 static boolean enabled(android.content.SharedPreferences p){return p.getBoolean(NOW_PLAYING,true);}
 private final Activity host;
 private final boolean mediaOnly;
 private final android.content.SharedPreferences prefs;
 private final android.content.SharedPreferences.OnSharedPreferenceChangeListener preferenceChanges=
  new android.content.SharedPreferences.OnSharedPreferenceChangeListener(){
   public void onSharedPreferenceChanged(android.content.SharedPreferences p,String key){
    if((mediaOnly?SliverLab.WIDGET_MEDIA:NOW_PLAYING).equals(key))sync();
   }
  };
 private final int tint;
 private final TextView notes,track,artist,emptyArt;
 private final ImageView art;
 private final TransportButton previous,transport,next;
 private final SwipeMedia media;
 private android.media.session.MediaSession.Token dismissedToken;
 private String shownTrack,dismissedTrack;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final MediaSessionManager sessions;
 private MediaController player;
 private boolean listening,mediaListening;
 private final Runnable notices=new Runnable(){public void run(){refreshNotes();}};
 private final MediaController.Callback updates=new MediaController.Callback(){
  @Override public void onMetadataChanged(MediaMetadata m){refreshPlayer();}
  @Override public void onPlaybackStateChanged(PlaybackState s){select(active());}
  @Override public void onSessionDestroyed(){select(active());}
 };
 private final MediaSessionManager.OnActiveSessionsChangedListener changed=new MediaSessionManager.OnActiveSessionsChangedListener(){
  public void onActiveSessionsChanged(List<MediaController> controllers){select(controllers);}
 };
 LauncherLive(Activity host,int tint){this(host,tint,false);}
 LauncherLive(Activity host,int tint,boolean mediaOnly){
  super(host);this.host=host;this.mediaOnly=mediaOnly;this.tint=tint;sessions=host.getSystemService(MediaSessionManager.class);
  prefs=host.getSharedPreferences("sliver",Activity.MODE_PRIVATE);
  setOrientation(VERTICAL);setPadding(dp(10),0,dp(13),dp(5));
  notes=label(13,tint);notes.setVisibility(GONE);
  notes.setOnClickListener(new OnClickListener(){public void onClick(View v){
   if(LabNotifications.unlocked(host))host.startActivity(new Intent(host,SliverLab.class).putExtra("inbox",true));
  }});
  addView(notes,new LayoutParams(-1,dp(40)));
  media=new SwipeMedia();media.setGravity(Gravity.CENTER_VERTICAL);media.setVisibility(GONE);
  FrameLayout square=new FrameLayout(host);
  android.graphics.drawable.GradientDrawable well=new android.graphics.drawable.GradientDrawable();
  well.setColor(0x333f4d63);well.setCornerRadius(dp(7));square.setBackground(well);square.setClipToOutline(true);
  emptyArt=label(25,tint);emptyArt.setFocusable(false);emptyArt.setGravity(Gravity.CENTER);emptyArt.setText("♪");
  emptyArt.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  square.addView(emptyArt,new FrameLayout.LayoutParams(-1,-1));
  art=new ImageView(host);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  square.addView(art,new FrameLayout.LayoutParams(-1,-1));
  square.setOnClickListener(new OnClickListener(){public void onClick(View v){openPlayer();}});
  square.setContentDescription("Open media app");
  media.addView(square,new LayoutParams(dp(68),dp(68)));
  LinearLayout side=new LinearLayout(host);side.setOrientation(VERTICAL);side.setGravity(Gravity.CENTER_VERTICAL);
  side.setPadding(dp(11),0,0,0);
  LinearLayout labels=new LinearLayout(host);labels.setOrientation(VERTICAL);
  track=label(15,0xfff1f4fa);track.setTypeface(TypefaceHolder.MEDIUM);track.setFocusable(false);track.setForeground(null);
  artist=label(12,0xffb9c4d6);artist.setFocusable(false);artist.setForeground(null);
  labels.addView(track,new LayoutParams(-1,dp(21)));labels.addView(artist,new LayoutParams(-1,dp(16)));
  labels.setOnClickListener(new OnClickListener(){public void onClick(View v){openPlayer();}});
  side.addView(labels,new LayoutParams(-1,-2));
  LinearLayout controls=new LinearLayout(host);controls.setGravity(Gravity.CENTER_VERTICAL);
  previous=new TransportButton(0,"Previous track");
  transport=new TransportButton(1,"Play media");
  next=new TransportButton(2,"Next track");
  controls.addView(previous,new LayoutParams(dp(41),dp(40)));
  controls.addView(transport,new LayoutParams(dp(41),dp(40)));
  controls.addView(next,new LayoutParams(dp(41),dp(40)));
  side.addView(controls,new LayoutParams(-1,dp(40)));
  media.addView(side,new LayoutParams(0,-2,1));
  addView(media,new LayoutParams(-1,dp(84)));
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView label(int sp,int color){
  TextView v=new TextView(host);v.setTextColor(color);v.setTextSize(sp);v.setGravity(Gravity.CENTER_VERTICAL);
  v.setSingleLine(true);v.setEllipsize(TextUtils.TruncateAt.END);v.setFocusable(true);
  android.util.TypedValue a=new android.util.TypedValue();
  if(host.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,a,true))v.setForeground(host.getDrawable(a.resourceId));
  return v;
 }
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();prefs.registerOnSharedPreferenceChangeListener(preferenceChanges);sync();}
 @Override protected void onWindowVisibilityChanged(int visible){super.onWindowVisibilityChanged(visible);if(notes!=null)sync();}
 @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus&&notes!=null)sync();}
 @Override protected void onDetachedFromWindow(){prefs.unregisterOnSharedPreferenceChangeListener(preferenceChanges);stop();super.onDetachedFromWindow();}
 private boolean mediaEnabled(){return mediaOnly?prefs.getBoolean(SliverLab.WIDGET_MEDIA,false):enabled(prefs);}
 private void sync(){
  if(!isAttachedToWindow()||getWindowVisibility()!=VISIBLE){stop();return;}
  if(!LabNotifications.granted(host)||!LabNotifications.unlocked(host)){stop();return;}
  if(!mediaOnly){
   if(!listening){listening=true;LabNotifications.observe(notices);}
   refreshNotes();
  }
  if(!mediaEnabled()||sessions==null){stopMedia();return;}
  if(!mediaListening){
   try{sessions.addOnActiveSessionsChangedListener(changed,new ComponentName(host,LabNotifications.class),main);mediaListening=true;}
   catch(RuntimeException unavailable){stopMedia();return;}
  }
  select(active());
 }
 private void stop(){
  if(listening){listening=false;LabNotifications.forget(notices);}
  stopMedia();
  if(notes!=null){notes.setText("");notes.setVisibility(GONE);}
 }
 private void stopMedia(){
  if(mediaListening){
   mediaListening=false;
   if(sessions!=null)try{sessions.removeOnActiveSessionsChangedListener(changed);}catch(RuntimeException ignored){}
  }
  if(player!=null){try{player.unregisterCallback(updates);}catch(RuntimeException ignored){}player=null;}
  if(media!=null)clearPlayer();
 }
 private void refreshNotes(){
  if(!listening||!LabNotifications.unlocked(host)||!LabNotifications.granted(host)){
   notes.setText("");notes.setVisibility(GONE);return;
  }
  int n=0;
  for(android.service.notification.StatusBarNotification notice:LabNotifications.snapshot(host)){
   {
    android.app.Notification value=notice.getNotification();
    if(value!=null&&value.visibility!=android.app.Notification.VISIBILITY_SECRET&&
      (value.flags&android.app.Notification.FLAG_GROUP_SUMMARY)==0)n++;
   }
  }
  notes.setText(n==0?"Notifications":"Notifications  ·  "+n);notes.setVisibility(VISIBLE);
 }
 private List<MediaController> active(){
  if(!mediaListening||!mediaEnabled()||sessions==null||!LabNotifications.unlocked(host)||!LabNotifications.granted(host))return java.util.Collections.emptyList();
  try{return sessions.getActiveSessions(new ComponentName(host,LabNotifications.class));}
  catch(RuntimeException unavailable){return java.util.Collections.emptyList();}
 }
 private void select(List<MediaController> controllers){
  if(!mediaListening||!mediaEnabled())return;
  MediaController best=null;int ranking=0;
  if(controllers!=null)for(MediaController next:controllers){
   PlaybackState ps=next.getPlaybackState();if(ps==null)continue;
   int state=ps.getState();int rank=state==PlaybackState.STATE_PLAYING?3:state==PlaybackState.STATE_BUFFERING?2:
    state==PlaybackState.STATE_PAUSED?1:0;
   if(rank>ranking){best=next;ranking=rank;}
  }
  if(best==null||player==null||!best.getSessionToken().equals(player.getSessionToken())){
   if(player!=null)player.unregisterCallback(updates);
   player=best;if(player!=null)player.registerCallback(updates,main);
  }
  refreshPlayer();
 }
 private void refreshPlayer(){
  if(player==null||!mediaListening||!mediaEnabled()||!LabNotifications.unlocked(host)||!LabNotifications.granted(host)){
   clearPlayer();return;
  }
  MediaMetadata metadata=player.getMetadata();
  CharSequence title=metadata==null?null:metadata.getDescription().getTitle();
  CharSequence artist=metadata==null?null:metadata.getDescription().getSubtitle();
  String mediaId=metadata==null?null:metadata.getDescription().getMediaId();
  shownTrack=TextUtils.isEmpty(mediaId)&&TextUtils.isEmpty(title)?null:
   String.valueOf(mediaId)+"\n"+String.valueOf(title)+"\n"+String.valueOf(artist);
  if(dismissedToken!=null&&dismissedToken.equals(player.getSessionToken())&&
     (shownTrack==null||shownTrack.equals(dismissedTrack))){
   clearPlayer();return;
  }
  if(dismissedToken!=null){dismissedToken=null;dismissedTrack=null;}
  if(TextUtils.isEmpty(title))try{
   title=host.getPackageManager().getApplicationLabel(host.getPackageManager().getApplicationInfo(player.getPackageName(),0));
  }catch(Exception ignored){title="Media";}
  PlaybackState state=player.getPlaybackState();
  boolean playing=state!=null&&state.getState()==PlaybackState.STATE_PLAYING;
  track.setText(limit(title));this.artist.setText(TextUtils.isEmpty(artist)?"":limit(artist));
  this.artist.setVisibility(TextUtils.isEmpty(artist)?GONE:VISIBLE);
  Bitmap bitmap=metadata==null?null:metadata.getDescription().getIconBitmap();
  if(bitmap==null&&metadata!=null)bitmap=metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
  boolean artwork=bitmap!=null&&!bitmap.isRecycled();
  art.setImageBitmap(artwork?bitmap:null);emptyArt.setVisibility(artwork?GONE:VISIBLE);
  long allowed=state==null?0:state.getActions();
  previous.setVisibility((allowed&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0?VISIBLE:GONE);
  next.setVisibility((allowed&PlaybackState.ACTION_SKIP_TO_NEXT)!=0?VISIBLE:GONE);
  transport.setVisibility((allowed&((playing?PlaybackState.ACTION_PAUSE:PlaybackState.ACTION_PLAY)|PlaybackState.ACTION_PLAY_PAUSE))!=0?VISIBLE:GONE);
  transport.playing=playing;transport.setContentDescription(playing?"Pause media":"Play media");transport.invalidate();
  ((View)transport.getParent()).setVisibility(previous.getVisibility()==VISIBLE||transport.getVisibility()==VISIBLE||next.getVisibility()==VISIBLE?VISIBLE:GONE);
  media.setVisibility(VISIBLE);
 }
 private void clearPlayer(){
  media.reset();track.setText("");artist.setText("");art.setImageDrawable(null);media.setVisibility(GONE);
 }
 private void control(int command){
  if(player==null||!mediaListening||!mediaEnabled()||!LabNotifications.unlocked(host)||!LabNotifications.granted(host))return;
  try{
   PlaybackState state=player.getPlaybackState();if(state==null)return;
   long flags=state.getActions();
   MediaController.TransportControls source=player.getTransportControls();
   if(command==0){if((flags&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0)source.skipToPrevious();}
   else if(command==2){if((flags&PlaybackState.ACTION_SKIP_TO_NEXT)!=0)source.skipToNext();}
   else if(state.getState()==PlaybackState.STATE_PLAYING){
    if((flags&(PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE))!=0)source.pause();
   }else if((flags&(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PLAY_PAUSE))!=0)source.play();
  }catch(RuntimeException unavailable){unavailable();}
 }
 private void dismissPlayer(){
  if(player==null||media.getVisibility()!=VISIBLE)return;
  dismissedToken=player.getSessionToken();dismissedTrack=shownTrack;
  clearPlayer();
 }
 private final class SwipeMedia extends LinearLayout {
  private final int slop;
  private float x,y;
  private int pointer=-1;
  private boolean dragging;
  SwipeMedia(){super(host);slop=android.view.ViewConfiguration.get(host).getScaledTouchSlop();}
  @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
   super.onInitializeAccessibilityNodeInfo(info);
   info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS);
  }
  @Override public boolean performAccessibilityAction(int action,android.os.Bundle arguments){
   if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_DISMISS){dismissPlayer();return true;}
   return super.performAccessibilityAction(action,arguments);
  }
  private void down(android.view.MotionEvent e){dragging=false;pointer=e.getPointerId(0);x=e.getRawX();y=e.getRawY();}
  private boolean accept(android.view.MotionEvent e){
   if(pointer<0||e.getPointerCount()!=1)return false;
   float dx=e.getRawX()-x,dy=e.getRawY()-y;
   if(Math.abs(dy)>slop&&Math.abs(dy)>=Math.abs(dx)){pointer=-1;return false;}
   if(Math.abs(dx)<slop*1.8f||Math.abs(dx)<Math.abs(dy)*1.4f)return false;
   dragging=true;getParent().requestDisallowInterceptTouchEvent(true);return true;
  }
  @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e){
   switch(e.getActionMasked()){
    case android.view.MotionEvent.ACTION_DOWN:down(e);return false;
    case android.view.MotionEvent.ACTION_MOVE:return dragging||accept(e);
    case android.view.MotionEvent.ACTION_CANCEL:pointer=-1;return false;
    default:return false;
   }
  }
  @Override public boolean onTouchEvent(android.view.MotionEvent e){
   switch(e.getActionMasked()){
    case android.view.MotionEvent.ACTION_DOWN:down(e);return true;
    case android.view.MotionEvent.ACTION_MOVE:
     if(e.getPointerCount()!=1){reset();return true;}
     if(dragging||accept(e)){
      float dx=e.getRawX()-x;setTranslationX(dx*.48f);
      setAlpha(Math.max(.5f,1f-Math.abs(dx)/Math.max(1,getWidth())));
     }
     return true;
    case android.view.MotionEvent.ACTION_UP:
     if(dragging&&Math.abs(e.getRawX()-x)>=Math.max(dp(52),getWidth()*.22f)){dismissPlayer();return true;}
     reset();return true;
    case android.view.MotionEvent.ACTION_CANCEL:
    case android.view.MotionEvent.ACTION_POINTER_DOWN:reset();return true;
    default:return true;
   }
  }
  void reset(){pointer=-1;dragging=false;setTranslationX(0f);setAlpha(1f);}
 }
 private static final class TypefaceHolder {
  static final android.graphics.Typeface MEDIUM=android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL);
 }
 private final class TransportButton extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path mark=new Path();
  private final int command;
  private boolean playing;
  TransportButton(final int command,String description){
   super(host);this.command=command;setContentDescription(description);setFocusable(true);
   android.util.TypedValue style=new android.util.TypedValue();
   if(host.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,style,true))setForeground(host.getDrawable(style.resourceId));
   setOnClickListener(new OnClickListener(){public void onClick(View v){control(command);}});
  }
  @Override public CharSequence getAccessibilityClassName(){return android.widget.Button.class.getName();}
  @Override protected void onDraw(Canvas canvas){
   super.onDraw(canvas);
   float x=getWidth()/2f,y=getHeight()/2f,d=getResources().getDisplayMetrics().density;
   paint.setColor(tint);paint.setStyle(Paint.Style.FILL);
   if(command==1){
    paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f*d);canvas.drawCircle(x,y,14*d,paint);
    paint.setStyle(Paint.Style.FILL);
    if(playing){
     canvas.drawRoundRect(x-4.6f*d,y-5.5f*d,x-1.4f*d,y+5.5f*d,d,d,paint);
     canvas.drawRoundRect(x+1.4f*d,y-5.5f*d,x+4.6f*d,y+5.5f*d,d,d,paint);return;
    }
    triangle(canvas,x+1*d,y,1,d);return;
   }
   int direction=command==0?-1:1;
   triangle(canvas,x-direction*1.5f*d,y,direction,d);
   float line=x+direction*6*d;
   canvas.drawRoundRect(line-d,y-5.2f*d,line+d,y+5.2f*d,d,d,paint);
  }
  private void triangle(Canvas canvas,float x,float y,int direction,float d){
   mark.reset();mark.moveTo(x-direction*4.6f*d,y-5.3f*d);mark.lineTo(x+direction*5.3f*d,y);
   mark.lineTo(x-direction*4.6f*d,y+5.3f*d);mark.close();canvas.drawPath(mark,paint);
  }
 }
 private String limit(CharSequence value){return value.length()>95?value.subSequence(0,95)+"…":value.toString();}
 private void openPlayer(){
  if(player==null||!mediaListening||!mediaEnabled()||!LabNotifications.unlocked(host)||!LabNotifications.granted(host))return;
  try{
   int display=host.getWindow().getDecorView().getDisplay().getDisplayId();
   ActivityOptions opt=ActivityOptions.makeBasic();opt.setLaunchDisplayId(display);
   PendingIntent launch=player.getSessionActivity();
   if(launch!=null&&launch.isActivity()&&player.getPackageName().equals(launch.getCreatorPackage())){
    try{launch.send(host,0,null,null,null,null,opt.toBundle());return;}catch(PendingIntent.CanceledException ignore){}
   }
   Intent app=host.getPackageManager().getLaunchIntentForPackage(player.getPackageName());
   ActivityManager am=host.getSystemService(ActivityManager.class);
   if(app!=null&&am!=null&&am.isActivityStartAllowedOnDisplay(host,display,app)){host.startActivity(app,opt.toBundle());return;}
  }catch(RuntimeException ignored){}
  unavailable();
 }
 private void unavailable(){SliverPanel.banner(host,"This player can’t open here.");}
}
