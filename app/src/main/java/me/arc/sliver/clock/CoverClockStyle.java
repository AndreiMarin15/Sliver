package me.arc.sliver.clock;

import me.arc.sliver.R;

/** The preview and the stock widget use exactly the same clock layouts. */
public final class CoverClockStyle {
 public static final int CLASSIC=0, SPLIT=1, FLIP=2, EDITORIAL=3, COMPACT=4, OUTLINE=5, TERMINAL=6, ANALOG=7, STACKED=8, BIG_DATE=9, LCD=10, TIMELINE=11, INDEX=12, LETTERPRESS=13, ETCH=14, SWEETHEART=15, TIARA=16, PIXEL_PRINCESS=17, MOONBEAM=18, POCKET_LCD=19, PIXEL_POSTCARD=20, GALLERY=21, SOLAR_ARC=22, LEDGER=23, SOLAR_SPLIT=24;
 public static final String[] NAMES={"Classic","Split weekday","Flip digits","Editorial","Compact","Outline","Terminal","Analog","Stacked","Big date","LCD","Timeline","Index","Letterpress","Etch","Sweetheart","Tiara","Pixel Princess","Moonbeam","Pocket LCD","Pixel Postcard","Gallery","Solar Arc","Ledger","Solar Split"};
 // Each preset supplies a real clock layout, not just a color swatch. Keep stable preset order.
 private static final int[] PRESET_CLOCKS={
  CLASSIC,OUTLINE,ANALOG,SPLIT,LETTERPRESS,OUTLINE,SWEETHEART,TIMELINE,INDEX,COMPACT,
  TIARA,MOONBEAM,PIXEL_PRINCESS,PIXEL_POSTCARD,POCKET_LCD,ETCH,
  EDITORIAL,LETTERPRESS,COMPACT,INDEX,BIG_DATE,TIMELINE,STACKED,
  TERMINAL,LCD,FLIP,PIXEL_POSTCARD,OUTLINE,SOLAR_ARC,ETCH,LEDGER,LETTERPRESS,ANALOG,TERMINAL,BIG_DATE,SWEETHEART,MOONBEAM,SOLAR_SPLIT,STACKED,TERMINAL,BIG_DATE,CLASSIC,SOLAR_SPLIT,LEDGER,EDITORIAL};
 public static int forTheme(int preset){return preset>=0&&preset<PRESET_CLOCKS.length?PRESET_CLOCKS[preset]:CLASSIC;}
 public static boolean known(int style){return style>=0&&style<NAMES.length;}
 private static final int[] LAYOUTS={R.layout.cover_home,R.layout.cover_home_split,
  R.layout.cover_home_flip,R.layout.cover_home_editorial,R.layout.cover_home_compact,
  R.layout.cover_home_outline,R.layout.cover_home_terminal,R.layout.cover_home_analog,
  R.layout.cover_home_stacked,R.layout.cover_home_big_date,R.layout.cover_home_lcd,R.layout.cover_home_timeline,
  R.layout.cover_home_index,R.layout.cover_home_letterpress,R.layout.cover_home_etch,
  R.layout.cover_home_sweetheart,R.layout.cover_home_tiara,R.layout.cover_home_pixel_princess,
  R.layout.cover_home_moonbeam,R.layout.cover_home_pocket_lcd,R.layout.cover_home_pixel_postcard,
  R.layout.cover_home_gallery,R.layout.cover_home_solar_arc,R.layout.cover_home_ledger,R.layout.cover_home_solar_split};
 private static final int[] NONE={};
 private static final int[] SPLIT_TEXT={R.id.widget_day_top_text,R.id.widget_day_bottom_text};
 private static final int[] SPLIT_TAPS={R.id.widget_day_top,R.id.widget_day_bottom};
 private static final int[] SOLAR_SPLIT_TAPS={R.id.widget_day_top,R.id.widget_day_bottom,R.id.widget_clock_solar_mark};
 public static boolean solar(int style){return style==SOLAR_ARC||style==SOLAR_SPLIT;}
 private static final int[] FLIP_MINUTES={R.id.widget_clock_minutes};
 private static final int[] ANALOG_TAPS={R.id.widget_analog_dial};
 private static final int[] STACK_MINUTES={R.id.widget_clock_stack_minutes};
 private static final int[] SWEETHEART_MARK={R.id.widget_heart_mark};
 private static final int[] TIARA_MARK={R.id.widget_tiara_mark};
 private CoverClockStyle(){}
 public static int valid(int style){return style>=0&&style<LAYOUTS.length?style:CLASSIC;}
 public static String name(int style){return NAMES[valid(style)];}
 public static int layout(int style){return LAYOUTS[valid(style)];}
 public static boolean isCoverLayout(int layout){for(int id:LAYOUTS)if(id==layout)return true;return false;}
 public static int[] tintExtras(int style){return (style==SPLIT||style==SOLAR_SPLIT)?SPLIT_TEXT:(style==FLIP||style==INDEX)?FLIP_MINUTES:style==STACKED?STACK_MINUTES:
   style==SWEETHEART?SWEETHEART_MARK:style==TIARA?TIARA_MARK:NONE;}
 public static int[] tapExtras(int style){return style==SOLAR_SPLIT?SOLAR_SPLIT_TAPS:style==SPLIT?SPLIT_TAPS:(style==FLIP||style==INDEX)?FLIP_MINUTES:style==ANALOG?ANALOG_TAPS:style==STACKED?STACK_MINUTES:NONE;}
}
