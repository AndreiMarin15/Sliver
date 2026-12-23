package me.arc.sliver.nowbar;
public final class CoverIdleChoiceTest {
 private static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  check(CoverIdleChoice.choose(-1,true)==CoverIdleChoice.EVENT);
  check(CoverIdleChoice.choose(-1,false)==CoverIdleChoice.BLANK);
  check(CoverIdleChoice.choose(CoverIdleChoice.PIXEL,false)==CoverIdleChoice.PIXEL);
  String note="Groceries\n- [x] Bread\n- [ ] Milk\n- [ ] Eggs";
  CoverIdleChoice.Pocket first=CoverIdleChoice.pocket(note);
  check(first.line.equals("Milk")&&first.status.equals("1/3 done"));
  check(CoverIdleChoice.finish(note,first.mark+1).equals(note));
  String next=CoverIdleChoice.finish(note,first.mark);
  check(next.equals("Groceries\n- [x] Bread\n- [x] Milk\n- [ ] Eggs"));
  check(CoverIdleChoice.pocket(next).line.equals("Eggs"));
  check(CoverIdleChoice.pocket("Remember keys\nTomorrow").line.equals("Remember keys"));
  check(CoverIdleChoice.pocket("- [ ]   \r\n- [ ] Milk").line.equals("Milk"));
 }
}
