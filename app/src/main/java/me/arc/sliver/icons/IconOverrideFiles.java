package me.arc.sliver.icons;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only Sliver's private, component-hashed override assets and their AtomicFile sidecars. */
public final class IconOverrideFiles {
 private static final Pattern NAME=Pattern.compile("(cover-icon-[a-f0-9]{64}\\.png)(?:\\.new|\\.bak)?");
 public static final class Result {
  public final int cleared,remaining;
  Result(int cleared,int remaining){this.cleared=cleared;this.remaining=remaining;}
  public boolean success(){return remaining==0;}
 }
 private static Map<String,ArrayList<File>> groups(File directory){
  if(directory==null)return null;
  File[] files=directory.listFiles();
  if(files==null)return null;
  Map<String,ArrayList<File>> groups=new LinkedHashMap<>();
  for(File entry:files){
   Matcher m=NAME.matcher(entry.getName());
   if(!m.matches()||!Files.isRegularFile(entry.toPath(),LinkOption.NOFOLLOW_LINKS))continue;
   ArrayList<File> parts=groups.get(m.group(1));
   if(parts==null){parts=new ArrayList<>();groups.put(m.group(1),parts);}
   parts.add(entry);
  }
  return groups;
 }
 static int count(File directory){
  Map<String,ArrayList<File>> all=groups(directory);
  return all==null?-1:all.size();
 }
 static Result clear(File directory){
  Map<String,ArrayList<File>> all=groups(directory);
  if(all==null)return new Result(0,-1);
  int cleared=0,remaining=0;
  for(Map.Entry<String,ArrayList<File>> group:all.entrySet()){
   boolean done=true;
   for(File entry:group.getValue()){
    // Missing already means reset; never traverse subdirectories or follow symlinks.
    if(Files.isRegularFile(entry.toPath(),LinkOption.NOFOLLOW_LINKS)&&!entry.delete()
        &&Files.isRegularFile(entry.toPath(),LinkOption.NOFOLLOW_LINKS))done=false;
   }
   if(done)cleared++;
   else remaining++;
  }
  return new Result(cleared,remaining);
 }
 private IconOverrideFiles(){}
}
