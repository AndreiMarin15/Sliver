package me.arc.sliver.appearance;
public final class CoverPanelOpacityTest {
 public static void main(String[] args){
  if(CoverPanelOpacity.fill(0x99172a3b,0)!=0xff172a3b)throw new AssertionError("Existing installs remain opaque");
  if(CoverPanelOpacity.fill(0xff172a3b,40)!=0x99172a3b)throw new AssertionError("Only fill alpha changes");
  if(CoverPanelOpacity.clamp(-20)!=0||CoverPanelOpacity.clamp(90)!=65)throw new AssertionError("Keep solid enough for legibility");
  System.out.println("Cover panel opacity bounds and color preservation passed.");
 }
}
