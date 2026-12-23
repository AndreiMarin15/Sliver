package me.arc.sliver.cover;
public final class DirectOverlayPolicyTest{
 private static void eq(int expected,int value){if(expected!=value)throw new AssertionError(expected+" != "+value);}
 public static void main(String[] args){
  eq('E',DirectOverlayPolicy.section("Éditor"));
  eq('S',DirectOverlayPolicy.section("  Settings"));
  eq('#',DirectOverlayPolicy.section("2FA"));
  eq('#',DirectOverlayPolicy.section(""));
  eq(0,DirectOverlayPolicy.letterAt(-30,260,26));
  eq(0,DirectOverlayPolicy.letterAt(0,260,26));
  eq(1,DirectOverlayPolicy.letterAt(10,260,26));
  eq(13,DirectOverlayPolicy.letterAt(130,260,26));
  eq(25,DirectOverlayPolicy.letterAt(260,260,26));
  eq(0,DirectOverlayPolicy.letterAt(10,0,0));
  if(DirectOverlayPolicy.order('#')<DirectOverlayPolicy.order('Z'))throw new AssertionError("Other should be after Z");
  eq(100,DirectOverlayPolicy.fitFavoriteHeight(604,6,90,106));
  eq(106,DirectOverlayPolicy.fitFavoriteHeight(800,6,90,106));
  eq(90,DirectOverlayPolicy.fitFavoriteHeight(480,6,90,106));
  eq(106,DirectOverlayPolicy.fitFavoriteHeight(604,0,90,106));
  if(!DirectOverlayPolicy.shortEvent("Lunch").equals("Lunch"))throw new AssertionError("short event");
  if(!DirectOverlayPolicy.shortEvent("WALLET - DAILY STAND UP").equals("WALLET - DAILY STA…"))throw new AssertionError("shortened event");
  String emoji=DirectOverlayPolicy.shortEvent("🗓".repeat(22));
  if(emoji.codePointCount(0,emoji.length())!=19||!emoji.endsWith("…"))throw new AssertionError("unicode safe");
  eq(0,DirectOverlayPolicy.verticalAction(33));
  eq(0,DirectOverlayPolicy.verticalAction(-33));
  eq(1,DirectOverlayPolicy.verticalAction(34));
  eq(-1,DirectOverlayPolicy.verticalAction(-34));
  if(DirectOverlayPolicy.resistedPull(90)>=35||DirectOverlayPolicy.resistedPull(-90)>=0)throw new AssertionError("resistance");
  if(DirectOverlayPolicy.spring(0)!=1||DirectOverlayPolicy.spring(.33f)>=0||DirectOverlayPolicy.spring(1)!=0)
   throw new AssertionError("spring starts, overshoots and settles");
  eq(173,DirectOverlayPolicy.railTop(480,440,205));
  eq(100,DirectOverlayPolicy.railTop(320,305,205));
  eq(0,DirectOverlayPolicy.railTop(160,126,205));
  if(!DirectOverlayPolicy.previewIncludes('Y','Y')||DirectOverlayPolicy.previewIncludes('Y','W')||
     DirectOverlayPolicy.previewIncludes('Y',DirectOverlayPolicy.TOOLS))throw new AssertionError("scrub shows the held letter only");
  if(!DirectOverlayPolicy.previewIncludes(null,'A')||!DirectOverlayPolicy.previewIncludes(null,DirectOverlayPolicy.TOOLS))
   throw new AssertionError("committed list stays contiguous and includes Tools");
  eq(0,DirectOverlayPolicy.letterAt(-10,210,22));
  eq(21,DirectOverlayPolicy.letterAt(250,210,22));
  if(Math.abs(DirectOverlayPolicy.railSlot(96,210,21)-9.1f)>.001f||DirectOverlayPolicy.railSlot(220,210,21)!=20f)
   throw new AssertionError("finger position is continuous and bounded");
  if(DirectOverlayPolicy.railBend(5,5)!=1||DirectOverlayPolicy.railBend(5,5.5f)<=DirectOverlayPolicy.railBend(5,8))
   throw new AssertionError("rail bends around the moving finger");
  if(!DirectOverlayPolicy.closePull(5,-36,34,-1)||DirectOverlayPolicy.closePull(36,-34,34,-1)
     ||DirectOverlayPolicy.closePull(5,36,34,-1)||!DirectOverlayPolicy.closePull(4,38,34,1))
   throw new AssertionError("notification exit direction and intent");
  if(!DirectOverlayPolicy.sideSwipe(-80,11,54)||!DirectOverlayPolicy.sideSwipe(80,-11,54)
    ||DirectOverlayPolicy.sideSwipe(80,71,54)||DirectOverlayPolicy.sideSwipe(40,0,54))
   throw new AssertionError("card swipes do not steal vertical scrolling or taps");
  if(DirectOverlayPolicy.cutoutTouchesLeft(290,500)||!DirectOverlayPolicy.cutoutTouchesLeft(205,500))
   throw new AssertionError("right cutout does not shrink the left list");
  eq(55,DirectOverlayPolicy.fitLeftFavorites(330,6,36,49,8));
  eq(49,DirectOverlayPolicy.fitLeftFavorites(330,2,36,49,8));
  eq(40,DirectOverlayPolicy.fitLeftFavorites(240,6,36,49,8));
  if(!DirectOverlayPolicy.commitNoticeSwipe(42,5,260,98)||!DirectOverlayPolicy.commitNoticeSwipe(-32,5,320,75)
     ||DirectOverlayPolicy.commitNoticeSwipe(32,5,320,300)||DirectOverlayPolicy.commitNoticeSwipe(70,65,320,110))
   throw new AssertionError("intentional flick dismisses without requiring a long drag");
  eq('Y',DirectOverlayPolicy.releasedLetter('Y','A'));
  eq('D',DirectOverlayPolicy.releasedLetter(null,'D'));
  if(!DirectOverlayPolicy.stillTap(3,4,8,1)||DirectOverlayPolicy.stillTap(7,7,8,1)||
    DirectOverlayPolicy.stillTap(0,0,8,2))throw new AssertionError("only one stationary blank tap can close");
  eq('Y',DirectOverlayPolicy.resolveAnchor('Y',java.util.Arrays.asList('A','D','Y','~')));
  eq('Y',DirectOverlayPolicy.resolveAnchor('X',java.util.Arrays.asList('A','D','Y','~')));
  eq('~',DirectOverlayPolicy.resolveAnchor('Z',java.util.Arrays.asList('A','D','Y','~')));
  eq(310,DirectOverlayPolicy.anchorTail(400,3,30));
  eq(0,DirectOverlayPolicy.anchorTail(400,20,30));
  if(DirectOverlayPolicy.anchorLanded(0,30)||!DirectOverlayPolicy.anchorLanded(30,30))
   throw new AssertionError("require actual landing, not only a selected rail highlight");
  System.out.println("49 overlay layout, event and swipe motion checks passed");
 }
}
