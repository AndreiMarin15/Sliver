package me.arc.sliver.navigation;
import java.util.Arrays;
import java.util.List;
public final class CoverCardsTest {
 public static void main(String[] args){
  List<String> pages=CoverCards.pages(Arrays.asList("M","#","A","M","B","",null,"pass"));
  if(!pages.equals(Arrays.asList("","A","B","M","#")))throw new AssertionError(pages.toString());
  if(CoverCards.position(pages,"M")!=3||CoverCards.position(pages,"X")!=0||CoverCards.position(pages,"")!=0)throw new AssertionError();
  if(!CoverCards.pages(Arrays.asList("","bad")).equals(Arrays.asList("")))throw new AssertionError();
  if(CoverCards.pageKey(15).equals(CoverCards.indexKey(15)))throw new AssertionError();
  if(CoverCards.scrubPosition(-13,280,21)!=0||CoverCards.scrubPosition(1000,280,21)!=20
    ||CoverCards.scrubPosition(140,280,22)!=11||CoverCards.scrubPosition(3,0,21)!=-1
    ||CoverCards.scrubPosition(8,20,0)!=-1)throw new AssertionError("scrub bounds");
  if(CoverCards.navigation(false,false)!=0||CoverCards.navigation(true,false)!=1
    ||CoverCards.navigation(false,true)!=2||CoverCards.navigation(true,true)!=1)throw new AssertionError("navigation modes");
  if(CoverCards.navigation(false,false,true)!=3||CoverCards.navigation(false,true,false)!=2)throw new AssertionError("Scroll Cards mode");
  if(CoverCards.landing(-34,33,4)!=0||CoverCards.landing(449,33,4)!=3
     ||CoverCards.landing(16,33,4)!=0||CoverCards.landing(17,33,4)!=1
     ||CoverCards.landing(72,33,4)!=2||CoverCards.landing(0,0,0)!=0)throw new AssertionError("landing");
  int[] rows={0,4,-1,8,12};
  if(CoverCards.sectionAt(rows,3)!=0||CoverCards.sectionAt(rows,4)!=1||
     CoverCards.sectionAt(rows,7)!=1||CoverCards.sectionAt(rows,8)!=3||
     CoverCards.sectionAt(rows,99)!=4||CoverCards.sectionAt(rows,-1)!=-1)throw new AssertionError("Continuous section tracking");
  System.out.println("Card navigation: correct order, no empty letters, safe home fallback.");
 }
}
