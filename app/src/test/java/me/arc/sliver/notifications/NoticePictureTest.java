package me.arc.sliver.notifications;
public final class NoticePictureTest {
 public static void main(String[] args){
  check(NoticePicture.fit(300,1200,768)==192);
  check(NoticePicture.fit(1200,1200,768)==768);
  check(NoticePicture.fit(1,4096,128)==1);
  check(NoticePicture.fit(30,60,128)==30);
  check(NoticePicture.fit(1,0,128)==0);
  System.out.println("5 embedded notification image bounds checks passed");
 }
 private static void check(boolean condition){if(!condition)throw new AssertionError();}
}
