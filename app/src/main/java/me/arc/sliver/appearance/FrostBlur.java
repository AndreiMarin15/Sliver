package me.arc.sliver.appearance;

/** Two small separable passes over the wallpaper sample; no retained pixel arrays. */
final class FrostBlur {
 private FrostBlur(){}
 static void soften(int[] pixels,int w,int h){
  int[] temp=new int[pixels.length];
  int radius=Math.max(1,Math.min(3,Math.max(w,h)/18));
  for(int pass=0;pass<2;pass++){
   filter(pixels,temp,w,h,radius,true);
   filter(temp,pixels,w,h,radius,false);
  }
 }
 private static void filter(int[] in,int[] out,int w,int h,int radius,boolean sideways){
  int stride=sideways?1:w,edge=sideways?w:h,lines=sideways?h:w,div=2*radius+1;
  for(int i=0;i<lines;i++){
   int base=sideways?i*w:i;
   for(int j=0;j<edge;j++){
    int red=0,green=0,blue=0;
    for(int k=-radius;k<=radius;k++){
     int argb=in[base+Math.max(0,Math.min(edge-1,j+k))*stride];
     red+=(argb>>>16)&255;green+=(argb>>>8)&255;blue+=argb&255;
    }
    out[base+j*stride]=0xff000000|(red/div<<16)|(green/div<<8)|blue/div;
   }
  }
 }
}
