package me.arc.sliver.appearance;

import me.arc.sliver.R;

import android.content.Context;
import android.graphics.Typeface;
import android.widget.TextView;

public final class SliverFonts {
 public static final String PREF="sliver_interface_font";
 public static final int DEFAULT=0, MANROPE=1, SERIF=2, MONO=3, JAKARTA=4, FRAUNCES=5;
 public static final String[] NAMES={"Default", "Manrope", "Serif", "Monospace", "Plus Jakarta Sans", "Fraunces"};
 private SliverFonts(){}
 public static int valid(int x){return x>=DEFAULT&&x<NAMES.length?x:DEFAULT;}
 public static int choice(Context context){
  try{return valid(context.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt(PREF,DEFAULT));}
  catch(ClassCastException invalid){return DEFAULT;}
 }
 public static void apply(TextView view,int weight){apply(view,choice(view.getContext()),weight);}
 public static void apply(TextView view,int font,int weight){
  if(valid(font)==DEFAULT)return; // Preserve the existing face and weight.
  view.setTypeface(face(view.getContext(),font,weight));
 }
 public static Typeface face(Context context,int font,int weight){
  Typeface base;
  switch(valid(font)){
   case MANROPE:
    try{base=context.getResources().getFont(R.font.sliver_manrope);}
    catch(RuntimeException missing){base=Typeface.DEFAULT;}
    break;
   case JAKARTA:case FRAUNCES:
    try{base=context.getResources().getFont(font==JAKARTA?R.font.sliver_jakarta:R.font.sliver_fraunces);}
    catch(RuntimeException missing){base=Typeface.DEFAULT;}
    break;
   case SERIF:base=Typeface.SERIF;break;
   case MONO:base=Typeface.MONOSPACE;break;
   default:base=Typeface.DEFAULT;break;
  }
  return android.os.Build.VERSION.SDK_INT>=28?Typeface.create(base,weight,false)
     :Typeface.create(base,weight>=600?Typeface.BOLD:Typeface.NORMAL);
 }
}
