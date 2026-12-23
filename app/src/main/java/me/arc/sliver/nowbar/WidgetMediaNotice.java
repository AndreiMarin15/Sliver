package me.arc.sliver.nowbar;

import android.app.Notification;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.os.Build;
import android.service.notification.StatusBarNotification;

/** Distinguishes playback transport from ordinary notifications, regardless of publisher. */
public final class WidgetMediaNotice {
 private WidgetMediaNotice(){}
 public static boolean isMedia(Notification n){
  if(n==null)return false;
  if(Notification.CATEGORY_TRANSPORT.equals(n.category)||token(n)!=null)return true;
  try{
   String style=n.extras==null?null:n.extras.getString(Notification.EXTRA_TEMPLATE);
   return "android.app.Notification$MediaStyle".equals(style)||
          "android.app.Notification$DecoratedMediaCustomViewStyle".equals(style);
  }catch(RuntimeException invalid){return false;}
 }
 public static MediaSession.Token token(Notification n){
  if(n==null||n.extras==null)return null;
  try{
   if(Build.VERSION.SDK_INT>=33)return n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION,MediaSession.Token.class);
   android.os.Parcelable value=n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION);
   return value instanceof MediaSession.Token?(MediaSession.Token)value:null;
  }catch(RuntimeException invalid){return null;}
 }
 static MediaController controller(Context c,StatusBarNotification source){
  if(source==null||!android.os.Process.myUserHandle().equals(source.getUser()))return null;
  MediaSession.Token token=token(source.getNotification());
  if(token==null)return null;
  try{
   MediaController controller=new MediaController(c,token);
   return source.getPackageName().equals(controller.getPackageName())?controller:null;
  }catch(RuntimeException unavailable){return null;}
 }
}
