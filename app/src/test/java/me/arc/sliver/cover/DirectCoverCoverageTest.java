package me.arc.sliver.cover;

public final class DirectCoverCoverageTest {
 public static void main(String[] args){
  check(DirectCoverCoverage.clipped(948,960,948,839,44));
  check(!DirectCoverCoverage.clipped(948,960,948,940,44));
  check(!DirectCoverCoverage.clipped(948,960,300,839,44));
  check(!DirectCoverCoverage.clipped(948,960,948,0,44));
  check(!DirectCoverCoverage.clipped(948,960,948,1048,44));
  System.out.println("5 Direct Cover bounds checks passed");
 }
 private static void check(boolean condition){if(!condition)throw new AssertionError();}
}
