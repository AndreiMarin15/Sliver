package me.arc.sliver.notifications;

import me.arc.sliver.LabNotifications;
import me.arc.sliver.appearance.PopupStyle;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.nowbar.WidgetMediaNotice;
import me.arc.sliver.ui.SliverPanel;
import me.arc.sliver.ui.SliverPress;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.ActivityManager;
import android.app.Dialog;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Unlocked in-process readout for one application's notifications. */
public final class NoticeSheet {
 private final Activity host;
 private final int accent,surface,ink,dim;
 private final PopupStyle style;
 private final Runnable onDismiss;
 private Dialog dialog;
 private boolean composing,opening,sending;
 private android.widget.EditText replyDraft;
 private LinearLayout body,composerSlot;
 private ScrollView noticeScroll;
 private View grip,replyChips;
 private ReplyFrame replyFrame;
 private LinearLayout noticeBar;
 private TextView quoteMessage;
 private int quoteLimit;
 private final class ReplyFrame extends LinearLayout {
  final android.graphics.Rect visible=new android.graphics.Rect();
  int normalTop,normalBottom,before,lastVisible=-1;
  boolean lastIme;
  ReplyFrame(){super(host);}
  int asDp(int pixels){return Math.round(pixels/host.getResources().getDisplayMetrics().density);}
  void remember(){
   getWindowVisibleDisplayFrame(visible);
   before=visible.height()>0?asDp(visible.height()):style.height();
  }
  boolean reportedIme(){
   if(android.os.Build.VERSION.SDK_INT<30)return false;
   android.view.WindowInsets i=getRootWindowInsets();
   return i!=null&&i.isVisible(android.view.WindowInsets.Type.ime());
  }
  void observe(){
   getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener(){
    public void onGlobalLayout(){
     if(!composing||replyFrame!=ReplyFrame.this)return;
     getWindowVisibleDisplayFrame(visible);
     int h=visible.height();boolean ime=reportedIme();
     if(h!=lastVisible||ime!=lastIme){lastVisible=h;lastIme=ime;requestLayout();}
    }
   });
  }
  @Override protected void onMeasure(int ws,int hs){
   if(noticeBar!=null&&replyFrame==this){
    getWindowVisibleDisplayFrame(visible);
    int screen=style.height();
    int frame=asDp(visible.height());
    int cap=View.MeasureSpec.getMode(hs)==View.MeasureSpec.UNSPECIFIED?screen:asDp(View.MeasureSpec.getSize(hs));
    int available=Math.min(screen,Math.min(cap,frame>0?frame:screen));
    if(composing){
     boolean ime=ReplyFit.keyboard(reportedIme(),before,frame,cap);
     boolean compact=ReplyFit.compact(available,ime);
     int top=compact?dp(4):normalTop,bottom=compact?dp(6):normalBottom;
     if(getPaddingTop()!=top||getPaddingBottom()!=bottom)setPadding(getPaddingLeft(),top,getPaddingRight(),bottom);
     int bar=ReplyFit.header(available,compact);
     noticeBar.setVisibility(bar==0?View.GONE:View.VISIBLE);
     noticeBar.getLayoutParams().height=dp(bar);
     if(replyChips!=null)replyChips.setVisibility(compact?View.GONE:View.VISIBLE);
     if(quoteMessage!=null&&quoteMessage.getMaxLines()!=(compact?2:3))quoteMessage.setMaxLines(compact?2:3);
     if(replyDraft!=null&&replyDraft.getMaxLines()!=(compact?1:2))replyDraft.setMaxLines(compact?1:2);
     quoteLimit=dp(ReplyFit.quote(available,compact,bar,errorLine!=null,asDp(top+bottom)));
     // A floating dialog may claim the old height for one frame after the cover keyboard appears.
     if(ime&&frame>0)hs=View.MeasureSpec.makeMeasureSpec(Math.min(dp(available),View.MeasureSpec.getMode(hs)==View.MeasureSpec.UNSPECIFIED?Integer.MAX_VALUE:View.MeasureSpec.getSize(hs)),View.MeasureSpec.AT_MOST);
    }else{
     noticeBar.setVisibility(View.VISIBLE);noticeBar.getLayoutParams().height=dp(46);
     if(getPaddingTop()!=normalTop||getPaddingBottom()!=normalBottom)setPadding(getPaddingLeft(),normalTop,getPaddingRight(),normalBottom);
    }
   }
   super.onMeasure(ws,hs);
  }
 }
 private int returnScroll;
 private final java.util.Set<String> expanded=new java.util.HashSet<>();
 private TextView errorLine;
 private String rendered;
 private String animatedNoticeKey;
 private boolean returningToNoticeList;
 private final java.util.Set<String> visibleNoticeKeys=new java.util.HashSet<>();
 private final java.util.Set<String> arrivingNoticeKeys=new java.util.HashSet<>();
 private String pkg,label;
 public NoticeSheet(Activity host,int accent){this(host,accent,null);}
 public NoticeSheet(Activity host,int accent,Runnable onDismiss){
  this.host=host;this.onDismiss=onDismiss;
  surface=SliverTheme.surface(host.getSharedPreferences("sliver",Activity.MODE_PRIVATE).getInt(SliverTheme.SURFACE_KEY,0));
  style=new PopupStyle(host);this.accent=style.accent;ink=style.ink;dim=style.muted;
 }
 static final class Preview {
  final String sender,excerpt;
  final long posted;
  Preview(String sender,String excerpt,long posted){this.sender=sender;this.excerpt=excerpt;this.posted=posted;}
 }
 private static final class Notice {
  final StatusBarNotification source;
  final Preview preview;
  final String fullText;
  Notice(StatusBarNotification source){
   this.source=source;
   Notification n=source.getNotification();Bundle extra=n.extras;
   String sender=read(extra,Notification.EXTRA_TITLE,100),excerpt=read(extra,Notification.EXTRA_BIG_TEXT,450);
   if(excerpt.isEmpty())excerpt=read(extra,Notification.EXTRA_TEXT,450);
   String complete=readFull(extra,Notification.EXTRA_BIG_TEXT);
   if(complete.isEmpty())complete=readFull(extra,Notification.EXTRA_TEXT);
   try{
    Parcelable[] bundled=extra==null?null:extra.getParcelableArray(Notification.EXTRA_MESSAGES);
    if(bundled!=null){
     List<Notification.MessagingStyle.Message> messages=Notification.MessagingStyle.Message.getMessagesFromBundleArray(bundled);
     if(!messages.isEmpty()){
      Notification.MessagingStyle.Message latest=messages.get(messages.size()-1);
      String person=plain(latest.getSenderPerson()==null?null:latest.getSenderPerson().getName(),100);
      String message=plain(latest.getText(),450);
      if(!person.isEmpty())sender=person;
      if(!message.isEmpty())excerpt=message;
      String raw=NoticeThreads.fullText(latest.getText());
      if(!raw.isEmpty())complete=raw;
     }
    }
   }catch(RuntimeException ignored){}
   preview=new Preview(sender,excerpt,source.getPostTime());
   fullText=complete;
  }
 }
 private static final class Conversation {
  final String key, title;
  final List<List<NoticeThreads.Line<Notice>>> snapshots=new ArrayList<>();
  List<NoticeThreads.Line<Notice>> messages;
  NoticeThreads.Line<Notice> latest;
  Conversation(String key,String title){this.key=key;this.title=title;}
  void finish(){
   messages=NoticeThreads.merge(snapshots);
   latest=messages.get(messages.size()-1);
   for(int i=messages.size()-2;i>=0&&messages.get(i).when==latest.when;i--){
    NoticeThreads.Line<Notice> candidate=messages.get(i);
    if(candidate.source.preview.posted>latest.source.preview.posted)latest=candidate;
   }
  }
 }
 private static String personId(android.app.Person p){
  if(p==null)return "";
  String id=plain(p.getKey(),200);
  return id.isEmpty()?plain(p.getUri(),200):id;
 }
 private static Map<String,Conversation> conversations(List<Notice> notices){
  Map<String,Conversation> out=new java.util.LinkedHashMap<>();
  for(Notice notice:notices){
   Notification n=notice.source.getNotification();Bundle e=n.extras;
   List<Notification.MessagingStyle.Message> bundled=Collections.emptyList();
   String group=read(e,Notification.EXTRA_CONVERSATION_TITLE,100),shortcut=n.getShortcutId();
   String ownId="",ownName="";
   boolean groupChat=false;
   try{
    Parcelable[] values=e==null?null:android.os.Build.VERSION.SDK_INT>=33?
     e.getParcelableArray(Notification.EXTRA_MESSAGES,Parcelable.class):e.getParcelableArray(Notification.EXTRA_MESSAGES);
    if(values!=null)bundled=Notification.MessagingStyle.Message.getMessagesFromBundleArray(values);
    if(e!=null){
     groupChat=e.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION,!group.isEmpty());
     android.app.Person user=android.os.Build.VERSION.SDK_INT>=33?
      e.getParcelable(Notification.EXTRA_MESSAGING_PERSON,android.app.Person.class):
      (android.app.Person)e.getParcelable(Notification.EXTRA_MESSAGING_PERSON);
     ownId=personId(user);ownName=plain(user==null?null:user.getName(),100);
    }
   }catch(RuntimeException ignored){}
   if(bundled.isEmpty()&&!Notification.CATEGORY_MESSAGE.equals(n.category))continue;
   Map<String,List<NoticeThreads.Line<Notice>>> local=new java.util.LinkedHashMap<>();
   for(Notification.MessagingStyle.Message m:bundled){
    android.app.Person person=m.getSenderPerson();
    if(person==null)continue;
    String sender=plain(person.getName(),100),identity=personId(person);
    if((!ownId.isEmpty()&&ownId.equals(identity))||(ownId.isEmpty()&&identity.isEmpty()&&!ownName.isEmpty()&&ownName.equals(sender)))continue;
    CharSequence raw=m.getText();
    String message=NoticeThreads.fullText(raw);
    if(message.isEmpty()&&m.getDataMimeType()!=null)message="Attachment";
    if(message.isEmpty())continue;
    appendSender(out,local,notice,shortcut,groupChat?group:"",groupChat,identity,sender,message,m.getTimestamp());
   }
   if(bundled.isEmpty()){
    if(e!=null)try{
     CharSequence[] list=e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
     if(list!=null)for(CharSequence line:list){
      String message=NoticeThreads.fullText(line);
      if(!message.isEmpty())appendSender(out,local,notice,shortcut,groupChat?group:"",groupChat,"",notice.preview.sender,message,0);
     }
    }catch(RuntimeException ignored){}
    if(local.isEmpty()&&!notice.fullText.isEmpty())appendSender(out,local,notice,shortcut,groupChat?group:"",groupChat,"",notice.preview.sender,notice.fullText,notice.preview.posted);
   }
   for(Map.Entry<String,List<NoticeThreads.Line<Notice>>> part:local.entrySet())out.get(part.getKey()).snapshots.add(part.getValue());
  }
  for(Conversation thread:out.values())thread.finish();
  return out;
 }
 private static void appendSender(Map<String,Conversation> threads,Map<String,List<NoticeThreads.Line<Notice>>> local,
    Notice notice,String shortcut,String chat,boolean groupChat,String identity,String sender,String message,long when){
  String key=NoticeThreads.senderKey(shortcut,chat,groupChat,identity,sender,notice.source.getKey());
  Conversation thread=threads.get(key);
  if(thread==null){
   String heading=sender.isEmpty()?"Message":sender;
   if(groupChat&&!chat.isEmpty()&&!chat.equalsIgnoreCase(heading))heading+=" · "+chat;
   thread=new Conversation(key,heading);threads.put(key,thread);
  }
  List<NoticeThreads.Line<Notice>> lines=local.get(key);
  if(lines==null){lines=new ArrayList<>();local.put(key,lines);}
  lines.add(new NoticeThreads.Line<>(notice,sender,message,when>0?when:notice.preview.posted));
 }
 private static String plain(CharSequence value,int max){
  if(value==null)return "";
  return value.subSequence(0,Math.min(max,value.length())).toString().replace('\n',' ').replace('\r',' ').trim();
 }
 private static String readFull(Bundle b,String key){
  try{return b==null?"":NoticeThreads.fullText(b.getCharSequence(key));}catch(RuntimeException ignored){return "";}
 }
 private static String expandKey(Notice notice){return "single-notification:"+notice.source.getKey();}
 private static String read(Bundle b,String key,int max){
  try{return b==null?"":plain(b.getCharSequence(key),max);}catch(RuntimeException ignored){return "";}
 }
 private static boolean included(StatusBarNotification item){
  return item!=null&&android.os.Process.myUserHandle().equals(item.getUser())&&item.getNotification()!=null&&!WidgetMediaNotice.isMedia(item.getNotification())&&item.getNotification().visibility!=Notification.VISIBILITY_SECRET&&(item.getNotification().flags&Notification.FLAG_GROUP_SUMMARY)==0;
 }
 private static List<Notice> current(Activity a,String pkg){
  ArrayList<Notice> rows=new ArrayList<>();
  for(StatusBarNotification item:LabNotifications.snapshot(a)){
   if(!included(item)||!pkg.equals(item.getPackageName()))continue;
   try{rows.add(new Notice(item));}catch(RuntimeException ignored){}
  }
  Collections.sort(rows,new Comparator<Notice>(){public int compare(Notice a,Notice b){return Long.compare(b.preview.posted,a.preview.posted);}});
  return rows;
 }
 static Map<String,Preview> previews(Activity host,java.util.Set<String> pinned){
  HashMap<String,Preview> result=new HashMap<>();
  if(pinned.isEmpty())return result;
  for(StatusBarNotification item:LabNotifications.snapshot(host)){
   if(!included(item)||!pinned.contains(item.getPackageName()))continue;
   String pkg=item.getPackageName();Preview previous=result.get(pkg);
   if(previous!=null&&previous.posted>=item.getPostTime())continue;
   try{
    Preview p=new Notice(item).preview;
    if(!p.sender.isEmpty()||!p.excerpt.isEmpty())result.put(pkg,p);
   }catch(RuntimeException ignored){}
  }
  return result;
 }
 static String relative(long time){
  long now=System.currentTimeMillis();
  if(now-time<60000L)return "now";
  return DateUtils.getRelativeTimeSpanString(time,now,DateUtils.MINUTE_IN_MILLIS,DateUtils.FORMAT_ABBREV_RELATIVE).toString();
 }
 private boolean allowed(){return LabNotifications.granted(host)&&LabNotifications.unlocked(host)&&!host.isFinishing()&&!host.isDestroyed();}
 private int dp(int value){return Math.round(host.getResources().getDisplayMetrics().density*value);}
 private GradientDrawable shape(int color,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
 }
 private TextView text(String value,int sp,int color){
  TextView t=new TextView(host);t.setText(value);t.setTextSize(sp);t.setTextColor(color);return t;
 }
 private int tintSurface(int percent){return SliverTheme.mix(style.raised,accent,percent);}
 private int actionInk(){return style.onAccent;}
 private RippleDrawable ripple(int color,int radius){return style.ripple(color,radius);}
 private Button chip(String label,final Runnable action){
  Button b=new Button(host,null,0);b.setText(label);b.setTextSize(12);b.setTextColor(accent);
  b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setEllipsize(TextUtils.TruncateAt.END);
  b.setMaxWidth(dp(190));b.setPadding(dp(12),0,dp(12),0);b.setBackground(ripple(tintSurface(6),22));
  SliverPress.control(b,false,new View.OnClickListener(){public void onClick(View view){if(allowed())action.run();else close();}});
  return b;
 }
 private static final int OPEN=0, DISMISS=1, CLOSE=2;
 private View icon(final int type,String description,final Runnable action){
  View v=new View(host){
   private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
   @Override protected void onDraw(Canvas canvas){
    super.onDraw(canvas);canvas.save();
    canvas.translate((getWidth()-dp(20))/2f,(getHeight()-dp(20))/2f);
    canvas.scale(dp(20)/20f,dp(20)/20f);
    pen.setColor(type==OPEN?accent:dim);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.6f);
    pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
    if(type==OPEN){
     Path p=new Path();p.moveTo(9,4);p.lineTo(4,4);p.lineTo(4,16);p.lineTo(16,16);p.lineTo(16,11);canvas.drawPath(p,pen);
     canvas.drawLine(9,11,16,4,pen);canvas.drawLine(11,4,16,4,pen);canvas.drawLine(16,4,16,9,pen);
    }else if(type==DISMISS){
     Path p=new Path();p.moveTo(6,6);p.lineTo(7,16);p.lineTo(13,16);p.lineTo(14,6);canvas.drawPath(p,pen);
     canvas.drawLine(4,5,16,5,pen);canvas.drawLine(8,3,12,3,pen);
    }else{
     canvas.drawLine(6,6,14,14,pen);canvas.drawLine(14,6,6,14,pen);
    }
    canvas.restore();
   }
   @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
  };
  v.setContentDescription(description);v.setTooltipText(description);v.setFocusable(true);
  v.setBackground(ripple(0x00000000,22));
  SliverPress.control(v,true,new View.OnClickListener(){public void onClick(View view){if(allowed())action.run();else close();}});
  return v;
 }
 public void show(String pkg,String label){
  if(!allowed())return;
  close();
  List<Notice> initial=current(host,pkg);
  if(initial.isEmpty()){if(onDismiss!=null)onDismiss.run();return;}
  this.pkg=pkg;this.label=label;
  final Dialog shown=new Dialog(host){
   @Override public void onBackPressed(){if(composing)requestCancelReply(false);else super.onBackPressed();}
  };
  dialog=shown;style.prepare(shown,true,true,false);
  shown.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){public void onDismiss(android.content.DialogInterface gone){
   if(dialog==shown){clearView();if(onDismiss!=null)onDismiss.run();}
  }});
  ReplyFrame panel=replyFrame=new ReplyFrame();
  style.frame(label+" notifications",panel);
  panel.normalTop=panel.getPaddingTop();panel.normalBottom=panel.getPaddingBottom();
  grip=style.grip(panel,new Runnable(){public void run(){close();}});
  LinearLayout bar=noticeBar=new LinearLayout(host);bar.setGravity(Gravity.CENTER_VERTICAL);
  android.widget.ImageView appIcon=new android.widget.ImageView(host);
  try{appIcon.setImageDrawable(host.getPackageManager().getApplicationIcon(pkg));}
  catch(android.content.pm.PackageManager.NameNotFoundException gone){}
  appIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(27),dp(27));ip.setMarginEnd(dp(10));
  bar.addView(appIcon,ip);
  TextView heading=style.title(label,21);
  heading.setSingleLine();heading.setEllipsize(TextUtils.TruncateAt.END);
  bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  bar.addView(icon(CLOSE,"Close "+label+" notifications",new Runnable(){public void run(){if(composing)requestCancelReply(true);else close();}}),new LinearLayout.LayoutParams(dp(44),dp(44)));
  panel.addView(bar,new LinearLayout.LayoutParams(-1,dp(46)));

  ScrollView scrolling=new ScrollView(host){
   @Override protected void onMeasure(int ws,int hs){
    int height=host.getResources().getConfiguration().screenHeightDp;
    int cap=composing?quoteLimit:dp(PopupSizing.body(height,128,false));
    int available=View.MeasureSpec.getMode(hs)==View.MeasureSpec.UNSPECIFIED?cap:Math.min(cap,View.MeasureSpec.getSize(hs));
    super.onMeasure(ws,View.MeasureSpec.makeMeasureSpec(available,View.MeasureSpec.AT_MOST));
   }
  };
  noticeScroll=scrolling;scrolling.setVerticalScrollBarEnabled(true);
  scrolling.setFillViewport(false);scrolling.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  body=new LinearLayout(host);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(0,dp(4),0,0);
  scrolling.addView(body,new ScrollView.LayoutParams(-1,-2));panel.addView(scrolling,new LinearLayout.LayoutParams(-1,-2));
  composerSlot=new LinearLayout(host);composerSlot.setOrientation(LinearLayout.VERTICAL);
  composerSlot.setVisibility(View.GONE);
  panel.addView(composerSlot,new LinearLayout.LayoutParams(-1,-2));
  visibleNoticeKeys.clear();arrivingNoticeKeys.clear();
  render(initial);
  style.present(shown,panel,true);
  panel.observe();panel.requestFocus();
 }
 private void arrive(View view,int offset,long duration){
  if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
  view.setAlpha(0f);view.setTranslationY(dp(offset));
  view.animate().alpha(1f).translationY(0f).setDuration(duration)
   .setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f)).start();
 }
 private void revealNoticeState(View view,int offset,long duration){
  if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
  view.animate().cancel();
  view.setAlpha(.76f);view.setTranslationY(dp(offset));
  view.animate().alpha(1f).translationY(0f).setDuration(duration)
   .setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();
 }
 private String noticeMotionKey(Notice notice,Conversation thread){
  return thread==null?expandKey(notice):thread.key;
 }
 private void clearView(){composing=false;opening=false;sending=false;replyDraft=null;replyFrame=null;noticeBar=null;replyChips=null;quoteMessage=null;dialog=null;body=null;noticeScroll=null;grip=null;expanded.clear();composerSlot=null;errorLine=null;rendered=null;pkg=null;label=null;}
 public void close(){
  Dialog previous=dialog;boolean animate=allowed();clearView();
  if(previous!=null){
   if(animate)previous.dismiss();else PopupStyle.dismissImmediately(previous);
   if(onDismiss!=null)onDismiss.run();
  }
 }
 public void refresh(){
  if(dialog==null||!dialog.isShowing())return;
  if(!allowed()){close();return;}
  List<Notice> notices=current(host,pkg);
  if(notices.isEmpty()){close();return;}
  if(!composing)render(notices);
 }
 private void render(List<Notice> notices){
  if(body==null)return;
  StringBuilder state=new StringBuilder();
  for(Notice row:notices){
   state.append(row.source.getKey()).append('|').append(row.preview.posted).append('|')
    .append(row.preview.sender).append('|').append(row.fullText).append('|')
    .append(row.source.getNotification().contentIntent).append('|').append(row.source.isClearable());
   Notification.Action[] actions=row.source.getNotification().actions;
   if(actions!=null)for(Notification.Action action:actions)if(action!=null)
    state.append('|').append(action.title).append('|').append(action.actionIntent);
   state.append('\n');
  }
  Map<String,Conversation> threads=conversations(notices);
  for(Conversation thread:threads.values()){
   state.append(thread.key).append(thread.title);
   for(List<NoticeThreads.Line<Notice>> source:thread.snapshots)for(NoticeThreads.Line<Notice> line:source)
    state.append('|').append(line.when).append('|').append(line.sender).append('|').append(line.text).append('\n');
  }
  if(threads.isEmpty())expanded.retainAll(Collections.singleton(expandKey(notices.get(0))));
  else expanded.retainAll(threads.keySet());
  String next=state.append(expanded).toString();
  if(next.equals(rendered))return;
  rendered=next;
  final ScrollView scrolling=noticeScroll;
  final int y=scrolling==null?0:scrolling.getScrollY();
  arrivingNoticeKeys.clear();
  java.util.Set<String> destinationKeys=threads.isEmpty()
   ?Collections.singleton(noticeMotionKey(notices.get(0),null)):threads.keySet();
  // Don't animate new content beneath someone's finger while reading further down.
  if(dialog!=null&&dialog.isShowing()&&y==0&&!visibleNoticeKeys.isEmpty()
    &&animatedNoticeKey==null&&!returningToNoticeList){
   for(String key:destinationKeys)if(!visibleNoticeKeys.contains(key)){arrivingNoticeKeys.add(key);break;}
  }
  visibleNoticeKeys.clear();visibleNoticeKeys.addAll(destinationKeys);
  composerSlot.removeAllViews();composerSlot.setVisibility(View.GONE);
  body.removeAllViews();errorLine=null;
  if(threads.isEmpty()){
   add(notices.get(0),null,false);
  }else{
   ArrayList<Conversation> rows=new ArrayList<>(threads.values());
   Map<String,Integer> sharing=new HashMap<>();
   for(Conversation thread:rows)for(List<NoticeThreads.Line<Notice>> source:thread.snapshots)if(!source.isEmpty()){
    String key=source.get(0).source.source.getKey();
    Integer count=sharing.get(key);sharing.put(key,count==null?1:count+1);
   }
   Collections.sort(rows,new Comparator<Conversation>(){public int compare(Conversation a,Conversation b){
    long x=a.latest.when>0?a.latest.when:a.latest.source.preview.posted;
    long y=b.latest.when>0?b.latest.when:b.latest.source.preview.posted;
    return Long.compare(y,x);
   }});
   for(Conversation thread:rows){
    if(body.getChildCount()>0){
     View rule=new View(host);rule.setBackgroundColor(SliverTheme.hairline(accent));
     body.addView(rule,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    add(thread.latest.source,thread,sharing.get(thread.latest.source.source.getKey())>1);
   }
  }
  if(returningToNoticeList)revealNoticeState(body,4,145);
  if(y>0&&scrolling!=null)scrolling.post(new Runnable(){public void run(){
   if(noticeScroll==scrolling)scrolling.scrollTo(0,y);
  }});
 }
 private void add(final Notice notice,final Conversation thread,final boolean shared){
  Notification n=notice.source.getNotification();
  final Preview p=thread==null?notice.preview:new Preview(thread.title,thread.latest.text,
   thread.latest.when>0?thread.latest.when:notice.preview.posted);
  String sender=thread!=null&&!thread.title.isEmpty()?thread.title:p.sender.equalsIgnoreCase(label)?"":p.sender;
  String summary=thread==null?notice.fullText:p.excerpt;
  final Runnable dismissRow=new Runnable(){public void run(){dismissNotice(notice,shared);}};
  SwipeNoticeRow item=new SwipeNoticeRow(notice,notice.source.isClearable()?dismissRow:null,shared);
  item.setOrientation(LinearLayout.VERTICAL);item.setPadding(0,dp(4),0,dp(7));
  body.addView(item,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout preview=new LinearLayout(host);preview.setOrientation(LinearLayout.VERTICAL);
  item.touchZone=preview;
  preview.setPadding(dp(10),dp(6),dp(10),dp(6));preview.setBackground(shape(tintSurface(2),14));item.addView(preview,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout meta=new LinearLayout(host);meta.setGravity(Gravity.CENTER_VERTICAL);
  TextView name=text(sender.isEmpty()?"Notification":sender,15,ink);name.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
  name.setSingleLine();name.setEllipsize(TextUtils.TruncateAt.END);
  meta.addView(name,new LinearLayout.LayoutParams(0,dp(25),1));
  final String key=noticeMotionKey(notice,thread);
  final boolean animateToggle=key.equals(animatedNoticeKey);
  if(arrivingNoticeKeys.contains(key))revealNoticeState(item,5,145);
  final int count=thread==null?1:thread.messages.size();
  final boolean open=expanded.contains(key)&&(count>1||!summary.isEmpty());
  final String recency=relative(p.posted);
  final TextView age=text(recency,11,dim);age.setPadding(dp(8),0,0,0);
  meta.addView(age,new LinearLayout.LayoutParams(-2,-2));
  preview.addView(meta,new LinearLayout.LayoutParams(-1,-2));
  preview.setMinimumHeight(dp(44));
  final View.OnClickListener toggle=new View.OnClickListener(){public void onClick(View v){
   if(!allowed()){close();return;}
   if(open)expanded.remove(key);else expanded.add(key);
   rendered=null;
   List<Notice> latest=current(host,pkg);
   if(latest.isEmpty())close();
   else{
    animatedNoticeKey=key;
    try{render(latest);}finally{animatedNoticeKey=null;}
   }
  }};
  if(count>1)setPreviewToggle(preview,age,toggle,count,open,recency);
  else{
   // Keep tap-to-open on the card even when a long excerpt can be expanded.
   preview.setFocusable(true);preview.setBackground(ripple(tintSurface(3),14));
   preview.setOnClickListener(SliverPress.guarded(new View.OnClickListener(){
    public void onClick(View v){openRow(notice);}
   }));
   preview.setAccessibilityDelegate(new View.AccessibilityDelegate(){
    @Override public void onInitializeAccessibilityNodeInfo(View hostView,android.view.accessibility.AccessibilityNodeInfo info){
     super.onInitializeAccessibilityNodeInfo(hostView,info);
     info.removeAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
     info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(
      android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK,"Open notification"));
    }
   });
   if(open)setSingleReadingBadge(age,toggle,true,recency);
  }
  if(!open&&!summary.isEmpty()){
   final TextView excerpt=text(summary,14,ink);excerpt.setLineSpacing(dp(2),1f);excerpt.setMaxLines(thread==null?5:2);
   excerpt.setEllipsize(TextUtils.TruncateAt.END);
   excerpt.setPadding(0,dp(3),0,dp(5));preview.addView(excerpt,new LinearLayout.LayoutParams(-1,-2));
   if(animateToggle)revealNoticeState(excerpt,-3,130);
   if(count==1)excerpt.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
    boolean enabled;
    public void onLayoutChange(View view,int l,int t,int r,int b,int oldL,int oldT,int oldR,int oldB){
     android.text.Layout layout=excerpt.getLayout();
     int lines=layout==null?0:layout.getLineCount();
     boolean clipped=lines>excerpt.getMaxLines()||(lines>0&&layout.getEllipsisCount(lines-1)>0);
     if(clipped==enabled)return;
     enabled=clipped;
     setSingleReadingBadge(age,clipped?toggle:null,false,recency);
    }
   });
  }
  if(open){
   LinearLayout messages=new LinearLayout(host);messages.setOrientation(LinearLayout.VERTICAL);
   item.addView(messages,new LinearLayout.LayoutParams(-1,-2));
   if(thread!=null)for(NoticeThreads.Line<Notice> line:thread.messages)addMessage(messages,line);
   else addMessage(messages,new NoticeThreads.Line<>(notice,"",summary,0));
   if(animateToggle)revealNoticeState(messages,5,155);
  }
  LinearLayout tray=new LinearLayout(host);tray.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
  LinearLayout actions=new LinearLayout(host);actions.setOrientation(LinearLayout.HORIZONTAL);actions.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
  java.util.HashSet<String> labels=new java.util.HashSet<>();
  labels.add("open");
  if(notice.source.isClearable())labels.add("dismiss");
  if(n.actions!=null)for(int pass=0;pass<2;pass++)for(int i=0;i<n.actions.length&&actions.getChildCount()<3;i++){
   final int index=i;Notification.Action action=n.actions[i];
   final boolean reply=replyInput(action)!=null&&notice.source.getPackageName().equals(action.actionIntent.getCreatorPackage());
   final boolean replyLink=action!=null&&action.actionIntent!=null&&!reply&&
    (action.getSemanticAction()==Notification.Action.SEMANTIC_ACTION_REPLY||"reply".equalsIgnoreCase(String.valueOf(action.title)));
   if((pass==0)!=(reply||replyLink)||!reply&&!replyLink&&!supported(action))continue;
   String titleText=plain(action.title,55);
   if(titleText.isEmpty()||!labels.add(titleText.toLowerCase(java.util.Locale.ROOT)))continue;
   LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-2,dp(42));ap.setMarginEnd(dp(5));
   Button button=chip(titleText,new Runnable(){public void run(){if(reply)compose(notice,index,p,shared);else if(replyLink)openReplyLink(notice,index);else sendCurrent(notice,index);}});
   if(reply||replyLink){button.setTextColor(actionInk());button.setBackground(ripple(accent,19));}
   actions.addView(button,ap);
  }
  HorizontalScrollView scrolling=new HorizontalScrollView(host);scrolling.setHorizontalScrollBarEnabled(false);
  // Right-align a short set; keep extra app actions reachable by scrolling.
  scrolling.setFillViewport(true);scrolling.setOverScrollMode(View.OVER_SCROLL_NEVER);scrolling.addView(actions);
  tray.addView(scrolling,new LinearLayout.LayoutParams(0,dp(44),1));
  if(count>1)tray.addView(icon(OPEN,"Open notification",new Runnable(){public void run(){openRow(notice);}}),new LinearLayout.LayoutParams(dp(40),dp(44)));
  if(notice.source.isClearable())tray.addView(icon(DISMISS,shared?"Dismiss shared chat notification":"Dismiss notification",dismissRow),new LinearLayout.LayoutParams(dp(40),dp(44)));
  if(actions.getChildCount()>0||tray.getChildCount()>1){
   LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(44));rp.topMargin=dp(4);item.addView(tray,rp);
   if(animateToggle)revealNoticeState(tray,3,145);
  }
 }
 private void dismissNotice(final Notice notice,boolean shared){
  if(!allowed()||composing||!notice.source.isClearable())return;
  final Runnable dismiss=new Runnable(){public void run(){
   dismissCurrent(notice);
  }};
  if(shared)SliverPanel.show(host,"Dismiss shared notification?",
   "The app bundled messages from several people into this notification.",false,
   new SliverPanel.Action("Cancel",false,null),SliverPanel.Action.destructive("Dismiss",dismiss));
  else dismiss.run();
 }
 private boolean dismissCurrent(Notice notice){
  if(!allowed()||composing)return false;
  if(!LabNotifications.dismiss(host,notice.source)){reportError("This notification changed or couldn’t be dismissed.");return false;}
  SliverPress.confirmed(body);return true;
 }
 private final class SwipeNoticeRow extends LinearLayout {
  private final Notice subject;
  private final Runnable dismiss;
  private final boolean confirm;
  private final int slop;
  private float startX,startY;
  private boolean tracking,dragging,committing;
  View touchZone;
  SwipeNoticeRow(Notice subject,Runnable dismiss,boolean shared){
   super(host);this.subject=subject;this.dismiss=dismiss;confirm=shared;
   slop=android.view.ViewConfiguration.get(host).getScaledTouchSlop();
  }
  private void begin(android.view.MotionEvent event){
   if(committing)return;
   settle(false);startX=event.getRawX();startY=event.getRawY();
   tracking=dismiss!=null&&!composing&&touchZone!=null&&event.getY()>=touchZone.getTop()&&event.getY()<touchZone.getBottom();
  }
  private boolean move(android.view.MotionEvent event){
   if(!tracking)return false;
   float x=event.getRawX()-startX,y=event.getRawY()-startY;
   if(!dragging){
    int intent=NoticeSwipePolicy.intent(x,y,slop);
    if(intent==NoticeSwipePolicy.SCROLL){tracking=false;return false;}
    if(intent!=NoticeSwipePolicy.SWIPE)return false;
    dragging=true;
    if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
   }
   if(android.animation.ValueAnimator.areAnimatorsEnabled()){
    for(int i=0;i<getChildCount();i++){
     View child=getChildAt(i);
     child.setTranslationX(x*.72f);
     child.setAlpha(Math.max(.56f,1f-Math.abs(x)/Math.max(1,getWidth())*.54f));
    }
   }
   return true;
  }
  private void settle(boolean animated){
   boolean held=dragging;tracking=false;dragging=false;
   if(held&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
   for(int i=0;i<getChildCount();i++){
    View child=getChildAt(i);child.animate().cancel();
    if(animated&&held&&android.animation.ValueAnimator.areAnimatorsEnabled())
     child.animate().translationX(0).alpha(1f).setDuration(148).setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f)).start();
    else{child.setTranslationX(0);child.setAlpha(1f);}
   }
  }
  private void commit(float direction){
   if(!isAttachedToWindow()||!allowed()||composing||dismiss==null){settle(true);return;}
   if(confirm||!android.animation.ValueAnimator.areAnimatorsEnabled()){
    settle(confirm);dismiss.run();return;
   }
   // Commit while the gesture's row is attached. A notification or cover
   // redraw can detach this row before any animation callback runs.
   if(!dismissCurrent(subject)){settle(true);return;}
   committing=true;dragging=false;tracking=false;
   if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
   animate().cancel();
   animate().translationX(Math.copySign(getWidth()*.64f,direction)).alpha(0f).setDuration(105)
    .setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f)).start();
  }
  @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
   return committing||super.dispatchTouchEvent(event);
  }
  @Override public boolean onInterceptTouchEvent(android.view.MotionEvent event){
   switch(event.getActionMasked()){
    case android.view.MotionEvent.ACTION_DOWN:begin(event);return false;
    case android.view.MotionEvent.ACTION_MOVE:return move(event);
    case android.view.MotionEvent.ACTION_POINTER_DOWN:
    case android.view.MotionEvent.ACTION_CANCEL:
    case android.view.MotionEvent.ACTION_UP:settle(true);return false;
    default:return false;
   }
  }
  @Override public boolean onTouchEvent(android.view.MotionEvent event){
   switch(event.getActionMasked()){
    case android.view.MotionEvent.ACTION_DOWN:return tracking;
    case android.view.MotionEvent.ACTION_MOVE:move(event);return tracking||dragging;
    case android.view.MotionEvent.ACTION_UP:
     float dx=event.getRawX()-startX,dy=Math.abs(event.getRawY()-startY);
     if(tracking&&dragging&&NoticeSwipePolicy.dismiss(dx,dy,getWidth(),dp(52)))commit(dx);
     else settle(true);
     return true;
    case android.view.MotionEvent.ACTION_POINTER_DOWN:
    case android.view.MotionEvent.ACTION_CANCEL:settle(true);return true;
    default:return true;
   }
  }
 }
 private void setSingleReadingBadge(TextView badge,View.OnClickListener tap,boolean open,String recency){
  boolean visible=tap!=null;
  badge.setText(visible?(open?"Less  ⌃":"Read more  ⌄"):recency);
  badge.setTextColor(visible?accent:dim);
  badge.setMinimumHeight(visible?dp(44):0);
  badge.setGravity(Gravity.CENTER_VERTICAL);
  badge.setPadding(dp(8),0,visible?dp(8):0,0);
  badge.setBackground(visible?ripple(tintSurface(3),12):null);
  badge.setOnClickListener(visible?SliverPress.guarded(tap):null);
  badge.setClickable(visible);badge.setFocusable(visible);
  badge.setContentDescription(visible?(open?"Show less":"Read full notification"):null);
 }
 private void setPreviewToggle(LinearLayout preview,TextView badge,View.OnClickListener tap,int count,boolean open,String recency){
  preview.setFocusable(true);preview.setBackground(ripple(tintSurface(3),14));preview.setOnClickListener(tap);
  badge.setText(count>1?count+" messages  "+(open?"⌃":"⌄"):(open?"Less  ⌃":"Read more  ⌄"));
  badge.setTextColor(accent);badge.setPadding(dp(8),dp(4),dp(8),dp(4));
  badge.setBackground(shape(tintSurface(3),12));
  preview.setAccessibilityPaneTitle(open?"Expanded message":"Expand message");
 }
 private void addMessage(LinearLayout holder,final NoticeThreads.Line<Notice> line){
  LinearLayout card=new LinearLayout(host);card.setOrientation(LinearLayout.VERTICAL);
  card.setPadding(dp(10),dp(7),dp(10),dp(8));card.setMinimumHeight(dp(44));
  card.setBackground(ripple(tintSurface(5),12));card.setFocusable(true);
  LinearLayout.LayoutParams bounds=new LinearLayout.LayoutParams(-1,-2);bounds.topMargin=dp(5);
  holder.addView(card,bounds);
  String sub=line.sender;
  if(line.when>0)sub+=(sub.isEmpty()?"":" · ")+relative(line.when);
  if(!sub.isEmpty()){
   TextView by=text(sub,11,dim);by.setPadding(0,0,0,dp(3));card.addView(by);
  }
  TextView message=text(line.text,14,ink);message.setSingleLine(false);message.setMaxLines(Integer.MAX_VALUE);message.setEllipsize(null);message.setLineSpacing(dp(2),1f);card.addView(message);
  card.setOnClickListener(SliverPress.guarded(new View.OnClickListener(){public void onClick(View v){openRow(line.source);}}));
 }
 private void openRow(Notice notice){
  if(!allowed()||opening)return;
  StatusBarNotification latest=LabNotifications.fresh(host,notice.source);
  if(latest==null||!included(latest)){refresh();reportError("This notification changed. Tap the updated message.");return;}
  PendingIntent live=latest.getNotification().contentIntent,original=notice.source.getNotification().contentIntent;
  if(live!=null&&live.equals(original))openNotification(live,latest.getPackageName());
  else if(live==null&&original==null){
   Display display=currentDisplay();
   if(display!=null&&display.isValid())openAppOnCover(latest.getPackageName(),display);
   else reportError("Can’t tell which display to open this on.");
  }else{refresh();reportError("This notification changed. Tap the updated message.");}
 }
 private RemoteInput replyInput(Notification.Action action){
  if(action==null||action.actionIntent==null||action.getRemoteInputs()==null||
    (android.os.Build.VERSION.SDK_INT>=31&&action.actionIntent.isImmutable()))return null;
  for(RemoteInput input:action.getRemoteInputs())if(input!=null&&input.getAllowFreeFormInput())return input;
  return null;
 }
 private void compose(final Notice notice,final int index,Preview quote,final boolean shared){
  if(!allowed()||body==null)return;
  final Notification.Action shown=notice.source.getNotification().actions[index];
  final RemoteInput input=replyInput(shown);
  if(input==null||!notice.source.getPackageName().equals(shown.actionIntent.getCreatorPackage())){
   openReplyLink(notice,index);return;
  }
  Notification.Action current=matchingAction(notice,index);
  if(current==null||replyInput(current)==null){reportError("This notification changed. Reopen it to reply.");return;}
  if(replyFrame!=null)replyFrame.remember();
  Window replyWindow=dialog==null?null:dialog.getWindow();
  if(replyWindow!=null){
   style.anchor(replyWindow,false);
   replyWindow.clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
   replyWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  }
  returnScroll=noticeScroll==null?0:noticeScroll.getScrollY();
  if(grip!=null)grip.setVisibility(View.GONE);
  if(dialog!=null)dialog.setCanceledOnTouchOutside(false);
  composing=true;body.removeAllViews();errorLine=null;composerSlot.removeAllViews();composerSlot.setVisibility(View.VISIBLE);
  addReplyQuote(quote);
  LinearLayout replyHeading=new LinearLayout(host);replyChips=replyHeading;replyHeading.setGravity(Gravity.CENTER_VERTICAL);
  HorizontalScrollView presets=new HorizontalScrollView(host);
  presets.setHorizontalScrollBarEnabled(false);presets.setOverScrollMode(View.OVER_SCROLL_NEVER);
  LinearLayout choices=new LinearLayout(host);choices.setGravity(Gravity.CENTER_VERTICAL);
  presets.addView(choices,new HorizontalScrollView.LayoutParams(-2,-1));
  replyHeading.addView(presets,new LinearLayout.LayoutParams(0,dp(44),1));
  replyHeading.addView(style.button("Cancel",false,new Runnable(){public void run(){requestCancelReply(false);}}),
    new LinearLayout.LayoutParams(-2,-2));
  LinearLayout.LayoutParams presetsSpace=new LinearLayout.LayoutParams(-1,dp(ReplyFit.CHIPS));
  presetsSpace.topMargin=dp(ReplyFit.CHIPS_GAP);
  composerSlot.addView(replyHeading,presetsSpace);
  final android.widget.EditText reply=new android.widget.EditText(host);replyDraft=reply;
  reply.setSaveEnabled(false);reply.setFocusableInTouchMode(true);reply.setTextColor(ink);reply.setHintTextColor(dim);reply.setHint("Reply…");
  reply.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  reply.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  reply.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
  reply.setMinLines(1);reply.setMaxLines(2);
  reply.setTextSize(14);reply.setPadding(dp(12),dp(8),dp(12),dp(8));
  GradientDrawable field=shape(tintSurface(7),14);field.setStroke(dp(1),SliverTheme.hairline(accent));reply.setBackground(field);
  LinearLayout buttons=new LinearLayout(host);buttons.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout.LayoutParams footer=new LinearLayout.LayoutParams(-1,dp(ReplyFit.FOOTER));footer.topMargin=dp(ReplyFit.FOOTER_GAP);
  composerSlot.addView(buttons,footer);
  LinearLayout.LayoutParams inputRow=new LinearLayout.LayoutParams(0,-1,1);inputRow.setMarginEnd(dp(6));
  buttons.addView(reply,inputRow);
  final Button sendButton=chip("Send",new Runnable(){public void run(){
   String text=reply.getText().toString().trim();if(sending||text.isEmpty()||!allowed())return;
   StatusBarNotification live=LabNotifications.fresh(host,notice.source);
   Notification.Action[] actions=live==null?null:live.getNotification().actions;
   Notification.Action action=actions!=null&&actions.length>index?actions[index]:null;
   RemoteInput actual=replyInput(action);
   if(actual==null||!action.actionIntent.equals(shown.actionIntent)||!actual.getResultKey().equals(input.getResultKey())){
    reportError("This notification changed or is no longer available.");return;
   }
   sending=true;
   try{
    Intent fill=new Intent();Bundle result=new Bundle();result.putCharSequence(actual.getResultKey(),text);
    RemoteInput.addResultsToIntent(new RemoteInput[]{actual},fill,result);
    RemoteInput.setResultsSource(fill,RemoteInput.SOURCE_FREE_FORM_INPUT);
    if(action.actionIntent.isActivity()){
     Display display=currentDisplay();
     if(display==null||!display.isValid()){reportError("Can’t tell which display to open the reply on.");return;}
     action.actionIntent.send(host,0,fill,null,null,null,sameDisplay(display).toBundle());
    }else action.actionIntent.send(host,0,fill);
    // Don't clear a bundled notification that is also used by another conversation.
    if(!shared)LabNotifications.acknowledge(live);
    else LabNotifications.reconcile();
    SliverPress.confirmed(reply);close();
   }catch(PendingIntent.CanceledException|RuntimeException fail){reportError("Couldn’t send this reply.");}
   finally{sending=false;}
  }});
  sendButton.setTextColor(actionInk());sendButton.setBackground(ripple(accent,14));
  sendButton.setEnabled(false);sendButton.setAlpha(.45f);
  reply.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){
    boolean has=s.toString().trim().length()>0;
    if(sendButton.isEnabled()==has)return;
    sendButton.setEnabled(has);
    if(android.animation.ValueAnimator.areAnimatorsEnabled())
     sendButton.animate().alpha(has?1f:.45f).setDuration(120).start();
    else{sendButton.animate().cancel();sendButton.setAlpha(has?1f:.45f);}
   }
   public void afterTextChanged(android.text.Editable s){}
  });
  buttons.addView(sendButton,new LinearLayout.LayoutParams(dp(62),-1));
  for(final String phrase:new String[]{"On my way","Thanks!","Sounds good","I’ll reply later"}){
   Button choice=chip(phrase,new Runnable(){public void run(){
    if(!composing||replyDraft!=reply||!allowed())return;
    if(reply.length()==0){reply.setText(phrase);reply.setSelection(reply.length());}
    else {
     int cursor=reply.getSelectionEnd();if(cursor<0)cursor=reply.length();
     String prefix=cursor>0&&!Character.isWhitespace(reply.getText().charAt(cursor-1))?" ":"";
     String suffix=cursor<reply.length()&&!Character.isWhitespace(reply.getText().charAt(cursor))?" ":"";
     int oldLength=reply.length();
     reply.getText().insert(cursor,prefix+phrase+suffix);
     reply.setSelection(Math.min(reply.length(),cursor+reply.length()-oldLength));
    }
    showReplyKeyboard(reply);
   }});
   choice.setContentDescription("Insert quick reply: "+phrase);
   LinearLayout.LayoutParams chipSize=new LinearLayout.LayoutParams(-2,dp(44));chipSize.setMarginEnd(dp(5));
   choices.addView(choice,chipSize);
  }
  revealNoticeState(body,-4,155);
  revealNoticeState(composerSlot,5,165);reply.requestFocus();
  reply.post(new Runnable(){public void run(){showReplyKeyboard(reply);}});
  reply.postDelayed(new Runnable(){public void run(){
   if(!reply.hasWindowFocus())return;
   android.view.WindowInsets now=reply.getRootWindowInsets();
   if(android.os.Build.VERSION.SDK_INT<30||now==null||!now.isVisible(android.view.WindowInsets.Type.ime()))showReplyKeyboard(reply);
  }},180);
 }
 private void requestCancelReply(final boolean closeAfter){
  if(!composing){if(closeAfter)close();return;}
  final Runnable discard=new Runnable(){public void run(){if(closeAfter)close();else cancelReply();}};
  if(replyDraft!=null&&!replyDraft.getText().toString().trim().isEmpty()&&allowed())
   SliverPanel.show(host,"Discard reply?","Your reply hasn’t been sent.",false,
    new SliverPanel.Action("Keep writing",true,new Runnable(){public void run(){
     final android.widget.EditText kept=replyDraft;
     if(kept!=null)kept.postDelayed(new Runnable(){public void run(){showReplyKeyboard(kept);}},140);
    }}),SliverPanel.Action.destructive("Discard",discard));
  else discard.run();
 }
 private void cancelReply(){
  if(!composing||dialog==null)return;
  View focus=dialog.getCurrentFocus();
  android.view.inputmethod.InputMethodManager ime=host.getSystemService(android.view.inputmethod.InputMethodManager.class);
  if(focus!=null&&ime!=null)ime.hideSoftInputFromWindow(focus.getWindowToken(),0);
  composing=false;replyDraft=null;rendered=null;dialog.setCanceledOnTouchOutside(true);
  Window window=dialog.getWindow();
  if(window!=null){style.anchor(window,true);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);}
  if(grip!=null)grip.setVisibility(View.VISIBLE);
  final ScrollView scroll=noticeScroll;
  final int y=returnScroll;
  if(scroll!=null)scroll.scrollTo(0,0);
  returningToNoticeList=true;
  try{refresh();}finally{returningToNoticeList=false;}
  if(scroll!=null&&y>0)scroll.post(new Runnable(){public void run(){if(noticeScroll==scroll)scroll.scrollTo(0,y);}});
 }
 private void showReplyKeyboard(android.widget.EditText reply){
  if(!composing||!allowed()||!reply.isShown()||!reply.isAttachedToWindow())return;
  reply.requestFocus();
  if(android.os.Build.VERSION.SDK_INT>=30&&reply.getWindowInsetsController()!=null)
   reply.getWindowInsetsController().show(android.view.WindowInsets.Type.ime());
  android.view.inputmethod.InputMethodManager ime=host.getSystemService(android.view.inputmethod.InputMethodManager.class);
  if(ime!=null)ime.showSoftInput(reply,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
 }
 private Notification.Action matchingAction(Notice notice,int index){
  StatusBarNotification latest=LabNotifications.fresh(host,notice.source);
  Notification.Action[] old=notice.source.getNotification().actions,now=latest==null?null:latest.getNotification().actions;
  if(index<0||old==null||now==null||index>=old.length||index>=now.length||old[index]==null||now[index]==null)return null;
  if(now[index].actionIntent==null||!now[index].actionIntent.equals(old[index].actionIntent)||
     !TextUtils.equals(now[index].title,old[index].title))return null;
  return now[index];
 }
 private void openReplyLink(Notice notice,int index){
  Notification.Action current=matchingAction(notice,index);
  if(current==null){reportError("This notification changed. Reopen it to reply.");return;}
  openNotification(current.actionIntent,notice.source.getPackageName());
 }
 private void addReplyQuote(Preview preview){
  LinearLayout quote=new LinearLayout(host);quote.setOrientation(LinearLayout.HORIZONTAL);
  quote.setBackground(shape(tintSurface(4),12));quote.setPadding(dp(8),dp(5),dp(10),dp(5));
  View rule=new View(host);rule.setBackground(shape(accent,2));
  quote.addView(rule,new LinearLayout.LayoutParams(dp(2),-1));
  LinearLayout copy=new LinearLayout(host);copy.setOrientation(LinearLayout.VERTICAL);copy.setPadding(dp(8),0,0,0);
  String sender=TextUtils.isEmpty(preview.sender)?label:preview.sender;
  TextView heading=text(sender==null?"Original message":sender,11,accent);
  heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);heading.setSingleLine();heading.setEllipsize(TextUtils.TruncateAt.END);
  copy.addView(heading,new LinearLayout.LayoutParams(-1,-2));
  TextView message=quoteMessage=text(preview.excerpt.isEmpty()?"No preview supplied by this app":preview.excerpt,13,ink);
  message.setMaxLines(3);message.setEllipsize(TextUtils.TruncateAt.END);
  copy.addView(message,new LinearLayout.LayoutParams(-1,-2));
  quote.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
  body.addView(quote,new LinearLayout.LayoutParams(-1,-2));
 }
 private boolean supported(Notification.Action action){
  return action!=null&&action.actionIntent!=null&&action.getRemoteInputs()==null&&action.getDataOnlyRemoteInputs()==null;
 }
 private void sendCurrent(Notice notice,int index){
  if(!allowed())return;
  StatusBarNotification latest=LabNotifications.fresh(host,notice.source);
  if(latest==null){reportError("This notification changed or is no longer available.");return;}
  Notification shown=notice.source.getNotification(),current=latest.getNotification();
  if(index<0){
   PendingIntent open=current.contentIntent;
   if(open!=null&&open.equals(shown.contentIntent))openNotification(open,latest.getPackageName());
   else reportError("This notification changed or is no longer available.");
   return;
  }
  if(shown.actions==null||index>=shown.actions.length||!supported(shown.actions[index])){
   reportError("This action is no longer available.");return;
  }
  Notification.Action original=shown.actions[index];
  if(current.actions!=null)for(Notification.Action next:current.actions){
   if(supported(next)&&next.actionIntent.equals(original.actionIntent)
      &&TextUtils.equals(next.title,original.title)&&next.getSemanticAction()==original.getSemanticAction()
      &&latest.getPackageName().equals(next.actionIntent.getCreatorPackage())){
    sendAction(next.actionIntent,plain(next.title,35));return;
   }
  }
  reportError("This action changed. Reopen the notification and try again.");
 }
 private Display currentDisplay(){
  if(android.os.Build.VERSION.SDK_INT>=30){
   Display d=host.getDisplay();if(d!=null)return d;
  }
  return host.getWindowManager().getDefaultDisplay();
 }
 private ActivityOptions sameDisplay(Display display){
  ActivityOptions opts=ActivityOptions.makeBasic();opts.setLaunchDisplayId(display.getDisplayId());
  if(android.os.Build.VERSION.SDK_INT>=34)
   opts.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
  return opts;
 }
 private void openNotification(PendingIntent target,final String packageName){
  if(opening||!allowed())return;
  final Display display=currentDisplay();
  if(display==null||!display.isValid()){reportError("Can’t tell which display to open this on.");return;}
  final Dialog current=dialog;
  if(target.isActivity()&&packageName.equals(target.getCreatorPackage())){
   opening=true;
   try{
    target.send(host,0,null,null,null,null,sameDisplay(display).toBundle());
    Window window=current==null?null:current.getWindow();
    View decor=window==null?null:window.getDecorView();
    if(decor!=null){
     // One UI sometimes accepts the PendingIntent without opening anything.
     // Only retry if this exact sheet is still visible and focused.
     decor.postDelayed(new Runnable(){public void run(){
      opening=false;
      if(dialog==current&&current.isShowing()&&decor.hasWindowFocus()&&allowed())
       openAppOnCover(packageName,display);
     }},550);
     return;
    }
   }catch(PendingIntent.CanceledException|RuntimeException blocked){}
   opening=false;
  }
  openAppOnCover(packageName,display);
 }
 private void openAppOnCover(String pkg,Display display){
  if(!allowed())return;
  if(launchAppOnCover(pkg,display))close();
  else reportError("This app can’t open on the cover. Unfold to open it.");
 }
 private boolean launchAppOnCover(String pkg,Display display){
  try{
   Intent app=host.getPackageManager().getLaunchIntentForPackage(pkg);
   ActivityManager manager=host.getSystemService(ActivityManager.class);
   if(app!=null&&(display.getDisplayId()==Display.DEFAULT_DISPLAY||
      (manager!=null&&manager.isActivityStartAllowedOnDisplay(host,display.getDisplayId(),app)))){
    host.startActivity(app,sameDisplay(display).toBundle());return true;
   }
  }catch(RuntimeException blocked){}
  return false;
 }
 private void reportError(String message){
  if(body!=null&&allowed()){
   if(errorLine==null){
    errorLine=text("",13,accent);errorLine.setPadding(0,dp(4),0,dp(6));
    errorLine.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    if(composing){
     errorLine.setMaxLines(1);errorLine.setEllipsize(TextUtils.TruncateAt.END);
     composerSlot.addView(errorLine,0,new LinearLayout.LayoutParams(-1,dp(30)));
    }else body.addView(errorLine,0);
   }
   errorLine.setText(message);
  }
 }
 private void sendAction(PendingIntent target,String action){
  if(!allowed()||opening)return;
  opening=true;
  // A reaction or mark-as-read belongs to the app's exact action token, not its open intent.
  // Do not put display/activity options on a service or broadcast.
  try{
   if(target.isActivity()){
    Display display=currentDisplay();
    if(display==null||!display.isValid()){
     reportError("Can’t run “"+action+"” on this display.");return;
    }
    target.send(host,0,null,null,null,null,sameDisplay(display).toBundle());
   }else{
    target.send();
   }
   close();
  }catch(PendingIntent.CanceledException expired){
   reportError("“"+action+"” is no longer available. Try it on a fresh notification.");
  }catch(RuntimeException blocked){
   android.util.Log.w("SliverNotice","Notification action failed: "+blocked.getClass().getSimpleName());
   reportError("Android blocked “"+action+"” here. Try it in the notification shade.");
  }finally{opening=false;}
 }
}
