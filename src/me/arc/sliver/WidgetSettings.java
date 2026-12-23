package me.arc.sliver;

/** Private widget entry point using the same cover-first settings screen. */
public final class WidgetSettings extends MainActivity {
 private InnerSurface.Profile innerProfile;
 @Override public android.content.SharedPreferences getSharedPreferences(String name,int mode){
  if(!"sliver".equals(name)||!InnerSurface.requested(this))return super.getSharedPreferences(name,mode);
  if(innerProfile==null)innerProfile=new InnerSurface.Profile(super.getSharedPreferences(name,mode));
  return innerProfile;
 }

 static final String PICK_APP_ICON="me.arc.sliver.PICK_COVER_APP_ICON";
 static final String PICK_CLOCK="me.arc.sliver.PICK_COVER_CLOCK";
 static final String PICK_FAVORITES="me.arc.sliver.PICK_COVER_FAVORITES";
 static final String FROM_COVER="me.arc.sliver.COVER_WIDGET_SETTINGS";
 static final String RETURN_ARMED="me.arc.sliver.COVER_SETTINGS_RETURN_ARMED";
}
