package me.arc.sliver.appearance;

import me.arc.sliver.backup.BackupArchive;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.HashMap;

public final class SliverFontsTest {
 public static void main(String[] args)throws Exception{
  for(int i=0;i<SliverFonts.NAMES.length;i++)if(SliverFonts.valid(i)!=i)throw new AssertionError("font choice");
  if(SliverFonts.valid(-1)!=SliverFonts.DEFAULT||SliverFonts.valid(SliverFonts.NAMES.length)!=SliverFonts.DEFAULT)
   throw new AssertionError("safe fallback");
  if(!"Manrope".equals(SliverFonts.NAMES[SliverFonts.MANROPE]))throw new AssertionError("Manrope selection");
  HashMap<String,Object> prefs=new HashMap<>();
  prefs.put(SliverFonts.PREF,SliverFonts.MANROPE);
  ByteArrayOutputStream output=new ByteArrayOutputStream();
  BackupArchive.write(output,new BackupArchive.Data(prefs,Collections.<String,byte[]>emptyMap()));
  Object restored=BackupArchive.read(new ByteArrayInputStream(output.toByteArray())).prefs.get(SliverFonts.PREF);
  if(!Integer.valueOf(SliverFonts.MANROPE).equals(restored))throw new AssertionError("font backup");
 }
}
