package me.arc.sliver.settings;

/** Missing grants surfaced on Settings Home without auto-requesting any of them. */
public final class CoverPermissionNeeds {
 public static final int OVERLAY=1, NOTIFICATIONS=2, CALENDAR=4, OPTIONAL_USAGE=8;
 private CoverPermissionNeeds(){}
 public static int missing(boolean coverSupported,boolean overlay,boolean coverEnabled,boolean usage,
                    boolean wantsNotices,boolean notificationAccess,boolean wantsAgenda,boolean calendar){
  int result=0;
  if(coverSupported&&!overlay)result|=OVERLAY;
  if(wantsNotices&&!notificationAccess)result|=NOTIFICATIONS;
  if(wantsAgenda&&!calendar)result|=CALENDAR;
  if(coverSupported&&overlay&&coverEnabled&&!usage)result|=OPTIONAL_USAGE;
  return result;
 }
}
