package me.arc.sliver;

import me.arc.sliver.favorites.CoverAllowlist;
import me.arc.sliver.notifications.NowNoticeTarget;
import me.arc.sliver.nowbar.GrabGlance;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import java.util.Locale;
import java.util.regex.Pattern;

/** Structured public progress or a narrow ongoing legacy status. No private extras or notification body. */
public final class SliverLiveActivity {
 // Public Notification.FLAG_PROMOTED_ONGOING (API 36); Sliver also compiles against API 35.
 private static final int PROMOTED=0x00040000;
 private static final Pattern ROUTE=Pattern.compile("\\b(?:navigation|navigating|route guidance|directions in progress)\\b");
 private static final Pattern ORDER=Pattern.compile("\\b(?:delivery in progress|(?:order|driver|rider) (?:is )?on (?:the|its|their) way|out for delivery|preparing (?:your|the) order|order (?:is )?being delivered)\\b");
 private static final Pattern RIDE=Pattern.compile("\\b(?:ride|trip) (?:is )?in progress\\b|\\b(?:driver|rider) (?:is )?arriving\\b|\\b(?:arriving|heading) (?:at|to) (?:your )?pick[ -]?up\\b");
 private static final Pattern ENDED=Pattern.compile("\\b(?:delivered|completed|canceled|cancelled|arrived at (?:your )?destination|trip ended|ride ended|order failed)\\b");
 private SliverLiveActivity(){}
 static final class Item {
  final String key,label,packageName,detail;
  final int percent,rank;
  final long posted;
  final PendingIntent openIntent;
  final NowNoticeTarget notice;
  Item(String k,String l,String pkg,int p,int r,long t,PendingIntent i){this(k,l,pkg,p,r,t,i,"");}
  Item(String k,String l,String pkg,int p,int r,long t,PendingIntent i,String d){this(k,l,pkg,p,r,t,i,d,null);}
  Item(String k,String l,String pkg,int p,int r,long t,PendingIntent i,String d,NowNoticeTarget notice){
   key=k;label=l;packageName=pkg;percent=p;rank=r;posted=t;openIntent=i;detail=d;this.notice=notice;
  }
 }
 static boolean allowed(Context c,String pkg){
  SharedPreferences prefs=c.getSharedPreferences("sliver",Context.MODE_PRIVATE);
  return CoverAllowlist.allows(prefs.getBoolean(CoverAllowlist.ENABLED,false),
     prefs.getStringSet(CoverAllowlist.PACKAGES,java.util.Collections.<String>emptySet()),pkg);
 }
 static Item pick(Context c,StatusBarNotification[] active){
  java.util.List<Item> items=ranked(c,active);return items.isEmpty()?null:items.get(0);
 }
 static java.util.List<Item> ranked(Context c,StatusBarNotification[] active){
  java.util.ArrayList<Item> out=new java.util.ArrayList<>();
  if(active==null)return out;
  for(StatusBarNotification sbn:active){
   try{
    Item item=candidate(sbn);if(item!=null&&allowed(c,item.packageName))out.add(item);
   }catch(RuntimeException malformed){}
  }
  if(allowed(c,GrabGlance.PACKAGE))addGrabFallback(out,active);
  out.sort(new java.util.Comparator<Item>(){public int compare(Item a,Item b){
   int ra="Navigation in progress".equals(a.label)?8:a.rank;
   int rb="Navigation in progress".equals(b.label)?8:b.rank;
   return ra==rb?Long.compare(b.posted,a.posted):Integer.compare(rb,ra);
  }});
  return new java.util.ArrayList<>(out.subList(0,Math.min(4,out.size())));
 }
 static String diagnoseGrab(Context context){
  if(!LabNotifications.unlocked(context))return "Unlock your Flip before running the check.";
  if(!LabNotifications.granted(context))return "Sliver’s Notification Access is off.";
  if(!LabNotifications.diagnosticsConnected())return "Android hasn’t connected Sliver’s notification listener yet. Try again in a few seconds.";
  StatusBarNotification[] active=LabNotifications.snapshot(context);
  int total=0,ongoing=0,promoted=0,progress=0,eta=0,custom=0,shortText=0,eligible=0;
  long now=System.currentTimeMillis();
  for(StatusBarNotification s:active)try{
   if(s==null||!GrabGlance.PACKAGE.equals(s.getPackageName())||
      !android.os.Process.myUserHandle().equals(s.getUser()))continue;
   Notification n=s.getNotification();
   if(n==null||n.visibility==Notification.VISIBILITY_SECRET||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)continue;
   total++;
   if(s.isOngoing())ongoing++;
   if(Build.VERSION.SDK_INT>=36&&(n.flags&PROMOTED)!=0)promoted++;
   Bundle x=n.extras;
   String template=x==null?"":x.getString(Notification.EXTRA_TEMPLATE,"");
   if(x!=null&&(x.getInt(Notification.EXTRA_PROGRESS_MAX,0)>0||x.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE,false)||
     "android.app.Notification$ProgressStyle".equals(template)))progress++;
   if(n.contentView!=null||n.bigContentView!=null||n.headsUpContentView!=null)custom++;
   if(x!=null&&x.getCharSequence("android.shortCriticalText")!=null)shortText++;
   if(grab(s,now)&&(!arrival(s).isEmpty()||!GrabGlance.eta(publicTitle(s)).isEmpty()))eta++;
  }catch(RuntimeException malformed){}
  for(Item item:ranked(context,active))if(GrabGlance.PACKAGE.equals(item.packageName))eligible++;
  return "Live updates setting: "+(SmartGlance.prefs(context).getBoolean(SmartGlance.LIVE,false)?"On":"Off")+
   "\nGrab allowed on cover: "+(allowed(context,GrabGlance.PACKAGE)?"Yes":"No")+
   "\nGrab entries received: "+total+"\nOngoing entries: "+ongoing+"\nAndroid Live Updates: "+promoted+
   "\nStandard progress: "+progress+"\nReadable ETA matches: "+eta+"\nShort live text present: "+shortText+
   "\nCustom layouts received: "+custom+"\nGrab cards eligible for Glance: "+eligible+
   "\n\nThis check runs only when opened. It shows counts, not notification text, and saves or sends nothing.";
 }
 private static boolean grab(StatusBarNotification s,long now){
  if(s==null||!GrabGlance.PACKAGE.equals(s.getPackageName())||!android.os.Process.myUserHandle().equals(s.getUser())
     ||!GrabGlance.fresh(s.getPostTime(),now))return false;
  Notification n=s.getNotification();
  return n!=null&&n.visibility!=Notification.VISIBILITY_SECRET&&(n.flags&Notification.FLAG_GROUP_SUMMARY)==0
    &&!Notification.CATEGORY_PROMO.equals(n.category)&&!Notification.CATEGORY_EMAIL.equals(n.category)
    &&!Notification.CATEGORY_MESSAGE.equals(n.category)&&!Notification.CATEGORY_TRANSPORT.equals(n.category)
    &&!Notification.CATEGORY_CALL.equals(n.category)&&!"recommendation".equals(n.category);
 }
 private static CharSequence publicTitle(StatusBarNotification s){
  Bundle x=s.getNotification().extras;
  return x==null?null:x.getCharSequence(Notification.EXTRA_TITLE);
 }
 private static String arrival(StatusBarNotification s){
  Bundle x=s.getNotification().extras;
  if(x==null)return "";
  CharSequence title=publicTitle(s);
  String by=GrabGlance.arrival(title);
  if(!by.isEmpty())return by;
  for(String k:new String[]{Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT,Notification.EXTRA_SUB_TEXT}){
   CharSequence value=x.getCharSequence(k);
   by=GrabGlance.arrival(value);
   if(by.isEmpty())by=GrabGlance.splitArrival(title,value);
   if(!by.isEmpty())return by;
  }
  CharSequence[] lines=x.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
  if(lines!=null)for(int i=0;i<Math.min(lines.length,6);i++){
   by=GrabGlance.arrival(lines[i]);
   if(by.isEmpty()&&i+1<lines.length)by=GrabGlance.splitArrival(lines[i],lines[i+1]);
   if(!by.isEmpty())return by;
  }
  return "";
 }
 private static PendingIntent ownActivity(StatusBarNotification s){
  PendingIntent i=s.getNotification().contentIntent;
  return i!=null&&i.isActivity()&&s.getPackageName().equals(i.getCreatorPackage())?i:null;
 }
 private static void addGrabFallback(java.util.ArrayList<Item> cards,StatusBarNotification[] active){
  long now=System.currentTimeMillis(),finished=0;
  StatusBarNotification stage=null,eta=null,by=null;
  String stageText="",etaText="",byText="";
  for(StatusBarNotification s:active)try{
   if(!grab(s,now))continue;
   CharSequence title=publicTitle(s);
   if(GrabGlance.ended(title)){finished=Math.max(finished,s.getPostTime());continue;}
   String named=arrival(s);
   if(!named.isEmpty()&&(by==null||s.getPostTime()>by.getPostTime())){by=s;byText=named;}
   String status=GrabGlance.status(title);
   if(!status.isEmpty()&&(stage==null||s.getPostTime()>stage.getPostTime())){stage=s;stageText=status;}
  }catch(RuntimeException malformed){}
  if(stage!=null&&stage.getPostTime()<=finished)stage=null;
  if(by!=null&&by.getPostTime()<=finished)by=null;
  if(stage==null&&by==null)return;
  for(StatusBarNotification s:active)try{
   if(stage==null||!grab(s,now)||s.getPostTime()<=finished||!GrabGlance.paired(s.getPostTime(),stage.getPostTime()))continue;
   String window=GrabGlance.eta(publicTitle(s));
   if(!window.isEmpty()&&(eta==null||s.getPostTime()>eta.getPostTime())){eta=s;etaText=window;}
  }catch(RuntimeException malformed){}
  if(by!=null&&(eta==null||by.getPostTime()>=eta.getPostTime())){eta=by;etaText=byText;}
  StatusBarNotification evidence=stage==null?eta:eta!=null&&eta.getPostTime()>stage.getPostTime()?eta:stage;
  String detail=eta==null?stageText:etaText;
  for(int j=0;j<cards.size();j++){
   Item card=cards.get(j);
   if(!GrabGlance.PACKAGE.equals(card.packageName)||card.posted<=finished||
       !GrabGlance.paired(card.posted,evidence.getPostTime())||
       (!"Live activity".equals(card.label)&&!"Delivery in progress".equals(card.label)))continue;
   cards.set(j,new Item(card.key,"Delivery in progress",card.packageName,card.percent,card.rank,card.posted,card.openIntent,detail,card.notice));
   return;
  }
  PendingIntent open=eta==null?null:ownActivity(eta);
  StatusBarNotification target=open==null?evidence:eta;
  if(open==null&&stage!=null){open=ownActivity(stage);if(open!=null)target=stage;}
  String key=GlanceSlot.hash(target.getKey());
  cards.add(new Item(key,"Delivery in progress",GrabGlance.PACKAGE,-1,1,evidence.getPostTime(),open,detail,NowNoticeTarget.from(evidence)));
 }
 static String timedActivity(String pkg,String words,boolean chronometer,boolean ongoing){
  if(!chronometer||!ongoing)return "";
  if("com.sec.android.app.clockpackage".equals(pkg)||"com.google.android.deskclock".equals(pkg)||"com.android.deskclock".equals(pkg)){
   if(words.contains("stopwatch"))return "Stopwatch running";
   if(words.contains("timer")||words.contains("countdown"))return "Timer running";
  }
  if(("com.sec.android.app.voicenote".equals(pkg)||"com.google.android.apps.recorder".equals(pkg))&&words.contains("record"))
   return "Recording";
  if("com.sec.android.app.shealth".equals(pkg)&&(words.contains("workout")||words.contains("exercise")))
   return "Workout in progress";
  return "";
 }
 static Item candidate(StatusBarNotification sbn){
  if(sbn==null||!android.os.Process.myUserHandle().equals(sbn.getUser()))return null;
  Notification n=sbn.getNotification();if(n==null||n.visibility==Notification.VISIBILITY_SECRET||
    (n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)return null;
  PendingIntent open=n.contentIntent;String pkg=sbn.getPackageName();
  if(open==null||!open.isActivity()||pkg==null||!pkg.equals(open.getCreatorPackage()))return null;
  String cat=n.category;
  if(Notification.CATEGORY_CALL.equals(cat)||Notification.CATEGORY_MESSAGE.equals(cat)||
     Notification.CATEGORY_EMAIL.equals(cat)||Notification.CATEGORY_TRANSPORT.equals(cat)||
     "promo".equals(cat)||"recommendation".equals(cat)||"sys".equals(cat))return null;
  Bundle x=n.extras;
  String template=x==null?"":x.getString(Notification.EXTRA_TEMPLATE,"");
  if(template==null||template.contains("MessagingStyle")||template.contains("CallStyle")||template.contains("MediaStyle"))return null;
  boolean promoted=Build.VERSION.SDK_INT>=36&&(n.flags&PROMOTED)!=0;
  if(!promoted&&!sbn.isOngoing())return null;
  boolean progressStyle=Build.VERSION.SDK_INT>=36&&"android.app.Notification$ProgressStyle".equals(template);
  int max=x==null?0:x.getInt(Notification.EXTRA_PROGRESS_MAX,0);
  int progress=x==null?-1:x.getInt(Notification.EXTRA_PROGRESS,-1);
  boolean indeterminate=x!=null&&x.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE,false);
  if(!indeterminate&&max>0&&progress>=max)return null;
  int percent=!indeterminate&&max>0&&progress>=0?(int)(100L*progress/max):-1;
  // Notification title is examined only for narrow legacy status matching, never shown or stored.
  CharSequence title=x==null?null:x.getCharSequence(Notification.EXTRA_TITLE);
  String words=title==null?"":title.subSequence(0,Math.min(160,title.length())).toString().toLowerCase(Locale.ROOT);
  if(ENDED.matcher(words).find())return null;
  boolean order=ORDER.matcher(words).find(),ride=RIDE.matcher(words).find();
  boolean nav="navigation".equals(cat)||ROUTE.matcher(words).find();
  boolean standardProgress=Notification.CATEGORY_PROGRESS.equals(cat)&&max>0&&progress>=0&&progress<max&&!indeterminate;
  String timed=timedActivity(pkg,words,x!=null&&x.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER),sbn.isOngoing());
  if(!promoted&&!progressStyle&&!nav&&!order&&!ride&&!standardProgress&&timed.isEmpty())return null;
  String label=order?"Delivery in progress":ride?"Ride in progress":nav?"Navigation in progress":
   !timed.isEmpty()?timed:standardProgress&&Notification.CATEGORY_PROGRESS.equals(cat)?"Progress":"Live activity";
  String key=GlanceSlot.hash(sbn.getKey());if(key.isEmpty())return null;
  return new Item(key,label,pkg,percent,promoted?3:progressStyle?2:1,sbn.getPostTime(),open,"",NowNoticeTarget.from(sbn));
 }
}
