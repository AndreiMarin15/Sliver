package me.arc.sliver.navigation;

/** Enabled shortcuts stay visible; crowded covers use tighter Favorite rows. */
public final class CoverDockPolicy {
 public static final String KEY="direct_cover_shortcuts";
 public static final boolean DEFAULT=true;
 public static final String SLOTS="direct_cover_shortcut_slots";
 public enum Shortcut { SEARCH, NOTIFICATIONS, APPS, FAVORITES, AGENDA, NOTE, WALLPAPER, SETTINGS, NONE }
 static Shortcut[] defaults(){return new Shortcut[]{Shortcut.SEARCH,Shortcut.NOTIFICATIONS,Shortcut.APPS};}
 public static Shortcut[] read(String stored){
  Shortcut[] slots=defaults();
  if(stored==null)return slots;
  String[] fields=stored.split(",",-1);
  if(fields.length!=slots.length)return slots;
  java.util.EnumSet<Shortcut> used=java.util.EnumSet.noneOf(Shortcut.class);
  for(int i=0;i<slots.length;i++){
   try{slots[i]=Shortcut.valueOf(fields[i]);}catch(IllegalArgumentException invalid){slots[i]=Shortcut.NONE;}
   if(slots[i]!=Shortcut.NONE&&!used.add(slots[i]))slots[i]=Shortcut.NONE;
  }
  return slots;
 }
 public static String encode(Shortcut[] slots){return slots[0].name()+","+slots[1].name()+","+slots[2].name();}
 public static void assign(Shortcut[] slots,int index,Shortcut shortcut){
  if(shortcut!=Shortcut.NONE)for(int i=0;i<slots.length;i++)if(i!=index&&slots[i]==shortcut)slots[i]=slots[index];
  slots[index]=shortcut;
 }
 public static boolean launcherSurface(boolean favorites,boolean allApps,boolean searching){
  return !searching&&(favorites||allApps);
 }
 public static int railBottom(int original,int outerBottom,int railTop,int dockBottom,int dockHeight,int clearance){
  return Math.max(1,Math.min(original,outerBottom-railTop-dockBottom-dockHeight-clearance));
 }
 public static boolean show(boolean enabled,boolean favoritesHome,int safeWidth,int dockWidth){
  return enabled&&favoritesHome&&safeWidth>=dockWidth;
 }
 public static int fitMinimum(int viewport,int count,int standardMinimum,int compactMinimum){
  if(count<=0||viewport<=0)return standardMinimum;
  return Math.max(compactMinimum,Math.min(standardMinimum,viewport/count));
 }
 // Ignore opposite-side cutouts, but leave the camera alone when it intersects a button.
 public static boolean overlaps(int start,int end,int boundStart,int boundEnd){
  return start<end&&boundStart<boundEnd&&start<boundEnd&&boundStart<end;
 }
 public static int bottom(int minimumGap,int mandatoryGestures,int tappableSystem,int localCamera,int ime){
  return Math.max(minimumGap,Math.max(Math.max(mandatoryGestures,tappableSystem),Math.max(localCamera,ime)));
 }
 private CoverDockPolicy(){}
}
