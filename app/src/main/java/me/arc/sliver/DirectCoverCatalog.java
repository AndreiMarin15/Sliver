package me.arc.sliver;

import android.content.*;
import android.content.pm.*;
import java.util.*;
import java.util.concurrent.*;

/** Process-local launcher inventory. Prewarmed before folding, refreshed on package changes. */
final class DirectCoverCatalog {
 static final class App {
  final ResolveInfo info;final String title;final ComponentName component;
  App(ResolveInfo info,String title){
   this.info=info;this.title=title;component=new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
  }
 }
 private static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static volatile List<App> catalog,verified;
 private static int revision;
 private static boolean warming;
 static List<App> ready(){return catalog;}
 static List<App> coverReady(){return verified;}
 static synchronized void warm(Context context){
  if(warming||catalog!=null)return;
  Context app=context.getApplicationContext();warming=true;
  worker.execute(()->{try{read(app);}finally{synchronized(DirectCoverCatalog.class){warming=false;}}});
 }
 static synchronized void invalidate(Context c){
  ++revision;catalog=null;verified=null;warm(c);
 }
 static List<App> read(Context c){
  try{return readForCover(c);}catch(RuntimeException unavailable){return Collections.emptyList();}
 }
 static List<App> readForCover(Context c){
  List<App> ready=catalog;if(ready!=null)return ready;
  int token;
  synchronized(DirectCoverCatalog.class){token=revision;}
  ArrayList<App> result=new ArrayList<>();
  PackageManager pm=c.getPackageManager();
  for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
    if(r.activityInfo==null||!r.activityInfo.enabled||!r.activityInfo.exported)continue;
    String pkg=r.activityInfo.packageName;
    if(c.getPackageName().equals(pkg)||"me.arc.sliver.covertrial".equals(pkg))continue;
    CharSequence label=r.loadLabel(pm);
    String title=label==null||label.toString().trim().isEmpty()?pkg:label.toString().trim();
    result.add(new App(r,title));
   }
  final List<App> snapshot=Collections.unmodifiableList(result);
  synchronized(DirectCoverCatalog.class){if(token==revision&&catalog==null)catalog=snapshot;}
  return snapshot;
 }
 static synchronized void remember(List<App> from,List<App> visible){if(catalog==from)verified=Collections.unmodifiableList(new ArrayList<>(visible));}
 private DirectCoverCatalog(){}
}
