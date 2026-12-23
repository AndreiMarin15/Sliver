package me.arc.sliver.notifications;

public final class ReplyFitTest {
 private static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  check(ReplyFit.keyboard(true,500,500,500));
  check(ReplyFit.keyboard(false,420,170,415));
  check(ReplyFit.keyboard(false,420,416,170));
  check(!ReplyFit.keyboard(false,420,413,414));
  check(ReplyFit.compact(172,true));
  check(!ReplyFit.compact(430,false));
  check(!ReplyFit.compact(440,true));
  check(ReplyFit.header(126,true)==0);
  check(ReplyFit.header(150,true)==40);
  check(ReplyFit.quote(158,true,40,false,10)>=50);
  check(ReplyFit.CHIPS_GAP==8);
  check(ReplyFit.quote(240,false,46,false,22)==240-46-22-44-4-44-8);
  for(int h=60;h<500;h++){
   boolean compact=ReplyFit.compact(h,true);
   int header=ReplyFit.header(h,compact);
   int pad=compact?10:22;
   int quote=ReplyFit.quote(h,compact,header,false,pad);
   check(quote+ReplyFit.FOOTER+header+pad+(compact?4:56)<=h);
   if(h>=90)check(ReplyFit.quote(h,compact,header,true,pad)+ReplyFit.FOOTER+header+pad+(compact?4:56)+30<=h);
  }
 }
}
