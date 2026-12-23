package me.arc.sliver.notifications;
final class NoticeSwipePolicyTest {
 static void check(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  check(NoticeSwipePolicy.intent(5,2,8)==NoticeSwipePolicy.WAIT);
  check(NoticeSwipePolicy.intent(20,44,8)==NoticeSwipePolicy.SCROLL);
  check(NoticeSwipePolicy.intent(22,17,8)==NoticeSwipePolicy.SCROLL);
  check(NoticeSwipePolicy.intent(-25,4,8)==NoticeSwipePolicy.SWIPE);
  check(NoticeSwipePolicy.intent(25,-4,8)==NoticeSwipePolicy.SWIPE);
  check(!NoticeSwipePolicy.dismiss(40,3,300,52));
  check(!NoticeSwipePolicy.dismiss(95,91,300,52));
  check(NoticeSwipePolicy.dismiss(95,20,300,52));
  check(NoticeSwipePolicy.dismiss(-95,20,300,52));
 }
}
