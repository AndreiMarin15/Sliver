package me.arc.sliver.notifications;

/** Reserves input before optional controls when an IME shortens the cover window. All values are dp. */
final class ReplyFit {
 static final int FOOTER=44,FOOTER_GAP=4,CHIPS=44,CHIPS_GAP=8;
 private ReplyFit(){}
 static boolean keyboard(boolean reported,int before,int visible,int measured){
  return reported||(before>0&&Math.min(visible>0?visible:before,measured>0?measured:before)+76<before);
 }
 static boolean compact(int available,boolean ime){return available<220||(ime&&available<300);}
 static int header(int available,boolean compact){return !compact?46:available>=132?40:0;}
 static int quote(int available,boolean compact,int header,boolean error,int pad){
  int reserve=FOOTER+FOOTER_GAP+header+pad+(compact?0:CHIPS+CHIPS_GAP)+(error?30:0);
  return Math.max(0,Math.min(compact?72:106,available-reserve));
 }
}
