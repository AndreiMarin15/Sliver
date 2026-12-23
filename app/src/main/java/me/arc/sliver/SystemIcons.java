package me.arc.sliver;

import me.arc.sliver.appearance.PhoneEditions;
import me.arc.sliver.appearance.SliverTheme;
import me.arc.sliver.icons.AppIconOverrides;
import me.arc.sliver.icons.InstalledIconPack;
import me.arc.sliver.icons.PhoneEditionIcons;
import me.arc.sliver.icons.WidgetIconRenderer;

import android.content.Context;
import android.content.ComponentName;
import android.content.pm.LauncherApps;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Process;
import java.util.HashMap;

/** Uses the public launcher default; never reads another app's private theme settings. */
final class SystemIcons {
 private static final int MAX_WIDGET_ICON_BYTES=320000;
 private final Context context;
 private final boolean pixelPack,outlinePack;
 private final int builtin,accent;
 private int coverOutlineInk;
 void setCoverOutlineInk(int value){coverOutlineInk=value;}
 private final WidgetIconRenderer renderer=new WidgetIconRenderer();
 private final HashMap<String,byte[]> iconBytes=new HashMap<>();
 private final InstalledIconPack iconPack;
 private final HashMap<ComponentName,LauncherActivityInfo> launcher=new HashMap<>();
 private int widgetBytes;
 SystemIcons(Context context){
  this(context,context.getSharedPreferences("sliver",Context.MODE_PRIVATE).getString(InstalledIconPack.PREF,""));
 }
 SystemIcons(Context context,String pack){
  this.context=context;builtin=PhoneEditions.icon(pack);iconPack=builtin>=0?null:InstalledIconPack.load(context,pack);
  accent=context.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt(SliverTheme.ACCENT_KEY,SliverTheme.SILVER);pixelPack=WidgetIconRenderer.pixelPack(pack);outlinePack="me.arc.sliver.outline.duo".equals(pack);
  try{
   LauncherApps apps=context.getSystemService(LauncherApps.class);
   if(apps!=null)for(LauncherActivityInfo info:apps.getActivityList(null,Process.myUserHandle()))launcher.put(info.getComponentName(),info);
  }catch(RuntimeException ignored){}
 }
 Drawable drawable(ComponentName component,ResolveInfo fallback){
  Drawable chosen=AppIconOverrides.drawable(context,component);
  return chosen!=null?chosen:defaultDrawable(component,fallback);
 }
 Drawable packDrawable(ComponentName component){
  if(builtin>=0)return themedPhone(component,null);
  return iconPack==null?null:iconPack.drawable(component);
 }
 private Drawable themedPhone(ComponentName component,ResolveInfo fallback){
  Drawable original=phoneDrawable(component,fallback);
  return builtin<0||component==null?original:PhoneEditionIcons.render(context,original,component.getPackageName(),builtin,accent);
 }
 private Drawable styledDrawable(ComponentName component,ResolveInfo fallback){
  return builtin>=0?themedPhone(component,fallback):packDrawable(component);
 }
 Drawable defaultDrawable(ComponentName component,ResolveInfo fallback){
  Drawable themed=styledDrawable(component,fallback);
  return themed!=null?themed:phoneDrawable(component,fallback);
 }
 Drawable phoneDrawable(ComponentName component,ResolveInfo fallback){
  LauncherActivityInfo info=launcher.get(component);
  if(info!=null)try{Drawable d=info.getIcon(0);if(d!=null)return d;}catch(RuntimeException ignored){}
  return fallback==null?null:fallback.loadIcon(context.getPackageManager());
 }
 Drawable coverRowDrawable(ComponentName component,ResolveInfo info,int iconDp){
  Drawable art=AppIconOverrides.drawable(context,component);
  boolean pixel=false;
  if(art==null){
   art=styledDrawable(component,info);pixel=art!=null&&pixelPack;
   if(art!=null&&outlinePack&&coverOutlineInk!=0){art=art.mutate();art.setTint(coverOutlineInk);}
   if(art==null)art=phoneDrawable(component,info);
  }
  if(art==null)return null;
  int edge=WidgetIconRenderer.edge(iconDp,context.getResources().getDisplayMetrics().density);
  byte[] bytes=renderer.encode(art,edge,pixel,true);
  if(bytes==null)return art;
  android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
  return bitmap==null?art:new android.graphics.drawable.BitmapDrawable(context.getResources(),bitmap);
 }
 Icon widgetIcon(ComponentName component,ResolveInfo resolved,int resource){return widgetIcon(component,resolved,resource,28);}
 Icon widgetIcon(ComponentName component,ResolveInfo resolved,int resource,int iconDp){
  // Keep the widget parcel bounded and never let an icon consume the entire allowance.
  if(widgetBytes<MAX_WIDGET_ICON_BYTES&&component!=null){
   try{
    Drawable art=AppIconOverrides.drawable(context,component);
    boolean pixel=false;
    if(art==null){
     art=styledDrawable(component,resolved);pixel=art!=null&&pixelPack;
     if(art!=null&&outlinePack&&coverOutlineInk!=0){art=art.mutate();art.setTint(coverOutlineInk);}
     if(art==null)art=phoneDrawable(component,resolved);
    }
    if(art!=null){
     int output=WidgetIconRenderer.edge(iconDp,context.getResources().getDisplayMetrics().density);
     int remaining=MAX_WIDGET_ICON_BYTES-widgetBytes;
     byte[] bytes=encoded(component,art,output,pixel,remaining);
     if(bytes==null&&!pixel&&output>64)bytes=encoded(component,art,64,false,remaining);
     if(bytes!=null){widgetBytes+=bytes.length;return Icon.createWithData(bytes,0,bytes.length);}
    }
   }catch(RuntimeException ignored){}
  }
  Icon packResource=iconPack==null?null:iconPack.remoteIcon(component);
  if(packResource!=null&&outlinePack&&coverOutlineInk!=0)packResource.setTint(coverOutlineInk);
  return packResource!=null?packResource:resource==0||component==null?null:Icon.createWithResource(component.getPackageName(),resource);
 }
 private byte[] encoded(ComponentName component,Drawable art,int edge,boolean pixel,int remaining){
  String key=component.flattenToString()+":"+edge+":"+pixel;
  byte[] bytes=iconBytes.get(key);
  if(bytes==null){
   // Normalized transparent WebP is smaller for photographic fallbacks on supported Android versions.
   bytes=renderer.encode(art,edge,pixel,true);
   if(bytes==null||bytes.length==0||bytes.length>16000)return null;
   if(iconBytes.size()<120)iconBytes.put(key,bytes);
  }
  return bytes.length<=remaining?bytes:null;
 }
}
