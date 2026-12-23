package me.arc.sliver.navigation;
public final class ScrubLandingTest{
 private static void eq(int a,int b){if(a!=b)throw new AssertionError("expected "+a+" but was "+b);}
 private static void plan(int[] rows,int at,int offset,int first,int crop,int gap){
  ScrubLanding.Prefix p=ScrubLanding.prefix(rows,at,offset);
  eq(first,p.first);eq(crop,p.crop);eq(gap,p.gap);
  int previous=p.gap-p.crop;
  for(int n=p.first;n<at;n++)previous+=rows[n];
  eq(offset,previous);
 }
 public static void main(String[] args){
  plan(new int[]{28,53,53,28,53,53},3,83,1,23,0);
  plan(new int[]{28,53,53,28,53,53},3,101,1,5,0);
  plan(new int[]{28,53,28,53},2,105,0,0,24);
  plan(new int[]{28,53},0,83,0,0,83);
  plan(new int[]{28,53,28,53},2,0,2,0,0);
  eq(79,ScrubLanding.offset(79,83,430,52));
  eq(83,ScrubLanding.offset(-1,83,430,52));
  eq(66,ScrubLanding.offset(113,83,118,52));
  eq(266,ScrubLanding.tail(430,83,new int[]{28,53,28,53},2));
  eq(0,ScrubLanding.tail(180,83,new int[]{28,53,53,53},0));
  if(!ScrubLanding.matches(84,83,3)||ScrubLanding.matches(0,83,3))throw new AssertionError("verify on-screen position instead of first list row");
  System.out.println("Scrub viewport geometry passed: keep selected heading and reveal preceding apps.");
 }
}
