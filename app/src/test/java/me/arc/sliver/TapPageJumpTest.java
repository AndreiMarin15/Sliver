package me.arc.sliver;

final class TapPageJumpTest {
 private static void expect(int expected,int app,int rows,int favoritePages){
  int result=TapPages.appPage(app,rows,favoritePages);
  if(result!=expected)throw new AssertionError("Expected page "+expected+", got "+result);
 }
 public static void main(String[] args){
  expect(1,0,5,1);
  expect(2,4,5,2);
  expect(3,5,5,2);
  expect(7,18,4,3);
  expect(1,0,0,0);
  if(TapPages.select(3,2)!=1||TapPages.select(-1,2)!=0)
   throw new AssertionError("A stale page target must stay within the widget");
  System.out.println("Tap Pages direct jump and resized-page bounds passed.");
 }
}
