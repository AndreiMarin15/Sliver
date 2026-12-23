package me.arc.sliver.notifications;
public final class NoticeAnchorTest{
 private static void eq(int a,int b){if(a!=b)throw new AssertionError("expected "+a+" got "+b);}
 public static void main(String[] args){
  eq(173,NoticeAnchor.top(180,100,400,24,38,7));
  eq(24,NoticeAnchor.top(25,100,400,24,38,7));
  eq(232,NoticeAnchor.top(330,130,400,24,38,7));
  eq(24,NoticeAnchor.top(125,350,400,24,38,7));
  if(!NoticeAnchor.opensDirectly(true,1)||NoticeAnchor.opensDirectly(true,2)||
     NoticeAnchor.opensDirectly(false,1)||NoticeAnchor.opensDirectly(true,0))throw new AssertionError("only open a current single alert");
  System.out.println("Anchored detail placement and direct preview routing checks passed.");
 }
}
