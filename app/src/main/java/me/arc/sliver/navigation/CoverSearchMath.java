package me.arc.sliver.navigation;
import java.math.*;
public final class CoverSearchMath {
 private static final MathContext MC=MathContext.DECIMAL64;
 public static String answer(String value){
  if(value==null||value.length()>90)return null;
  String raw=value.trim().replace('×','*').replace('÷','/').replace('−','-');
  boolean force=raw.startsWith("=");if(force)raw=raw.substring(1).trim();
  if(raw.isEmpty()||!raw.matches("[0-9.() +*/%^-]+")||(!force&&!raw.substring(1).matches(".*[+*/%^()-].*")))return null;
  try{
   CoverSearchMath p=new CoverSearchMath(raw);BigDecimal n=p.sum().stripTrailingZeros();p.skip();
   return p.i==raw.length()?(n.scale()>-13&&n.scale()<18?n.toPlainString():n.toString()):null;
  }catch(IllegalArgumentException|ArithmeticException bad){return null;}
 }
 private final String s; private int i;
 private CoverSearchMath(String s){this.s=s;}
 private void skip(){while(i<s.length()&&s.charAt(i)==' ')i++;}
 private boolean take(char c){skip();if(i>=s.length()||s.charAt(i)!=c)return false;i++;return true;}
 private BigDecimal sum(){
  BigDecimal x=product();
  for(;;){if(take('+'))x=x.add(product(),MC);else if(take('-'))x=x.subtract(product(),MC);else return x;}
 }
 private BigDecimal product(){
  BigDecimal x=unit();
  for(;;){if(take('*'))x=x.multiply(unit(),MC);else if(take('/'))x=x.divide(unit(),MC);else return x;}
 }
 private BigDecimal unit(){
  if(take('+'))return unit();
  if(take('-'))return unit().negate(MC);
  BigDecimal x;
  if(take('(')){x=sum();if(!take(')'))throw new IllegalArgumentException();}
  else{
   skip();int start=i;
   while(i<s.length()&&((s.charAt(i)>='0'&&s.charAt(i)<='9')||s.charAt(i)=='.'))i++;
   x=new BigDecimal(s.substring(start,i),MC);
  }
  while(take('%'))x=x.movePointLeft(2);
  if(take('^')){int exp=unit().intValueExact();if(Math.abs((long)exp)>99||Math.abs((long)x.scale())>9999)throw new ArithmeticException();x=x.pow(exp,MC);}
  return x;
 }
}
