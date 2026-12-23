package me.arc.sliver.nowbar;

import me.arc.sliver.DirectCoverService;
import me.arc.sliver.FlexWidget;
import me.arc.sliver.InnerSurface;
import me.arc.sliver.LabNotifications;
import me.arc.sliver.SliverLab;
import me.arc.sliver.WidgetLiveRefresh;
import me.arc.sliver.cover.PreviewWakeChecks;
import me.arc.sliver.navigation.CoverGridPolicy;
import me.arc.sliver.navigation.CoverGridWidgets;
import me.arc.sliver.notifications.NowNoticeTarget;

import android.appwidget.AppWidgetManager;
import android.app.Notification;
import android.os.PowerManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.MediaMetadata;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.text.TextUtils;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import java.util.LinkedHashMap;
import android.service.notification.StatusBarNotification;
import java.util.List;
import java.util.Map;

/** Event-only monitor; track text is in-memory and disclosed only by explicit opt-in. */
public final class WidgetLiveMedia {
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final Map<MediaSession.Token,Session> tracked=new LinkedHashMap<>();
 private static LabNotifications service;
 private static SharedPreferences prefs;
 private static MediaSessionManager manager;
 static final String TITLE="widget_media_title";
 private static final String EMPTY="";
 private static volatile Snapshot latest;
 private static volatile List<Snapshot> coverLatest=java.util.Collections.emptyList();
 private static boolean screenOff, observingScreen, wakeResynced;
 private static Session chosen;
 private static final Map<MediaSession.Token,NoticeLabels> notices=new LinkedHashMap<>();
 private static final PreviewWakeChecks wakeChecks=new PreviewWakeChecks(new PreviewWakeChecks.Scheduler(){
  public void post(Runnable check,long delay){MAIN.postDelayed(check,delay);}
  public void remove(Runnable check){MAIN.removeCallbacks(check);}
 },new PreviewWakeChecks.Refresh(){public void afterWake(boolean resync){
  if(!observing||screenOff||service==null)return;
  if(!wakeResynced&&interactiveAndUnlocked(service)){
   wakeResynced=true;reconcile();
  }else update();
 }});
 private static final PlaybackOwner<MediaSession.Token> OWNER=new PlaybackOwner<>();
 private static final BroadcastReceiver screen=new BroadcastReceiver(){
  @Override public void onReceive(Context c,Intent i){
   String action=i.getAction();
   if(Intent.ACTION_SCREEN_OFF.equals(action)){
    screenOff=true;wakeChecks.cancel();update();WidgetLiveRefresh.requestImmediate(c);return;
   }
   boolean present=Intent.ACTION_USER_PRESENT.equals(action);
   if(!present&&!Intent.ACTION_SCREEN_ON.equals(action))return;
   screenOff=false;wakeResynced=false;reconcile();wakeChecks.start(present);
   WidgetLiveRefresh.requestImmediate(c);
  }
 };
 public static final class Snapshot {
  public final String title,artist,key;
  final long artRevision,noticeRevision,playbackRun;
  final NowNoticeTarget noticeTarget;
  public final boolean playing,canToggle,canPrevious,canNext;
  Snapshot(Session s,boolean controls,boolean titles){this(s,controls,titles,false);}
  Snapshot(Session s,boolean controls,boolean titles,boolean cover){
   this.title=titles?s.displayTitle():null;this.artist=title==null?null:s.displayArtist();this.key=s.key;playing=s.playing();
   canToggle=controls&&s.allowsToggle();playbackRun=s.lastPlay;
   NoticeLabels n=s.noticeLabels();
   artRevision=controls?s.artRevision:0;noticeRevision=controls&&n!=null?n.updated:0;
   noticeTarget=cover&&controls&&n!=null&&n.title.equals(s.displayTitle())?n.target:null;
   canPrevious=controls&&(s.actions&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0;
   canNext=controls&&(s.actions&PlaybackState.ACTION_SKIP_TO_NEXT)!=0;
  }
  public String runKey(){return key+":"+playbackRun;}
  public boolean sameCover(Snapshot o){
   return same(o)&&playbackRun==o.playbackRun&&artRevision==o.artRevision&&noticeRevision==o.noticeRevision&&
    (noticeTarget==null?o.noticeTarget==null:noticeTarget.same(o.noticeTarget));
  }
  public boolean same(Snapshot o){
   return o!=null&&key.equals(o.key)&&java.util.Objects.equals(title,o.title)&&java.util.Objects.equals(artist,o.artist)&&playing==o.playing
    &&canToggle==o.canToggle&&canPrevious==o.canPrevious&&canNext==o.canNext;
  }
 }
 private static boolean observing;
 private static final Runnable sync=new Runnable(){public void run(){reconcile();}};
 private static final SharedPreferences.OnSharedPreferenceChangeListener setting=new SharedPreferences.OnSharedPreferenceChangeListener(){
  public void onSharedPreferenceChanged(SharedPreferences store,String key){if(key==null||SliverLab.WIDGET_MEDIA.equals(key)||TITLE.equals(key)||CoverBottomSlot.KEY.equals(key)||CoverBottomSlot.PLAYBACK.equals(key)||CoverGridPolicy.ENABLED.equals(key))queue();}
 };
 private static final MediaSessionManager.OnActiveSessionsChangedListener changed=new MediaSessionManager.OnActiveSessionsChangedListener(){
  public void onActiveSessionsChanged(List<MediaController> list){if(observing)replace(withNotificationSessions(list));}
 };
 private WidgetLiveMedia(){}
 public static void notificationChanged(StatusBarNotification n){
  if(service!=null&&prefs!=null&&(prefs.getBoolean(SliverLab.WIDGET_MEDIA,false)||CoverBottomSlot.playback(prefs))&&
     n!=null&&WidgetMediaNotice.isMedia(n.getNotification()))queue();
 }
 static boolean hasMedia(Context c){return snapshot(c)!=null;}
 public static Snapshot snapshot(Context c){
  if(onMain()){if(service!=null&&observing!=permitted(c))queue();}
  else queue();
  Snapshot shown=latest;
  if(shown==null||!enabled(c)||!LabNotifications.granted(c))return null;
  // Even before a pending lock-state update reaches a widget, never issue fresh private text.
  boolean unlocked=interactiveAndUnlocked(c);
  // The widget host can redraw before the unlock broadcast gets delivered.
  if(onMain()&&observing&&service!=null&&unlocked&&!screenOff&&chosen!=null
    &&shown.title==null&&prefs.getBoolean(TITLE,false)){
   update();shown=latest;if(shown==null)return null;
  }
  if((!unlocked&&(shown.title!=null||shown.canToggle||shown.canPrevious||shown.canNext))||
     (shown.title!=null&&!c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(TITLE,false))){
   if(onMain()){refreshPrivacy();return latest;}
   queue();return null;
  }
  return shown;
 }
 private static void refreshPrivacy(){if(observing&&service!=null)update();}
 private static boolean interactiveAndUnlocked(Context c){
  PowerManager power=c.getSystemService(PowerManager.class);
  return power!=null&&power.isInteractive()&&LabNotifications.unlocked(c);
 }
 private static boolean onMain(){return Looper.myLooper()==Looper.getMainLooper();}
 private static boolean enabled(Context c){
  return c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getBoolean(SliverLab.WIDGET_MEDIA,false);
 }
 private static InnerSurface innerHost;
 private static Runnable innerUpdate;
 public static void setInnerHost(InnerSurface host,Runnable update,boolean active){if(active){innerHost=host;innerUpdate=update;}else if(innerHost==host){innerHost=null;innerUpdate=null;}queue();}
 private static boolean innerActive(){return innerHost!=null&&InnerSurface.live(innerHost)&&interactiveAndUnlocked(innerHost)&&(coverEnabled(innerHost)||CoverGridWidgets.ids(innerHost).contains(-3));}
 private static boolean coverActive(Context c){
  return InnerSurface.is(c)?c==innerHost&&innerActive():coverEnabled(c)&&DirectCoverService.mediaCoverVisible()&&LabNotifications.unlocked(c);
 }
 private static boolean coverEnabled(Context c){
  return CoverBottomSlot.playback(c.getSharedPreferences("sliver",Context.MODE_PRIVATE));
 }
 private static boolean permitted(Context c){
  if(!LabNotifications.granted(c))return false;
  if(innerActive()||DirectCoverService.active()&&coverEnabled(c))return true;
  if(!enabled(c))return false;
  try{
   AppWidgetManager w=AppWidgetManager.getInstance(c);
   return DirectCoverService.active()||w!=null&&w.getAppWidgetIds(new ComponentName(c,FlexWidget.class)).length>0;
  }catch(RuntimeException unavailable){return false;}
 }
 private static final Runnable lateCoverCheck=()->{
  if(service!=null&&coverActive(service))reconcile();
 };
 public static void coverHostChanged(){queue();}
 public static void coverWindowShown(){
  if(service==null||!coverEnabled(service))return;
  queue();MAIN.removeCallbacks(lateCoverCheck);MAIN.postDelayed(lateCoverCheck,380);
 }
 public static void coverWindowHidden(){
  MAIN.removeCallbacks(lateCoverCheck);
  if(!innerActive())setCoverLatest(java.util.Collections.emptyList());
 }
 private static void queue(){if(!MAIN.hasCallbacks(sync))MAIN.post(sync);}
 public static void start(final LabNotifications c){
  if(!onMain()){MAIN.post(new Runnable(){public void run(){start(c);}});return;}
  if(service==c){queue();return;}
  stop();service=c;prefs=c.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  prefs.registerOnSharedPreferenceChangeListener(setting);
  manager=c.getSystemService(MediaSessionManager.class);queue();
 }
 public static void stop(){
  if(!onMain()){MAIN.post(new Runnable(){public void run(){stop();}});return;}
  MAIN.removeCallbacks(sync);MAIN.removeCallbacks(lateCoverCheck);
  if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(setting);
  detach();publish(null);prefs=null;manager=null;service=null;
 }
 private static void reconcile(){
  if(service==null||manager==null||!permitted(service)){detach();publish(null);return;}
  try{
   ComponentName key=new ComponentName(service,LabNotifications.class);
   if(!observing){manager.addOnActiveSessionsChangedListener(changed,key,MAIN);observing=true;startScreen();}
   replace(withNotificationSessions(manager.getActiveSessions(key)));
  }catch(RuntimeException denied){detach();publish(null);}
 }
 private static List<MediaController> withNotificationSessions(List<MediaController> sessions){
  Map<MediaSession.Token,MediaController> unique=new LinkedHashMap<>();
  if(sessions!=null)for(MediaController controller:sessions){
   if(controller!=null)unique.put(controller.getSessionToken(),controller);
  }
  notices.clear();
  if(service!=null)try{
   StatusBarNotification[] posted=service.getActiveNotifications();
   if(posted!=null)for(StatusBarNotification status:posted){
    MediaController c=WidgetMediaNotice.controller(service,status);
    if(c==null)continue;
    MediaSession.Token token=c.getSessionToken();
    if(!unique.containsKey(token))unique.put(token,c);
    NoticeLabels label=NoticeLabels.from(status);
    NoticeLabels old=notices.get(token);
    if(label!=null&&(old==null||label.updated>old.updated))notices.put(token,label);
   }
  }catch(RuntimeException unavailable){}
  return new java.util.ArrayList<>(unique.values());
 }
 private static void replace(List<MediaController> sessions){
  Map<MediaSession.Token,Session> next=new LinkedHashMap<>();
  if(sessions!=null)for(MediaController controller:sessions){
   if(controller==null||next.size()>=16)continue;
   MediaSession.Token token=controller.getSessionToken();
   if(next.containsKey(token))continue;
   Session previous=tracked.remove(token);
   if(previous!=null){
    try{previous.apply(controller.getPlaybackState());previous.apply(controller.getMetadata());}catch(RuntimeException unavailable){}
    next.put(token,previous);
   }
   else try{Session record=new Session(controller);controller.registerCallback(record,MAIN);next.put(token,record);}catch(RuntimeException ignored){}
  }
  for(Session old:tracked.values())old.detach();
  tracked.clear();tracked.putAll(next);update();
 }
 private static void detach(){
  if(observing&&manager!=null)try{manager.removeOnActiveSessionsChangedListener(changed);}catch(RuntimeException ignored){}
  setCoverLatest(java.util.Collections.emptyList());
  wakeChecks.cancel();notices.clear();observing=false;for(Session old:tracked.values())old.detach();tracked.clear();chosen=null;OWNER.clear();
  if(observingScreen&&service!=null)try{service.unregisterReceiver(screen);}catch(RuntimeException ignored){}
  observingScreen=false;screenOff=false;
 }
 private static void startScreen(){
  if(observingScreen||service==null)return;
  try{
   IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
   if(Build.VERSION.SDK_INT>=33)service.registerReceiver(screen,f,Context.RECEIVER_EXPORTED); // Protected system actions only.
   else service.registerReceiver(screen,f);
   observingScreen=true;
  }catch(RuntimeException ignored){}
 }
 private static void update(){
  if(!observing||service==null)return;
  Session last=tracked.get(OWNER.token());
  if(last==null||last.state==PlaybackState.STATE_NONE||last.state==PlaybackState.STATE_STOPPED||last.state==PlaybackState.STATE_ERROR)OWNER.release();
  Session best=last!=null&&last.playing()&&OWNER.canPlay(last.token)?last:null;
  if(best==null)for(Session s:tracked.values()){
   if(s.playing()&&OWNER.canPlay(s.token)){best=s;break;}
  }
  if(best!=null)OWNER.adopt(best.token);
  else if(last!=null&&last.state==PlaybackState.STATE_PAUSED&&last.hasTrack()&&OWNER.owns(last.token))best=last;
  else for(Session s:tracked.values()){
   if(s.state==PlaybackState.STATE_PAUSED&&s.noticeLabels()!=null&&OWNER.seedPaused(s.token)){best=s;break;}
  }
  chosen=best;
  boolean unlocked=!screenOff&&interactiveAndUnlocked(service);
  boolean titles=unlocked&&prefs.getBoolean(TITLE,false);
  publish(best==null||!enabled(service)?null:new Snapshot(best,unlocked,titles));
  if((!coverActive(service)&&!innerActive())||!LabNotifications.granted(service)){
   setCoverLatest(java.util.Collections.emptyList());return;
  }
  java.util.ArrayList<Session> players=new java.util.ArrayList<>();
  for(Session s:tracked.values())if(s.coverRank()>0)players.add(s);
  players.sort((a,b)->{
   int rank=Integer.compare(b.coverRank(),a.coverRank());
   return rank!=0?rank:Long.compare(b.lastPlay,a.lastPlay);
  });
  boolean coverTitles=prefs.getBoolean(TITLE,false);
  java.util.ArrayList<Snapshot> visible=new java.util.ArrayList<>();
  for(int i=0;i<Math.min(players.size(),CoverPlaybackStack.LIMIT);i++)visible.add(new Snapshot(players.get(i),true,coverTitles,true));
  setCoverLatest(java.util.Collections.unmodifiableList(visible));
 }
 private static String clean(CharSequence value){
  if(TextUtils.isEmpty(value))return null;
  String raw=value.toString().trim();
  return raw.length()>90?raw.substring(0,89)+"…":raw.isEmpty()?null:raw;
 }
 private static String title(MediaMetadata data){
  if(data==null)return null;
  String title=clean(data.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE));
  if(title==null)title=clean(data.getString(MediaMetadata.METADATA_KEY_TITLE));
  return title==null?clean(data.getDescription().getTitle()):title;
 }
 private static String artist(MediaMetadata data){
  if(data==null)return null;
  String artist=clean(data.getString(MediaMetadata.METADATA_KEY_ARTIST));
  if(artist==null)artist=clean(data.getDescription().getSubtitle());
  return artist;
 }
 private static final class NoticeLabels {
  final String title,artist;
  final long updated;final Icon artwork;final NowNoticeTarget target;
  NoticeLabels(String title,String artist,long updated,Icon artwork,NowNoticeTarget target){
   this.title=title;this.artist=artist;this.updated=updated;this.artwork=artwork;this.target=target;
  }
  static NoticeLabels from(StatusBarNotification status){
   Notification n=status.getNotification();
   if(n==null||n.extras==null||!WidgetMediaNotice.isMedia(n))return null;
   try{
    String title=clean(n.extras.getCharSequence(Notification.EXTRA_TITLE));
    if(title==null)return null;
    String artist=clean(n.extras.getCharSequence(Notification.EXTRA_TEXT));
    Icon icon=n.getLargeIcon();
    // Only the in-memory icons from this exact playback notification; never resolve a link.
    if(icon!=null&&(Build.VERSION.SDK_INT<28||
      (icon.getType()!=Icon.TYPE_BITMAP&&icon.getType()!=Icon.TYPE_ADAPTIVE_BITMAP)))icon=null;
    return new NoticeLabels(title,artist,status.getPostTime(),icon,NowNoticeTarget.from(status));
   }catch(RuntimeException unavailable){return null;}
  }
 }
 private static String track(MediaMetadata data){
  if(data==null)return EMPTY;
  String id=mediaId(data),text=title(data);
  return TextUtils.isEmpty(id)&&text==null?EMPTY:(id==null?"":id)+"\n"+(text==null?"":text);
 }
 private static String mediaId(MediaMetadata data){
  String id=data==null?null:data.getDescription().getMediaId();
  return TextUtils.isEmpty(id)?EMPTY:id.length()>128?id.substring(0,128):id;
 }
 private static final class Session extends MediaController.Callback {
  final MediaController controller;
  final MediaSession.Token token;
  int state;
  long actions,queueItem=MediaSession.QueueItem.UNKNOWN_ID;
  String track=EMPTY,id=EMPTY,title,artist,previousNoticeTitle,key=java.util.UUID.randomUUID().toString();
  boolean titleOmitted;
  long lastStateTime,artRevision,lastPlay;
  int coverRank(){
   return CoverPlaybackStack.rank(playing(),state==PlaybackState.STATE_PAUSED,allowsToggle(),lastPlay>0,noticeLabels()!=null,hasTrack());
  }
  Session(MediaController c){controller=c;token=c.getSessionToken();apply(c.getPlaybackState());apply(c.getMetadata());}
  boolean playing(){return state==PlaybackState.STATE_PLAYING;}
  NoticeLabels noticeLabels(){
   NoticeLabels notice=notices.get(token);
   return notice==null||notice.title.equals(previousNoticeTitle)?null:notice;
  }
  boolean hasTrack(){return !track.isEmpty()||noticeLabels()!=null;}
  String displayTitle(){
   if(title!=null&&(state==PlaybackState.STATE_PAUSED||!titleOmitted))return title;
   NoticeLabels notice=noticeLabels();return notice==null?null:notice.title;
  }
  String displayArtist(){
   String shown=displayTitle();
   if(shown==null)return null;
   NoticeLabels notice=noticeLabels();
   String detail=shown.equals(title)&&artist!=null?artist:notice!=null&&shown.equals(notice.title)?notice.artist:null;
   return shown.equals(detail)?null:detail;
  }
  void clearTrack(){
   if(!track.isEmpty())key=java.util.UUID.randomUUID().toString();
   track=EMPTY;id=EMPTY;title=null;artist=null;titleOmitted=true;
  }
  boolean allowsToggle(){return (actions&((playing()?PlaybackState.ACTION_PAUSE:PlaybackState.ACTION_PLAY)|PlaybackState.ACTION_PLAY_PAUSE))!=0;}
  void apply(PlaybackState next){
   long mark=next==null?0:next.getLastPositionUpdateTime();
   if(mark>0&&mark<lastStateTime)return;
   if(mark>0)lastStateTime=mark;
   int was=state;
   state=next==null?PlaybackState.STATE_NONE:next.getState();
   if(state==PlaybackState.STATE_PLAYING&&was!=PlaybackState.STATE_PLAYING)lastPlay=android.os.SystemClock.elapsedRealtime()+1;
   actions=next==null?0:next.getActions();
   long found=next==null?MediaSession.QueueItem.UNKNOWN_ID:next.getActiveQueueItemId();
   if(found!=MediaSession.QueueItem.UNKNOWN_ID){
    if(queueItem!=MediaSession.QueueItem.UNKNOWN_ID&&queueItem!=found){
     NoticeLabels old=notices.get(token);
     // Do not fill a new queue item's blank metadata with the previous track's label.
     previousNoticeTitle=title!=null?title:old==null?null:old.title;
     clearTrack();
    }
    queueItem=found;
   }
   if(state==PlaybackState.STATE_STOPPED||state==PlaybackState.STATE_NONE||state==PlaybackState.STATE_ERROR){
    clearTrack();queueItem=MediaSession.QueueItem.UNKNOWN_ID;lastPlay=0;
   }
   OWNER.onPlayback(token,playing(),state==PlaybackState.STATE_PAUSED||state==PlaybackState.STATE_STOPPED);
  }
  void apply(MediaMetadata data){
   String nextId=mediaId(data),nextTitle=title(data);
   // An explicit media ID change or title change takes precedence over pause retention.
   boolean newId=!nextId.isEmpty()&&!nextId.equals(id)&&(!id.isEmpty()||nextTitle==null);
   boolean newTitle=nextTitle!=null&&title!=null&&!nextTitle.equals(title);
   if(newId||newTitle)clearTrack();
   if(!nextId.isEmpty())id=nextId;
   titleOmitted=nextTitle==null;
   if(nextTitle!=null)title=nextTitle;
   String nextArtist=artist(data);if(nextArtist!=null)artist=nextArtist;
   if(!id.isEmpty()||title!=null){
    if(track.isEmpty())key=java.util.UUID.randomUUID().toString();
    track=id+"\n"+(title==null?"":title);
   }
  }
  @Override public void onMetadataChanged(MediaMetadata data){apply(data);artRevision++;update();}
  @Override public void onPlaybackStateChanged(PlaybackState next){apply(next);update();}
  @Override public void onSessionDestroyed(){if(tracked.get(token)==this){tracked.remove(token);detach();update();}}
  void detach(){try{controller.unregisterCallback(this);}catch(RuntimeException ignored){}}
 }
 private static void publish(Snapshot value){
  Snapshot before=latest;
  if(before==null?value==null:before.sameCover(value))return;
  boolean widgetChanged=before==null||!before.same(value);
  latest=value;
  if(service!=null&&widgetChanged){
   WidgetLiveRefresh.request(service.getApplicationContext());
   if(prefs.getBoolean(CoverGridPolicy.ENABLED,false)&&DirectCoverService.active())DirectCoverService.mediaChanged();
  }
 }
 private static void setCoverLatest(List<Snapshot> next){
  List<Snapshot> prior=coverLatest;
  if(prior.size()==next.size()){
   boolean equal=true;
   for(int i=0;i<prior.size();i++)if(!prior.get(i).sameCover(next.get(i))){equal=false;break;}
   if(equal)return;
  }
  coverLatest=next;DirectCoverService.mediaChanged();if(innerUpdate!=null)innerUpdate.run();
 }
 public static List<Snapshot> coverSnapshots(Context c){
  return coverActive(c)&&LabNotifications.granted(c)
   ?coverLatest:java.util.Collections.emptyList();
 }
 private static Session coverSession(Context c,String expected){
  if(expected==null||!coverActive(c)||!LabNotifications.granted(c))return null;
  for(Session s:tracked.values())if(expected.equals(s.key)&&s.coverRank()>0)return s;
  return null;
 }
 private static Session freshCoverSession(Context c,String expected){
  Session s=coverSession(c,expected);
  if(s==null)return null;
  try{
   s.apply(s.controller.getPlaybackState());s.apply(s.controller.getMetadata());
   return expected.equals(s.key)&&s.coverRank()>0?s:null;
  }catch(RuntimeException unavailable){return null;}
 }
 public static boolean dismissCoverNotice(Context c,Snapshot displayed){
  if(displayed==null||displayed.noticeTarget==null||!onMain())return false;
  Session s=freshCoverSession(c,displayed.key);
  if(s==null)return false;
  // Scope to the actual token as well as notification key, revision and package.
  return LabNotifications.dismissNowNotice(c,displayed.noticeTarget,s.token);
 }
 public static void coverAction(Context c,String command,String expected){
  if(!onMain()){MAIN.post(()->coverAction(c,command,expected));return;}
  Session s=freshCoverSession(c,expected);
  if(s==null){update();return;}
  try{transport(s,command);}catch(RuntimeException unavailable){queue();}
 }
 private static void transport(Session s,String command){
  MediaController.TransportControls controls=s.controller.getTransportControls();
  if("toggle".equals(command)&&s.allowsToggle()){
   if(s.playing())controls.pause();else controls.play();
  }else if("previous".equals(command)&&(s.actions&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0)controls.skipToPrevious();
  else if("next".equals(command)&&(s.actions&PlaybackState.ACTION_SKIP_TO_NEXT)!=0)controls.skipToNext();
 }
 public static void action(final Context c,final String command,final String expected){
  if(!onMain()){MAIN.post(new Runnable(){public void run(){action(c,command,expected);}});return;}
  if(!enabled(c)||!LabNotifications.granted(c)||!LabNotifications.unlocked(c)||expected==null)return;
  Session s=chosen;if(s==null||!expected.equals(s.key))return;
  try{
   s.apply(s.controller.getPlaybackState());s.apply(s.controller.getMetadata());update();
   if(chosen!=s||!expected.equals(s.key))return;
   if("dismiss".equals(command)){OWNER.dismiss(s.token,s.state==PlaybackState.STATE_PAUSED);update();return;}
   transport(s,command);
  }catch(RuntimeException unavailable){queue();}
 }
 /** Artwork belongs to the currently visible unlocked cover session only. */
 public static Drawable coverArtwork(Context c,String expected,boolean showArtwork){
  if(!onMain()||!coverActive(c))return null;
  MediaController controller=current(c,expected);
  if(controller==null)return null;
  Session s=coverSession(c,expected);
  if(s==null)return null;
  if(showArtwork){
   try{
    MediaMetadata meta=controller.getMetadata();
    String actualId=mediaId(meta),actualTitle=title(meta);
    boolean sameTrack=(s.id.isEmpty()||s.id.equals(actualId))&&
     (s.title==null||s.title.equals(actualTitle));
    if(sameTrack&&meta!=null){
     for(String key:new String[]{MediaMetadata.METADATA_KEY_ART,MediaMetadata.METADATA_KEY_ALBUM_ART,MediaMetadata.METADATA_KEY_DISPLAY_ICON}){
      Bitmap art=meta.getBitmap(key);
      if(art!=null&&!art.isRecycled())return new BitmapDrawable(c.getResources(),art);
     }
    }
    NoticeLabels notice=s.noticeLabels();
    if(notice!=null&&notice.artwork!=null&&notice.title.equals(s.displayTitle())){
     Drawable art=notice.artwork.loadDrawable(c);
     if(art!=null)return art;
    }
   }catch(RuntimeException unavailable){}
  }
  return null;
 }
 public static MediaController current(Context c,String expected){
  Session s=freshCoverSession(c,expected);
  return s==null?null:s.controller;
 }
 public static String coverAppLabel(Context c,String expected){
  Session s=coverSession(c,expected);
  if(s!=null)try{
   android.content.pm.PackageManager pm=c.getPackageManager();
   return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(s.controller.getPackageName(),0)));
  }catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException ignored){}
  return "Now Playing";
 }
 public static MediaController current(Context c){
  if(!enabled(c)||!LabNotifications.unlocked(c)||!LabNotifications.granted(c))return null;
  Session s=chosen;
  return s!=null&&active(s.controller)?s.controller:null;
 }
 public static boolean active(MediaController controller){
  if(controller==null)return false;
  try{
   PlaybackState s=controller.getPlaybackState();if(s==null)return false;
   if(s.getState()==PlaybackState.STATE_PLAYING)return true;
   if(s.getState()!=PlaybackState.STATE_PAUSED||!OWNER.owns(controller.getSessionToken()))return false;
   if(!track(controller.getMetadata()).isEmpty())return true;
   Session cached=tracked.get(controller.getSessionToken());
   if(cached==null||cached.state!=PlaybackState.STATE_PAUSED||!cached.hasTrack())return false;
   long q=s.getActiveQueueItemId();
   return q==MediaSession.QueueItem.UNKNOWN_ID||cached.queueItem==MediaSession.QueueItem.UNKNOWN_ID||q==cached.queueItem;
  }catch(RuntimeException unavailable){return false;}
 }
 /** Initial paused media may seed ownership only when backed by a live media notification. */
 static final class PlaybackOwner<T> {
  private T current;
  private boolean started;
  // Retain dismissed tokens across brief inventory replacement, without retaining media data.
  private final LinkedHashMap<T,Boolean> dismissed=new LinkedHashMap<>();
  T token(){return current;}
  boolean canPlay(T token){return token!=null&&!dismissed.containsKey(token);}
  boolean owns(T token){return token!=null&&token.equals(current)&&canPlay(token);}
  void adopt(T token){if(canPlay(token)){current=token;started=true;}}
  boolean seedPaused(T token){
   if(started||!canPlay(token))return false;
   adopt(token);return true;
  }
  void release(){current=null;}
  void dismiss(T token,boolean alreadyPaused){
   if(!owns(token))return;
   releasedDismissal(token,alreadyPaused);release();
  }
  private void releasedDismissal(T token,boolean canResume){
   dismissed.put(token,canResume);
   if(dismissed.size()>64)dismissed.remove(dismissed.keySet().iterator().next());
  }
  void onPlayback(T token,boolean playing,boolean explicitPauseOrStop){
   Boolean armed=dismissed.get(token);
   if(armed==null)return;
   if(playing&&armed) dismissed.remove(token);
   else if(explicitPauseOrStop)dismissed.put(token,true);
  }
  void clear(){release();dismissed.clear();started=false;}
 }

}
