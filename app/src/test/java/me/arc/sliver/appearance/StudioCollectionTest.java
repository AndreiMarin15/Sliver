package me.arc.sliver.appearance;

public final class StudioCollectionTest {
 public static void main(String[] args){
  String[] expected={"Quiet Tide","Inkline","Orchid Paper"};
  for(int n=0;n<expected.length;n++){
   int id=SliverTheme.STUDIO_FIRST+n;
   if(!expected[n].equals(SliverTheme.THEMES[id])||!SliverTheme.showInCollection(id,"Studio Collection"))throw new AssertionError("collection");
   int tint=SliverTheme.COLORS[SliverTheme.THEME_ACCENT[id]],surface=SliverTheme.THEME_SURFACE[id];
   ScrubPalette p=ScrubPalette.resolve(surface,tint,SliverTheme.THEME_COVER[id],100,true);
   if(p.light!=(n==2))throw new AssertionError("intentional palette");
   for(int ink:new int[]{p.ink,p.dim,p.accent,p.clock})if(SliverTheme.contrast(ink,p.base)<4.5)throw new AssertionError("contrast");
   if(!DirectCoverWallpapers.art(8+n))throw new AssertionError("wallpaper");
  }
  for(int id:new int[]{13,18,28})if(!SliverTheme.showInCollection(id,"Archived")||SliverTheme.showInCollection(id,"All"))
   throw new AssertionError("archive filtering");
  if(SliverTheme.archived(SliverTheme.CREAM_PRESET)||SliverTheme.archived(SliverTheme.PIXEL_PRESET))throw new AssertionError("do not archive preferred themes");
  if(SliverFonts.valid(SliverFonts.JAKARTA)!=SliverFonts.JAKARTA||SliverFonts.valid(SliverFonts.FRAUNCES)!=SliverFonts.FRAUNCES)
   throw new AssertionError("stable font IDs");
 }
}
