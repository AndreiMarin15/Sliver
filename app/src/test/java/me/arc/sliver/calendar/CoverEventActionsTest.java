package me.arc.sliver.calendar;
public final class CoverEventActionsTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  CoverEventActions remote=new CoverEventActions("https://meet.google.com/abc-defg-hij",null);
  check(remote.location.isEmpty()&&remote.meeting.endsWith("abc-defg-hij"));
  CoverEventActions mixed=new CoverEventActions("10 Main Street","Join (https://us02web.zoom.us/j/55?x=1&amp;y=2).");
  check(mixed.location.equals("10 Main Street")&&mixed.meeting.endsWith("x=1&y=2"));
  check(CoverEventActions.isMeeting("https://teams.microsoft.com/l/meetup-join/example"));
  check(!CoverEventActions.isMeeting("https://meet.google.com.example.net/abc-defg-hij"));
  check(!CoverEventActions.isMeeting("https://guest@meet.google.com/abc-defg-hij"));
  check(!CoverEventActions.isMeeting("http://meet.google.com/abc-defg-hij"));
  System.out.println("Next Event Actions link checks passed.");
 }
}
