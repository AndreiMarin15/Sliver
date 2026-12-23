package me.arc.sliver.appearance;

import java.util.ArrayList;

public final class ThemeLibrary {
 public static final String KEY="saved_sliver_themes";
 static final int MAX=8;
 public static final class Recipe {
  public final String name;
  public final int accent,surface,finish,opacity,clock,font,frost;
  public final String iconPack;
  public final boolean tint;
  public Recipe(String name,int accent,int surface,int finish,int opacity,boolean tint){
   this(name,accent,surface,finish,opacity,tint,-1);
  }
  public Recipe(String name,int accent,int surface,int finish,int opacity,boolean tint,int clock){
   this(name,accent,surface,finish,opacity,tint,clock,null,-1,-1);
  }
  public Recipe(String name,int accent,int surface,int finish,int opacity,boolean tint,int clock,String iconPack,int font,int frost){
   this.name=clean(name);this.accent=accent|0xff000000;this.surface=SliverTheme.surface(surface);
   this.finish=SliverTheme.finish(finish);this.opacity=SliverTheme.opacity(opacity);this.tint=tint;
   this.clock=clock<0?-1:clock;
   this.iconPack=iconPack!=null&&iconPack.matches("[a-zA-Z0-9_.]{0,255}")?iconPack:null;
   this.font=font<0?-1:SliverFonts.valid(font);this.frost=frost<0?-1:CoverPanelOpacity.clamp(frost);
  }
 }
 public static String clean(String name){
  String n=name==null?"":name.replaceAll("[\\p{Cc}|]+"," ").trim().replaceAll(" +"," ");
  return n.codePointCount(0,n.length())>28?n.substring(0,n.offsetByCodePoints(0,28)):n;
 }
 public static ArrayList<Recipe> read(String text){
  ArrayList<Recipe> out=new ArrayList<>();
  for(String line:text.split("\n")){
   String[] values=line.split("\\|",-1);
   if(values.length!=6&&values.length!=7&&values.length!=10)continue;
   int clock=-1;
   if(values.length>=7)try{clock=Integer.parseInt(values[6]);}catch(NumberFormatException ignored){}
   try{
    Recipe x=new Recipe(values[0],Integer.parseInt(values[1]),Integer.parseInt(values[2]),Integer.parseInt(values[3]),Integer.parseInt(values[4]),"1".equals(values[5]),clock,
     values.length==10?values[7]:null,values.length==10?Integer.parseInt(values[8]):-1,values.length==10?Integer.parseInt(values[9]):-1);
    if(!x.name.isEmpty())save(out,x);
   }catch(NumberFormatException ignored){}
  }
  return out;
 }
 public static boolean save(ArrayList<Recipe> recipes,Recipe x){
  if(x.name.isEmpty())return false;
  for(int i=0;i<recipes.size();i++)if(recipes.get(i).name.equalsIgnoreCase(x.name)){recipes.set(i,x);return true;}
  if(recipes.size()>=MAX)return false;
  recipes.add(x);return true;
 }
 public static String write(ArrayList<Recipe> recipes){
  StringBuilder out=new StringBuilder();
  for(Recipe r:recipes){
   out.append(r.name).append('|').append(r.accent).append('|').append(r.surface).append('|').append(r.finish).append('|').append(r.opacity).append('|').append(r.tint?'1':'0');
   if(r.clock>=0||r.iconPack!=null)out.append('|').append(r.clock);
   if(r.iconPack!=null)out.append('|').append(r.iconPack).append('|').append(r.font).append('|').append(r.frost);
   out.append('\n');
  }
  return out.toString();
 }
}
