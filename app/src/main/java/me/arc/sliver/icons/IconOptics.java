package me.arc.sliver.icons;

/** Android-free geometry for placing visible icon content consistently in a fixed icon view. */
final class IconOptics {
 private static final int VISIBLE=24;
 private IconOptics(){}
 static final class Bounds {
  final int left,top,right,bottom;
  final float fill;
  Bounds(int l,int t,int r,int b,float fill){left=l;top=t;right=r;bottom=b;this.fill=fill;}
  int width(){return right-left;}
  int height(){return bottom-top;}
  int longest(){return Math.max(width(),height());}
 }
 static Bounds bounds(int[] pixels,int width,int height){
  int left=width,top=height,right=0,bottom=0;
  long alpha=0;
  for(int y=0;y<height;y++)for(int x=0;x<width;x++){
   int a=pixels[y*width+x]>>>24;
   if(a<VISIBLE)continue;
   left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=Math.max(bottom,y+1);
   alpha+=a;
  }
  if(right<=left||bottom<=top)return null;
  return new Bounds(left,top,right,bottom,alpha/(255f*(right-left)*(bottom-top)));
 }
 static float span(Bounds b,int edge){
  // Sparse outlines take more of the slot. Opaque icon plates need breathing room.
  float dense=Math.max(0f,Math.min(1f,(b.fill-.16f)/.64f));
  return (edge-2)*(.94f-.15f*dense);
 }
 static int pixelSpan(Bounds b,int edge){
  int longest=b.longest();
  float target=(edge-2)*.87f;
  if(longest>=target)return Math.max(1,Math.round(target));
  int multiples=Math.min((edge-2)/longest,Math.max(1,Math.round(target/longest)));
  return Math.max(1,multiples)*longest;
 }
}
