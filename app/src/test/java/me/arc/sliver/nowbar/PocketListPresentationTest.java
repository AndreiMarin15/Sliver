package me.arc.sliver.nowbar;
public final class PocketListPresentationTest {
 private static void expect(boolean actual){if(!actual)throw new AssertionError("wrong Pocket List state");}
 public static void main(String[] args){
  PocketListPresentation p=PocketListPresentation.of(false,false,false);
  expect(!p.showActions&&!p.quickDone&&!p.expandedDone&&p.height==54&&p.primary.equals("New note"));
  p=PocketListPresentation.of(false,false,true);
  expect(p.showActions&&!p.quickDone&&!p.expandedDone&&p.height==110&&p.primary.equals("New note"));
  p=PocketListPresentation.of(true,false,true);
  expect(p.showActions&&p.primary.equals("Edit note")&&!p.expandedDone&&p.height==110);
  p=PocketListPresentation.of(true,true,false);
  expect(!p.showActions&&p.quickDone&&!p.expandedDone&&p.height==54);
  p=PocketListPresentation.of(true,true,true);
  expect(p.showActions&&!p.quickDone&&p.expandedDone&&p.height==162);
  System.out.println("5 Pocket List empty, note and checklist expansion states passed");
 }
}
