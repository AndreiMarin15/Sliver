package me.arc.sliver.notifications;
public class PopupSizingTest{
 private static void check(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  check(PopupSizing.width(474,true)==420);
  check(PopupSizing.width(240,true)==220);
  check(PopupSizing.width(800,false)==464);
  check(PopupSizing.width(1,true)==1);
  check(PopupSizing.body(240,144,false)==96);
  check(PopupSizing.body(130,106,true)==42);
  check(PopupSizing.body(900,128,false)==340);
  check(PopupSizing.stack(2,300,1f)&&PopupSizing.stack(2,400,1.4f));
  check(PopupSizing.stack(3,450,1f)&&!PopupSizing.stack(2,400,1f));
  System.out.println("Popup sizing checks passed.");
 }
}
