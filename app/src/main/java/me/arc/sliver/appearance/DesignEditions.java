package me.arc.sliver.appearance;

import me.arc.sliver.R;

public final class DesignEditions {
 static final int BROADSHEET=32,FIELD_NOTES=33,BLUEPRINT=34,AFTER_HOURS=35;
 public static final int FIRST_PRESET=31,COVER_FIRST_PRESET=35;
 static final int ROSEWATER=36,LILAC_KEEPSAKE=37,MOON_SATIN=38,ORCHID_PAPER=45;
 private DesignEditions(){}
 static boolean coverEdition(int surface){return (surface>=ROSEWATER&&surface<=MOON_SATIN)||PhoneEditions.surface(surface)>=0||surface==ORCHID_PAPER;}
 public static boolean paper(int surface){return surface==BROADSHEET||surface==FIELD_NOTES||surface==ROSEWATER||surface==LILAC_KEEPSAKE||PhoneEditions.surface(surface)==2||surface==ORCHID_PAPER;}
 static int paperColor(int surface){return surface==ORCHID_PAPER?0xfff3e8f3:PhoneEditions.surface(surface)==2?0xffebe5fb:surface==ROSEWATER?0xffffebe6:surface==LILAC_KEEPSAKE?0xffefe8f6:surface==FIELD_NOTES?0xffe5eddf:0xfff4ebda;}
 static int paperInk(int surface){return surface==ORCHID_PAPER?0xff321e3c:PhoneEditions.surface(surface)==2?0xff261a42:surface==ROSEWATER?0xff482332:surface==LILAC_KEEPSAKE?0xff372d49:surface==FIELD_NOTES?0xff192c20:0xff2d2017;}
 public static int artwork(int surface,int finish,int opacity){
  if(finish!=2||opacity<72)return 0;
  int phone=PhoneEditions.surface(surface);if(phone>=0)return PhoneEditions.ART[phone];
  switch(surface){
   case BROADSHEET:return R.drawable.edition_broadsheet;
   case FIELD_NOTES:return R.drawable.edition_field_notes;
   case BLUEPRINT:return R.drawable.edition_blueprint;
   case AFTER_HOURS:return R.drawable.edition_after_hours;
   case ROSEWATER:return R.drawable.edition_rosewater;
   case LILAC_KEEPSAKE:return R.drawable.edition_lilac_keepsake;
   case MOON_SATIN:return R.drawable.edition_moon_satin;
   default:return 0;
  }
 }
 public static String caption(int preset){
  if(SliverTheme.studio(preset)){
   return preset==42?"Sea-glass ink · Solar Split":preset==43?"Warm graphite · Ledger":"Soft lilac paper · Editorial";
  }
  int phone=PhoneEditions.preset(preset);if(phone>=0)return PhoneEditions.CAPTIONS[phone];
  switch(preset-FIRST_PRESET){
   case 0:return "Editorial serif · cream newsprint";
   case 1:return "Analog clock · botanical ink";
   case 2:return "Monospace clock · drafting grid";
   case 3:return "Big date · club-poster color";
   case 4:return "Warm cream · muted ribbons";
   case 5:return "Soft lilac · keepsake frame";
   case 6:return "Moon silver · satin graphite";
   default:return "";
  }
 }
}
