package me.arc.sliver.notifications;

/** Horizontal-only thresholds for the notification preview gesture. */
final class NoticeSwipePolicy {
 static final int WAIT=0, SCROLL=1, SWIPE=2;
 static int intent(float dx,float dy,int slop){
  float x=Math.abs(dx),y=Math.abs(dy);
  if(y>slop&&x<1.6f*y)return SCROLL;
  if(x>slop&&x>=1.6f*y)return SWIPE;
  return WAIT;
 }
 static boolean dismiss(float dx,float dy,int width,int minimumPx){
  float x=Math.abs(dx),y=Math.abs(dy);
  return x>=Math.max(minimumPx,width*.27f)&&x>=1.25f*y;
 }
}
