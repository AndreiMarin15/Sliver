package me.arc.sliver;

/** Original Sliver looks inspired by platform design, not vendor assets or OS themes. */
final class PhoneEditions {
 static final int FIRST_PRESET=38,FIRST_SURFACE=39;
 static final String PREFIX="sliver.builtin.";
 static final String[] IDS={PREFIX+"orbit",PREFIX+"dot",PREFIX+"you",PREFIX+"glass"};
 static final String[] ICONS={"Orbit squircle","Dot monochrome","You circles","Glass tiles"};
 static final String[] CAPTIONS={"One UI inspired · blue curves and adaptive squircles",
  "Nothing OS inspired · dot grid and monochrome discs","Pixel inspired · lavender geometry and accent-tinted circles",
  "iOS inspired · layered glass and colorful rounded tiles"};
 static final int[] FONTS={SliverFonts.MANROPE,SliverFonts.MONO,SliverFonts.DEFAULT,SliverFonts.MANROPE},
  FROST={22,6,14,48};
 static final int[] ART={R.drawable.phone_orbit,R.drawable.phone_dot,R.drawable.phone_you,R.drawable.phone_glass};
 static int preset(int i){return bounded(i-FIRST_PRESET);}
 static int surface(int i){return bounded(i-FIRST_SURFACE);}
 static int icon(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return i;return -1;}
 private static int bounded(int i){return i>=0&&i<IDS.length?i:-1;}
 static int sheetRadius(int edition,int fallback){
  return edition==0?27:edition==1?14:edition==2?28:edition==3?30:fallback;
 }
 static int sheetRadius(android.content.Context context,int fallback){
  int surface=context.getSharedPreferences("sliver",android.content.Context.MODE_PRIVATE).getInt(SliverTheme.SURFACE_KEY,0);
  return sheetRadius(surface(surface),fallback);
 }
 static String iconName(String id){int i=icon(id);return i<0?"":ICONS[i]+" · built in";}
 private PhoneEditions(){}
}
