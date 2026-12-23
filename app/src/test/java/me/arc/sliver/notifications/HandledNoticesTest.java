package me.arc.sliver.notifications;
public final class HandledNoticesTest {
 static HandledNotices.Revision r(long posted,long time,int tag){return new HandledNotices.Revision(posted,time,tag);}
 static void ok(boolean result){if(!result)throw new AssertionError();}
 public static void main(String[] args){
  HandledNotices notices=new HandledNotices();
  ok(!notices.hidden("one",r(10,0,0)));
  notices.remember("one",r(10,0,0));
  ok(notices.hidden("one",r(10,0,0)));
  ok(!notices.hidden("one",r(11,0,0))); // New ordinary notification, same key.
  ok(!notices.hidden("other",r(10,0,0))); // Same app, different key.
  notices.remember("chat",r(10,9,11));
  ok(notices.hidden("chat",r(11,9,11))); // A repost of the same message.
  ok(!notices.hidden("chat",r(12,10,11))); // Same text from a new message.
  ok(!notices.hidden("chat",r(12,9,12))); // Different message in this timestamp.
  notices.remember("plain",new HandledNotices.Revision(20,17,2,2));
  ok(notices.hidden("plain",new HandledNotices.Revision(21,17,2,2)));
  ok(!notices.hidden("plain",new HandledNotices.Revision(21,18,2,2)));
  ok(!notices.hidden("plain",new HandledNotices.Revision(21,17,3,2)));
  ok(!notices.hidden("plain",new HandledNotices.Revision(21,17,2,1)));
  notices.reset();
  ok(!notices.hidden("chat",r(10,9,11)));
  for(int i=0;i<=128;i++)notices.remember("key"+i,r(i,0,0));
  ok(!notices.hidden("key0",r(0,0,0))&&notices.hidden("key128",r(128,0,0)));
 }
}
