package me.arc.sliver.notifications;
public final class NowNoticeTargetTest {
 private static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  check(NowNoticeTarget.eligible(true,false,false));
  check(!NowNoticeTarget.eligible(false,false,false));
  check(!NowNoticeTarget.eligible(true,true,false));
  check(!NowNoticeTarget.eligible(true,false,true));
  check(NowNoticeTarget.matches("one","app",70,"one","app",70));
  check(!NowNoticeTarget.matches("one","app",70,"two","app",70));
  check(!NowNoticeTarget.matches("one","app",70,"one","other",70));
  check(!NowNoticeTarget.matches("one","app",70,"one","app",71));
 }
}
