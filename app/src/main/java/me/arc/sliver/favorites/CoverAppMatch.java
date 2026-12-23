package me.arc.sliver.favorites;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Precompute app fields once; rank name matches before optional user tags. */
public final class CoverAppMatch {
 public static final int TAG=6, NONE=7;
 private static final Pattern MARKS=Pattern.compile("\\p{M}+");
 private static final Pattern WORD_BREAK=Pattern.compile("[^\\p{L}\\p{N}]+");
 private static final Pattern SPACES=Pattern.compile("\\s+");
 public static String normalize(String s){
  return MARKS.matcher(Normalizer.normalize(s,Normalizer.Form.NFD)).replaceAll("").trim().toLowerCase(Locale.ROOT);
 }
 public static final class Query{
  public final String text,compact;
  final String[] words;
  final boolean tagOnly;
  public Query(String s){
   text=normalize(s);tagOnly=text.startsWith("#");
   words=words(text);compact=join(words);
  }
 }
 public final String label,compact,initials;
 final String[] words;
 public CoverAppMatch(String value){
  label=normalize(value);words=words(label);
  compact=join(words);
  StringBuilder out=new StringBuilder();
  for(String word:words)out.appendCodePoint(word.codePointAt(0));
  initials=out.toString();
 }
 private static String[] words(String s){
  String clean=WORD_BREAK.matcher(s).replaceAll(" ").trim();
  return clean.isEmpty()?new String[0]:SPACES.split(clean);
 }
 private static String join(String[] words){
  StringBuilder s=new StringBuilder();for(String w:words)s.append(w);return s.toString();
 }
 public int rank(Query q){
  if(q.tagOnly||q.text.isEmpty())return NONE;
  if(label.equals(q.text))return 0;
  if(label.startsWith(q.text))return 1;
  if(q.words.length>0){
   int matched=0;
   for(String word:words){
    if(word.startsWith(q.words[matched])&&++matched==q.words.length)return 2;
   }
   if(q.compact.length()>=2&&compact.startsWith(q.compact))return 3;
   if(q.compact.length()>=2&&initials.startsWith(q.compact))return 4;
  }
  return label.contains(q.text)?5:NONE;
 }
}
