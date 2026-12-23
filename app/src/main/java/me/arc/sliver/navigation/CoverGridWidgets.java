package me.arc.sliver.navigation;

import me.arc.sliver.InnerSurface;

import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import java.util.List;

public final class CoverGridWidgets {
 public static SharedPreferences state(Context c){return c.getSharedPreferences(InnerSurface.is(c)?"sliver_inner_grid_widgets":CoverGridPolicy.DEVICE_PREFS,Context.MODE_PRIVATE);}
 public static List<Integer> ids(Context c){return CoverGridPolicy.ids(state(c).getString(CoverGridPolicy.WIDGETS,""));}
 public static AppWidgetHost host(Context c){return new AppWidgetHost(c,InnerSurface.is(c)?InnerSurface.WIDGET_HOST:CoverGridPolicy.HOST_ID);}
 public static AppWidgetProviderInfo info(AppWidgetManager m,int id){try{return m==null||id<=0?null:m.getAppWidgetInfo(id);}catch(RuntimeException denied){return null;}}
 public static Bundle options(int width,int height){
  Bundle b=new Bundle();
  b.putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
  b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,width);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,width);
  b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,height);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height);
  return b;
 }
 public static int dp(Context c,int px){return px<=0?0:Math.round(px/c.getResources().getDisplayMetrics().density);}
 public static int minimumWidth(Context c,AppWidgetProviderInfo p){
  return dp(c,(p.resizeMode&AppWidgetProviderInfo.RESIZE_HORIZONTAL)!=0&&p.minResizeWidth>0?p.minResizeWidth:p.minWidth);
 }
 public static int minimumHeight(Context c,AppWidgetProviderInfo p){
  return dp(c,(p.resizeMode&AppWidgetProviderInfo.RESIZE_VERTICAL)!=0&&p.minResizeHeight>0?p.minResizeHeight:p.minHeight);
 }
 public static boolean needsConfiguration(AppWidgetProviderInfo p){
  return p.configure!=null&&(android.os.Build.VERSION.SDK_INT<31||
   (p.widgetFeatures&AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL)==0);
 }
 public static int previewWidth(Context c){
  android.view.Display screen=android.os.Build.VERSION.SDK_INT>=30?c.getDisplay():null;
  if(screen!=null&&screen.getDisplayId()==1)
   return Math.max(165,Math.min(310,c.getResources().getConfiguration().screenWidthDp-62));
  return 250; // Previewable even unfolded; placement uses the actual cover bounds.
 }
 public static int previewHeight(Context c,AppWidgetProviderInfo p){
  return CoverGridPolicy.widgetHeight(minimumHeight(c,p),dp(c,p.minHeight));
 }
 public static final class Preview {
  public final Drawable image;
  public final String caption;
  Preview(Drawable image,String caption){this.image=image;this.caption=caption;}
 }
 public static Preview preview(Context c,AppWidgetManager manager,AppWidgetProviderInfo p,int width,int height){
  // Read-only: no AppWidgetHost, widget ID, binding, listening, or sends to the provider.
  // Snapshot the transient RemoteViews render; its clickable children never enter our UI.
  if(android.os.Build.VERSION.SDK_INT>=35&&manager!=null)try{
   RemoteViews remote=manager.getWidgetPreview(p.provider,p.getProfile(),AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
   Drawable picture=previewBitmap(c,remote,width,height);
   if(picture!=null)return new Preview(picture,"Provider preview · content changes after you add it");
  }catch(RuntimeException|LinkageError unavailable){}
  if(p.previewImage!=0)try{
   Drawable image=p.loadPreviewImage(c,c.getResources().getDisplayMetrics().densityDpi);
   if(image!=null)return new Preview(image,"Provider preview image");
  }catch(RuntimeException unavailable){}
  if(android.os.Build.VERSION.SDK_INT>=31&&p.previewLayout!=0)try{
   Drawable layout=previewBitmap(c,new RemoteViews(p.provider.getPackageName(),p.previewLayout),width,height);
   if(layout!=null)return new Preview(layout,"Provider sample layout · not live content");
  }catch(RuntimeException unavailable){}
  return new Preview(null,"Size sample · this app didn’t supply a usable preview");
 }
 private static Drawable previewBitmap(Context c,RemoteViews remote,int widthDp,int heightDp){
  if(remote==null)return null;
  float density=c.getResources().getDisplayMetrics().density;
  int fullWidth=Math.max(1,Math.round(widthDp*density)),fullHeight=Math.max(1,Math.round(heightDp*density));
  float scale=Math.min(1f,720f/Math.max(fullWidth,fullHeight));
  int width=Math.max(1,Math.round(fullWidth*scale)),height=Math.max(1,Math.round(fullHeight*scale));
  FrameLayout detached=new FrameLayout(c);
  View sample=remote.apply(c,detached);
  if(sample==null)return null;
  sample.measure(View.MeasureSpec.makeMeasureSpec(fullWidth,View.MeasureSpec.EXACTLY),
   View.MeasureSpec.makeMeasureSpec(fullHeight,View.MeasureSpec.EXACTLY));
  sample.layout(0,0,fullWidth,fullHeight);
  Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(bitmap);canvas.scale(scale,scale);sample.draw(canvas);
  return new BitmapDrawable(c.getResources(),bitmap);
 }
 private CoverGridWidgets(){}
}
