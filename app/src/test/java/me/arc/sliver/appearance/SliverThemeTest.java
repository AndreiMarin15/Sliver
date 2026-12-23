package me.arc.sliver.appearance;
final class SliverThemeTest {
 private static void want(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] args){
  want(SliverTheme.parse("a6C7ff")==0xffa6c7ff);
  want(SliverTheme.parse(" #000000 ")==0xff000000);
  want(SliverTheme.parse("#ABC")==null&&SliverTheme.parse("red")==null&&SliverTheme.parse("00112233")==null);
  want(SliverTheme.hex(0xffc5d4e8).equals("#C5D4E8"));
  want(SliverTheme.readable(SliverTheme.SILVER)==SliverTheme.SILVER);
  for(int color:new int[]{0xff000000,0xff0000ff,0xff18140f,0xff259235,0xfffff800}){
   int output=SliverTheme.readable(color);
   want(SliverTheme.contrast(output,0xff282d38)>=5);
   want((output>>>24)==255);
  }
  want(SliverTheme.preset(SliverTheme.SILVER)==0&&SliverTheme.preset(0xff000000)==SliverTheme.COLORS.length);
  want(SliverTheme.background(2)==0xff000000&&SliverTheme.surface(SliverTheme.SURFACES.length)==0);
  want(SliverTheme.backdrop(0,SliverTheme.SILVER,0)==0);
  want(SliverTheme.blendOver(0,0xff223344)==0xff223344);
  for(int i=0;i<SliverTheme.THEMES.length;i++){
   int a=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[i]],s=SliverTheme.THEME_SURFACE[i],m=SliverTheme.THEME_COVER[i];
   int cover=SliverTheme.blendOver(SliverTheme.backdrop(s,a,m),0xff263549);
   want(SliverTheme.contrast(SliverTheme.readable(a),SliverTheme.card(s))>5);
   if(SliverTheme.wallpaperBlend(s,m)){
    int floor=s==SliverTheme.CREAM_SURFACE?SliverTheme.CREAM_WALLPAPER_FLOOR:SliverTheme.MAUVE_WALLPAPER_FLOOR;
    want(SliverTheme.backdrop(s,a,m)==0);
    want(SliverTheme.pixelArt(s,m,100));
    want(SliverTheme.contrast(SliverTheme.coverAccent(a,s,m,100),floor)>=5);
    want(SliverTheme.contrast(SliverTheme.coverInk(s),floor)>=5);
    want(SliverTheme.contrast(SliverTheme.clockAccent(a,s,m,100),floor)>=4.5);
    want(ScrubPalette.resolve(s,a,m,100,true).base==SliverTheme.pastelBackground(s));
   }else if(SliverTheme.lightCover(s,m,100)){
    want(cover==SliverTheme.pastelBackground(s));
    for(int opacity=72;opacity<=100;opacity++){
     int darkest=SliverTheme.blendOver(SliverTheme.backdrop(s,a,m,opacity),0xff000000);
     want(SliverTheme.contrast(SliverTheme.coverAccent(a,s,m,opacity),darkest)>=5);
     want(SliverTheme.contrast(SliverTheme.coverInk(s),darkest)>=5);
     int clock=SliverTheme.clockAccent(SliverTheme.coverAccent(a,s,m,opacity),s,m,opacity);
     want(SliverTheme.contrast(clock,darkest)>=4.5);
    }
    want(SliverTheme.backdrop(s,a,0,100)==0);
   }else{
    want(SliverTheme.contrast(SliverTheme.label(a),cover)>5);
    if(m==2)want(cover==SliverTheme.background(s));
   }
  }
  want(SliverTheme.pixelArt(SliverTheme.PIXEL_SURFACE,2,92));
  want(!SliverTheme.pixelArt(SliverTheme.PIXEL_SURFACE,0,92));
  want(SliverTheme.clockAccent(SliverTheme.SILVER,2,0,100)==0xffffffff);
  want(SliverTheme.clockAccent(0xffffabc9,2,2,100)==0xffffffff);
  want(SliverTheme.clockAccent(SliverTheme.SILVER,1,0,100)==SliverTheme.SILVER);
  want(SliverTheme.pixelArt(SliverTheme.STRAWBERRY_SURFACE,2,92));
  want(!SliverTheme.pixelArt(SliverTheme.STRAWBERRY_SURFACE,0,92));
  want(SliverTheme.creamGradient(SliverTheme.CREAM_SURFACE,1));
  want(SliverTheme.creamGradient(SliverTheme.CREAM_SURFACE,2));
  want(!SliverTheme.creamGradient(SliverTheme.CREAM_SURFACE,0));
  want(SliverTheme.creamGradientAlpha(1,100)==201&&SliverTheme.creamGradientAlpha(2,100)==255);
  int orbit=SliverTheme.THEME_SURFACE[SliverTheme.ORBIT_PRESET];
  int orbitAccent=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[SliverTheme.ORBIT_PRESET]];
  want(SliverTheme.background(orbit)==0xff000000);
  want(SliverTheme.THEME_COVER[SliverTheme.ORBIT_PRESET]==1&&SliverTheme.backdrop(orbit,orbitAccent,0)==0);
  want(SliverTheme.orbitGlow(orbit,1)&&!SliverTheme.orbitGlow(orbit,0)&&!SliverTheme.orbitGlow(orbit,SliverTheme.PHOTO));
  want(SliverTheme.backdrop(orbit,orbitAccent,1,76)==0&&SliverTheme.orbitAlpha(76)==194);
  want(SliverTheme.clockAccent(orbitAccent,orbit,0,100)==0xffffffff);
  want(SliverTheme.contrast(orbitAccent,SliverTheme.card(orbit))>=7);
  want(!SliverTheme.pixelArt(orbit,0,100));
  // Legacy catalog sizes remain valid; optional Cover Editions are appended.
  int count=SliverTheme.THEMES.length;
  want(count==28||count==31||count==35||count==38||count==42||count==45);
  if(count>=31){
   String[] charcoal={"Carbon Trace","Graphite Glass","Soft Slate"};
   for(int i=0;i<charcoal.length;i++){
    int preset=28+i;
    want(SliverTheme.THEMES[preset].equals(charcoal[i]));
    want(SliverTheme.family(preset).equals("Charcoal"));
    want(SliverTheme.whiteClock(SliverTheme.THEME_SURFACE[preset]));
   }
  }
  want(SliverTheme.NAMES.length==SliverTheme.COLORS.length+1);
  want(SliverTheme.THEME_ACCENT.length==SliverTheme.THEMES.length);
  want(SliverTheme.THEME_SURFACE.length==SliverTheme.THEMES.length);
  want(SliverTheme.THEME_COVER.length==SliverTheme.THEMES.length);
  java.util.Set<Integer> colors=new java.util.HashSet<>();
  for(int color:SliverTheme.COLORS)want(colors.add(color));
  java.util.Set<String> families=new java.util.HashSet<>();
  for(int i=0;i<SliverTheme.THEMES.length;i++){
   String family=SliverTheme.family(i);
   want(!family.equals("Other"));families.add(family);
   int s=SliverTheme.THEME_SURFACE[i];
   want(s>=0&&s<SliverTheme.SURFACES.length);
   want((SliverTheme.card(s)>>>24)==255&&(SliverTheme.rule(s)>>>24)==255);
  }
  want(families.equals(new java.util.HashSet<String>(java.util.Arrays.asList(SliverTheme.THEME_FAMILIES))));
  want(SliverTheme.family(-1).equals("Other")&&SliverTheme.family(1000).equals("Other"));
  want(SliverTheme.family(SliverTheme.ORBIT_PRESET).equals("Minimal"));
  want(SliverTheme.family(27).equals("High contrast"));
  want(SliverTheme.contrast(SliverTheme.COLORS[SliverTheme.THEME_ACCENT[27]],SliverTheme.card(SliverTheme.THEME_SURFACE[27]))>=12);
  System.out.println("Theme color parsing, readable accents, preset families and panel contrast tests passed.");
 }
}
