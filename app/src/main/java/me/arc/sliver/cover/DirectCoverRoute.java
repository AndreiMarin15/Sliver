package me.arc.sliver.cover;

/** Reject ambiguous displays. Direct Cover must never fall back to the inner screen. */
public final class DirectCoverRoute {
 public static boolean supported(String manufacturer,String model) {
  return "samsung".equalsIgnoreCase(manufacturer)&&model!=null&&model.startsWith("SM-F7");
 }
 public static boolean eligible(boolean supported,boolean allowed,boolean unlocked,boolean innerOff,
                         boolean coverOn,int displayId,boolean external,int w,int h) {
  return supported&&allowed&&unlocked&&innerOff&&coverOn&&displayId==1&&!external&&
   w>=240&&h>=240&&(long)Math.max(w,h)*3<=(long)Math.min(w,h)*4;
 }
 private DirectCoverRoute(){}
}
