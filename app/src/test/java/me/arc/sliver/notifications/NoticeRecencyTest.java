package me.arc.sliver.notifications;

public final class NoticeRecencyTest {
 public static void main(String[] args){
  long old=NoticeRecency.eventTime(100,450,550);
  long recent=NoticeRecency.eventTime(0,300,400);
  if(old!=100||recent!=300||NoticeRecency.newestFirst(old,550,recent,400)<=0||
     NoticeRecency.eventTime(0,0,370)!=370||NoticeRecency.eventTime(600,0,400)!=400||
     NoticeRecency.newestFirst(300,500,300,400)>=0)throw new AssertionError("Per-app notification recency");
 }
}
