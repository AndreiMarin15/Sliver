package me.arc.sliver.navigation;

import java.util.Arrays;

final class CoverGridPolicyTest {
 public static void main(String[] args){
  check(CoverGridPolicy.ids(null).isEmpty(),"uncached IDs");
  check(CoverGridPolicy.ids("-1,-9,-2,-2,41,-3").equals(Arrays.asList(CoverGridPolicy.NATIVE_CLOCK,41)),"allow only known built-ins, deduplicated and ordered");
  check(CoverGridPolicy.ids("37,-3").equals(Arrays.asList(37,CoverGridPolicy.NATIVE_MEDIA)),"mixed slots survive serialization");
  check(CoverGridPolicy.nativeId(CoverGridPolicy.NATIVE_CLOCK)&&CoverGridPolicy.nativeId(CoverGridPolicy.NATIVE_MEDIA)&&
    !CoverGridPolicy.nativeId(-1)&&!CoverGridPolicy.nativeId(42),"negative native ID namespace");
  check(CoverGridPolicy.ids("0,-7,hello,10,10,8,4").equals(Arrays.asList(10,8)),"positive, distinct, bounded IDs");
  check(CoverGridPolicy.ids(CoverGridPolicy.encode(Arrays.asList(8,10))).equals(Arrays.asList(8,10)),"stable order");
  java.util.List<Integer> order=CoverGridPolicy.ids("10,8");
  check(!CoverGridPolicy.move(order,10,-1)&&CoverGridPolicy.move(order,10,1)&&order.equals(Arrays.asList(8,10)),"reorder without rebinding");
  check(CoverGridPolicy.iconSize(60)==22&&CoverGridPolicy.iconSize(100)==36&&CoverGridPolicy.iconSize(140)==50,"shared icon scale");
  check(CoverGridPolicy.columns(299)==4&&CoverGridPolicy.columns(260)==3,"responsive columns");
  check(CoverGridPolicy.widgetHeight(70,74)==96&&CoverGridPolicy.widgetHeight(103,300)==220,"compact host sizing");
  check(CoverGridPolicy.widgetHeight(230,280)>CoverGridPolicy.MAX_WIDGET_HEIGHT,"reject unsupported minimum");
 }
 private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
