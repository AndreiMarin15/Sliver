package me.arc.sliver.appearance;

import java.util.Locale;

/** Shared palette math for the settings preview, the launcher, and widget. */
public final class SliverTheme {
 public static final String ACCENT_KEY="theme_accent", TINT_KEY="theme_tint_clock", SURFACE_KEY="theme_surface", COVER_KEY="theme_cover_backdrop", OPACITY_KEY="theme_cover_opacity";
 public static final int SILVER=0xffc5d4e8;
 public static final int[] COLORS={SILVER,0xff9cceff,0xffc4a7fc,0xff92dcba,0xfff5c178,0xfff2acc2,0xfff1dac3,0xff9ce1d3,0xffc4cefe,0xffffabc9,0xffffad8c,0xffa2dadd,0xffd5ef98,0xffffb9dc,0xffc9caff,0xffffb5d9,0xffdeb5d2,0xfff6bfd5,0xffaebecd,
  0xfff1f2f6,0xffe3cbb0,0xffbcc7ca,0xff79dddb,0xffaebdff,0xffc4e779,
  0xffffb791,0xff83f8b1,0xffffc275,0xff73f0ff,0xffffa7ea,0xffffff6a,0xffdce1e5,0xffc6ced6,0xffb9c9d3,0xff853e34,0xff38654d,0xffa5c8ff,0xffe6f678,0xffa64d68,0xff74618f,0xffcbd6dc,0xffa7caff,0xfff3f2ee,0xff554393,0xff99caec,0xff9dd8cf,0xffe9c5a0,0xffd2a8cf};
 public static final String[] NAMES={"Silver","Ice blue","Lavender","Mint","Amber","Rose","Champagne","Seafoam","Periwinkle","Sakura","Coral","Lagoon","Citron","Ribbon pink","Arcade lavender","Strawberry pink","Dusty mauve","Rose cream","Orbit silver",
  "Porcelain white","Oat linen","Ash slate","Aqua tonic","Blue iris","Citrus leaf",
  "Clay peach","Phosphor green","CRT amber","Arcade cyan","Candy magenta","Signal yellow","Trace silver","Frosted steel","Soft slate","Oxblood print","Fern ink","Blueprint blue","Poster lime","Rosewater","Soft lilac","Moon silver","Orbit blue","Dot white","You iris","Glass sky","Sea foam","Warm brass","Orchid ink","Custom"};
 public static final String[] SURFACES={"Midnight","Graphite","Pure black","Pine","Mulberry","Espresso","Frost","Ink violet","Petal","Marine","Ember","Rose velvet","Lavender dusk","Strawberry dusk","Mauve dusk","Rose cream dusk","Orbit black",
  "Porcelain charcoal","Linen charcoal","Ash graphite","Aqua teal","Iris navy","Citrus olive",
  "Clay umber","Terminal green","Terminal brown","Arcade purple","Candy blue","Signal black","Carbon","Frosted graphite","Slate charcoal","Warm paper","Sage paper","Drafting navy","Club black","Rosewater cream","Lilac linen","Moon graphite","Orbit navy","Dot graphite","You lilac","Glass midnight","Tide black","Inkline dusk","Orchid paper"};
 private static final int[] BACKGROUNDS={0xff0c0f15,0xff141417,0xff000000,0xff0b1512,0xff170e19,0xff19110c,0xff0b1320,0xff100e22,0xff1a0d15,0xff07161a,0xff1c0e0b,0xff26101f,0xff1b1831,0xff2b1426,0xff241721,0xff2a1820,0xff000000,
  0xff0f1012,0xff18140f,0xff13191b,0xff071b1e,0xff13182e,0xff161b09,
  0xff26150f,0xff04140b,0xff1c1107,0xff130d20,0xff19223f,0xff000000,0xff202122,0xff252728,0xff21262a,0xff211917,0xff10201a,0xff0b1932,0xff201321,0xff25191d,0xff211d2a,0xff12171a,0xff10182b,0xff111112,0xff201832,0xff101d2a,0xff0c1718,0xff1c1815,0xff271b2b};
 private static final int[] CARDS={0xff151a23,0xff232326,0xff101012,0xff15231d,0xff25172a,0xff261b14,0xff172235,0xff20203a,0xff2c1926,0xff11262b,0xff30201b,0xff401b32,0xff2a2644,0xff411e36,0xff362636,0xff402631,0xff10171e,
  0xff1d1e21,0xff282118,0xff202a2b,0xff112b2d,0xff252b45,0xff262f12,
  0xff3a241c,0xff0c2316,0xff2d1b0d,0xff24193c,0xff2a3554,0xff151515,0xff2a2c2d,0xff323537,0xff2b3237,0xff3b2824,0xff202b24,0xff152b4a,0xff342136,0xff3a272e,0xff292739,0xff1b2326,0xff1c2d49,0xff242425,0xff302546,0xff223548,0xff17282a,0xff2c2621,0xff3c2b40};
 private static final int[] RULES={0xff262e3b,0xff323235,0xff242426,0xff25392f,0xff3d2a42,0xff3b2b22,0xff26374b,0xff34314b,0xff3d2938,0xff203d43,0xff482c22,0xff583047,0xff433e63,0xff60334e,0xff52394f,0xff5c3a44,0xff263340,
  0xff303238,0xff3b3026,0xff323e3f,0xff1d4144,0xff363f5e,0xff3b481d,
  0xff57382d,0xff153a25,0xff48301a,0xff3b2b53,0xff435074,0xff36362f,0xff383b3e,0xff414549,0xff39454b,0xff52403b,0xff3b5141,0xff254169,0xff50354f,0xff4c353e,0xff454056,0xff2d363b,0xff354c70,0xff373737,0xff4a3b63,0xff385369,0xff254445,0xff4a3d31,0xff5e4364};
 public static final String[] COVER_FINISHES={"Transparent","Tinted","Solid","Photo"};
 public static final String[] THEMES={"Silver Noir","Glacier","Pine","Mulberry","Espresso","Aurora","Sakura Ink","Deep Reef","Ember","Moonstone","Rose Ribbon","Pixel Daydream","Strawberry Pixels","Mauve Pixels","Pink Cream Pixels","Silver Orbit",
  "Porcelain","Warm Linen","Ash Slate","Material Aqua","Material Iris","Material Citrus",
  "Material Clay","Phosphor","Amber CRT","Arcade Cyan","Candy Tape","Signal","Carbon Trace","Graphite Glass","Soft Slate","Broadsheet","Field Notes","Blueprint","After Hours","Rosewater Ribbon","Lilac Keepsake","Moonstone Satin","Orbit Blue","Dot Mono","You Lilac","Glass Tide","Quiet Tide","Inkline","Orchid Paper"};
 public static final int[] THEME_ACCENT={0,1,7,2,6,12,9,11,10,8,13,14,15,16,17,18,
  19,20,21,22,23,24,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40,41,42,43,44,45,46,47};
 public static final int[] THEME_SURFACE={2,6,3,4,5,7,8,9,10,1,11,12,13,14,15,16,
  17,18,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40,41,42,43,44,45};
 public static final int[] THEME_COVER={0,1,1,2,2,1,2,2,1,0,2,2,2,0,0,1,
  2,0,1,2,2,2,2,2,2,2,2,2,0,1,1,2,2,2,2,2,2,2,2,2,2,2,2,2,2};
 public static final String[] THEME_FAMILIES={"Minimal","Material","Retro","Playful","High contrast","Charcoal","Design Editions","Cover Editions","Phone Editions","Studio Collection"};
 private static final int[] THEME_FAMILY={0,1,1,1,0,3,3,1,1,0,3,2,2,2,2,0,
  0,0,0,1,1,1,1,2,2,2,3,4,5,5,5,6,6,6,6,7,7,7,8,8,8,8,9,9,9};
 static final int STUDIO_FIRST=42;
 public static boolean studio(int preset){return preset>=STUDIO_FIRST&&preset<THEMES.length;}
 // Keep historic IDs readable in backups and existing installs; aging presets
 // leave discovery, not the formats that store them.
 static boolean archived(int preset){return preset==13||preset==18||preset==28;}
 public static boolean showInCollection(int preset,String filter){
  if("Archived".equals(filter))return archived(preset);
  return !archived(preset)&&("All".equals(filter)||family(preset).equals(filter));
 }
 static String family(int preset){
  return preset>=0&&preset<THEME_FAMILY.length?THEME_FAMILIES[THEME_FAMILY[preset]]:"Other";
 }
 public static final int PHOTO=3;
 public static final int ROSE_RIBBON_SURFACE=11,ROSE_RIBBON_PRESET=10,PIXEL_SURFACE=12,PIXEL_PRESET=11,STRAWBERRY_SURFACE=13,STRAWBERRY_PRESET=12,MAUVE_SURFACE=14,MAUVE_PRESET=13,CREAM_SURFACE=15,CREAM_PRESET=14,ORBIT_SURFACE=16,ORBIT_PRESET=15;
 static final int BLUSH=0xffffe1ef,PLUM_INK=0xff351528,ROSE_LINK=0xff752548;
 static final int LILAC_SKY=0xffdedfff,BLUEBERRY_INK=0xff292351,BERRY_CLOCK=0xff792756;
 static final int STRAWBERRY_SKY=0xffffd2e8;
 static final int MAUVE_SKY=0xffd9b9cd,MAUVE_INK=0xff1a0617,MAUVE_BERRY=0xff330b29,MAUVE_DIM=0xff53344e;
 public static final int MAUVE_WALLPAPER_FLOOR=0xff9b7991;
 public static final int CREAM_PINK=0xfff2bad0,CREAM_MID=0xfff9d9dd,CREAM_END=0xffffefda;
 static final int CREAM_INK=0xff230b16,CREAM_BERRY=0xff401426,CREAM_DIM=0xff674052;
 static final int CREAM_WALLPAPER_FLOOR=0xffa17b87;
 public static boolean wallpaperBlend(int surface,int finish){return (surface==MAUVE_SURFACE||surface==CREAM_SURFACE)&&finish==0;}
 public static boolean creamGradient(int surface,int finish){return surface==CREAM_SURFACE&&(finish==1||finish==2);}
 public static int creamGradientAlpha(int finish,int opacity){return (finish==2?255:201)*opacity(opacity)/100;}

 private static int contrastFloor(int surface,int tint,int finish,int opacity){
  if(surface==CREAM_SURFACE&&finish!=PHOTO)return blendOver((CREAM_PINK&0xffffff)|(creamGradientAlpha(finish,finish==0?0:opacity)<<24),CREAM_WALLPAPER_FLOOR);
  return wallpaperBlend(surface,finish)?MAUVE_WALLPAPER_FLOOR:blendOver(backdrop(surface,tint,finish,opacity),0xff000000);
 }
 static boolean pixelSurface(int surface){return surface==PIXEL_SURFACE||surface==STRAWBERRY_SURFACE||surface==MAUVE_SURFACE||surface==CREAM_SURFACE;}
 public static boolean pastelSurface(int surface){return DesignEditions.paper(surface)||surface==ROSE_RIBBON_SURFACE||pixelSurface(surface);}
 static int pastelBackground(int surface){return DesignEditions.paper(surface)?DesignEditions.paperColor(surface):surface==CREAM_SURFACE?CREAM_MID:surface==MAUVE_SURFACE?MAUVE_SKY:surface==STRAWBERRY_SURFACE?STRAWBERRY_SKY:surface==PIXEL_SURFACE?LILAC_SKY:BLUSH;}
 public static boolean lightCover(int surface,int finish,int opacity){return wallpaperBlend(surface,finish)||creamGradient(surface,finish)||(pastelSurface(surface)&&finish==2&&opacity>=72);}
 public static boolean pixelArt(int surface,int finish,int opacity){return pixelSurface(surface)&&lightCover(surface,finish,opacity);}
 public static int coverInk(int surface){return DesignEditions.paper(surface)?DesignEditions.paperInk(surface):surface==CREAM_SURFACE?CREAM_INK:surface==MAUVE_SURFACE?MAUVE_INK:surface==PIXEL_SURFACE?BLUEBERRY_INK:PLUM_INK;}
 public static boolean orbitGlow(int surface,int finish){return surface==ORBIT_SURFACE&&finish==1;}
 static int orbitOpacity(){return 74;}
 public static int orbitAlpha(int opacity){return (255*opacity(opacity)+50)/100;}
 static final int CARBON_PRESET=28,GRAPHITE_GLASS_PRESET=29,SOFT_SLATE_PRESET=30;
 static final int CARBON_SURFACE=29,GRAPHITE_GLASS_SURFACE=30,SOFT_SLATE_SURFACE=31;
 public static boolean charcoalWallpaperSurface(int surface){
  return surface==CARBON_SURFACE||surface==GRAPHITE_GLASS_SURFACE||surface==SOFT_SLATE_SURFACE;
 }
 public static int presetOpacity(int preset){
  return preset==PIXEL_PRESET||preset==STRAWBERRY_PRESET?92:preset==ROSE_RIBBON_PRESET?88:
    preset==ORBIT_PRESET?orbitOpacity():preset==GRAPHITE_GLASS_PRESET?18:preset==SOFT_SLATE_PRESET?29:100;
 }
 public static boolean whiteClock(int surface){return surface==2||surface==ORBIT_SURFACE||charcoalWallpaperSurface(surface);}
 public static int clockAccent(int tint,int surface,int finish,int opacity){
  if(whiteClock(surface))return 0xffffffff;
  if(!pixelArt(surface,finish,opacity))return tint;
  int floor=contrastFloor(surface,tint,finish,opacity);
  for(int weight=0;weight<=100;weight+=5){
   int ink=mix(surface==CREAM_SURFACE?CREAM_BERRY:surface==MAUVE_SURFACE?MAUVE_BERRY:surface==STRAWBERRY_SURFACE?0xff83184d:BERRY_CLOCK,coverInk(surface),weight);
   if(contrast(ink,floor)>=4.5)return ink;
  }
  return coverInk(surface);
 }
 public static int coverAccent(int raw,int surface,int finish,int opacity){
  if(!lightCover(surface,finish,opacity))return readable(raw);
  // Preserve custom accent hue and move light colors toward ink just enough for the wash.
  int floor=contrastFloor(surface,raw,finish,opacity);
  for(int weight=20;weight<=100;weight+=5){
   int text=mix(raw,coverInk(surface),weight);
   if(contrast(text,floor)>=5)return text;
  }
  return coverInk(surface);
 }
 public static int hairline(int color){return (color&0x00ffffff)|0x16000000;}

 private SliverTheme(){}
 public static int finish(int value){return value>=0&&value<COVER_FINISHES.length?value:0;}
 public static int opacity(int value){return Math.max(0,Math.min(100,value));}
 public static int backdrop(int surface,int accent,int finish){return backdrop(surface,accent,finish,100);}
 public static int backdrop(int surface,int accent,int finish,int opacity){
  int mode=finish(finish),percent=opacity(opacity);
  if(mode==0||mode==PHOTO||percent==0||orbitGlow(surface,mode))return 0x00000000;
  int raw=lightCover(surface,mode,percent)?pastelBackground(surface):mode==2?background(surface):mix(background(surface),readable(accent),7);
  int alpha=Math.round((mode==2?255:201)*percent/100f);
  return (raw&0x00ffffff)|(alpha<<24);
 }
 public static int blendOver(int color,int beneath){
  return mix(beneath,color,Math.round((color>>>24)*100f/255));
 }
 public static int label(int accent){return mix(0xfff6f8fd,readable(accent),21);}

 public static boolean customSurface(int value){return (value>>>24)==255;}
 public static int surface(int i){return customSurface(i)?i:i<0||i>=SURFACES.length?0:i;}
 public static String surfaceName(int i){return customSurface(i)?"Custom "+hex(i):SURFACES[surface(i)];}
 private static int darkSurface(int color){
  int r=color>>16&255,g=color>>8&255,b=color&255,max=Math.max(r,Math.max(g,b));
  if(max<=34)return color;
  return 0xff000000|((r*34/max)<<16)|((g*34/max)<<8)|(b*34/max);
 }
 public static int background(int i){return customSurface(i)?darkSurface(i):BACKGROUNDS[surface(i)];}
 public static int card(int i){return customSurface(i)?mix(darkSurface(i),0xffffffff,6):CARDS[surface(i)];}
 public static int rule(int i){return customSurface(i)?mix(darkSurface(i),0xffffffff,13):RULES[surface(i)];}
 public static int preset(int color){
  for(int i=0;i<COLORS.length;i++)if(COLORS[i]==color)return i;
  return COLORS.length;
 }
 public static Integer parse(String value){
  final String hex=value==null?"":value.trim();
  if(!hex.matches("#?[0-9a-fA-F]{6}"))return null;
  return 0xff000000|Integer.parseInt(hex.charAt(0)=='#'?hex.substring(1):hex,16);
 }
 public static String hex(int color){return String.format(Locale.ROOT,"#%06X",color&0xffffff);}
 public static int readable(int color){
  // Keep text legible on the darkest panel and the lighter Graphite tile.
  color|=0xff000000;
  for(int percent=0;percent<=100;percent+=5){
   int option=mix(color,0xffffffff,percent);
   if(contrast(option,0xff282d38)>=5.0)return option;
  }
  return 0xffffffff;
 }
 public static int mix(int source,int toward,int percent){
  int keep=100-percent;
  return 0xff000000|((((source>>16&255)*keep+(toward>>16&255)*percent+50)/100)<<16)
   |((((source>>8&255)*keep+(toward>>8&255)*percent+50)/100)<<8)
   |(((source&255)*keep+(toward&255)*percent+50)/100);
 }
 static double contrast(int a,int b){
  double l1=luma(a),l2=luma(b);
  return (Math.max(l1,l2)+.05)/(Math.min(l1,l2)+.05);
 }
 private static double luma(int c){return .2126*channel(c>>16&255)+.7152*channel(c>>8&255)+.0722*channel(c&255);}
 private static double channel(int n){
  double c=n/255.0;return c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4);
 }
}
