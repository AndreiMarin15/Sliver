package me.arc.sliver.navigation;

import me.arc.sliver.R;

/** Visually identical roots with distinct IDs; partial updates target the published root. */
public final class CoverReturnLayouts {
 private CoverReturnLayouts(){}
 private static final int[] NORMAL={R.layout.cover_home,R.layout.cover_home_analog,R.layout.cover_home_big_date,R.layout.cover_home_compact,R.layout.cover_home_editorial,R.layout.cover_home_etch,R.layout.cover_home_flip,R.layout.cover_home_gallery,R.layout.cover_home_index,R.layout.cover_home_lcd,R.layout.cover_home_ledger,R.layout.cover_home_letterpress,R.layout.cover_home_moonbeam,R.layout.cover_home_outline,R.layout.cover_home_pixel_postcard,R.layout.cover_home_pixel_princess,R.layout.cover_home_pocket_lcd,R.layout.cover_home_solar_arc,R.layout.cover_home_solar_split,R.layout.cover_home_split,R.layout.cover_home_stacked,R.layout.cover_home_sweetheart,R.layout.cover_home_terminal,R.layout.cover_home_tiara,R.layout.cover_home_timeline};
 private static final int[] FRESH={R.layout.cover_home_return,R.layout.cover_home_analog_return,R.layout.cover_home_big_date_return,R.layout.cover_home_compact_return,R.layout.cover_home_editorial_return,R.layout.cover_home_etch_return,R.layout.cover_home_flip_return,R.layout.cover_home_gallery_return,R.layout.cover_home_index_return,R.layout.cover_home_lcd_return,R.layout.cover_home_ledger_return,R.layout.cover_home_letterpress_return,R.layout.cover_home_moonbeam_return,R.layout.cover_home_outline_return,R.layout.cover_home_pixel_postcard_return,R.layout.cover_home_pixel_princess_return,R.layout.cover_home_pocket_lcd_return,R.layout.cover_home_solar_arc_return,R.layout.cover_home_solar_split_return,R.layout.cover_home_split_return,R.layout.cover_home_stacked_return,R.layout.cover_home_sweetheart_return,R.layout.cover_home_terminal_return,R.layout.cover_home_tiara_return,R.layout.cover_home_timeline_return};
 public static int fresh(int layout){
  for(int i=0;i<NORMAL.length;i++)if(layout==NORMAL[i])return FRESH[i];
  return layout;
 }
 public static int logical(int layout){
  for(int i=0;i<FRESH.length;i++)if(layout==FRESH[i])return NORMAL[i];
  return layout;
 }
}
