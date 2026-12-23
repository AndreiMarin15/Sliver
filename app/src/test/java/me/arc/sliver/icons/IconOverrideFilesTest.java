package me.arc.sliver.icons;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
final class IconOverrideFilesTest {
 static void eq(int wanted,int actual){if(wanted!=actual)throw new AssertionError(wanted+" != "+actual);}
 static String name(char value){
  StringBuilder id=new StringBuilder("cover-icon-");
  for(int i=0;i<64;i++)id.append(value);
  return id+".png";
 }
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("sliver-icon-reset");
  try{
   eq(0,IconOverrideFiles.count(dir.toFile()));
   eq(-1,IconOverrideFiles.count(dir.resolve("not_a_directory").toFile()));
   byte[] bytes="test".getBytes(StandardCharsets.UTF_8);
   Path a=dir.resolve(name('a')), b=dir.resolve(name('b')), c=dir.resolve(name('c'));
   Files.write(a,bytes); Files.write(dir.resolve(name('a')+".bak"),bytes);
   Files.write(b,bytes); Files.write(dir.resolve(name('b')+".new"),bytes);
   Files.write(dir.resolve(name('d')+".new"),bytes); // orphaned AtomicFile staging asset
   Path wallpaper=Files.write(dir.resolve("sliver-widget-photo.png"),bytes);
   Path malformed=Files.write(dir.resolve("cover-icon-incorrect.png"),bytes);
   Path prefs=Files.write(dir.resolve("sliver.xml"),bytes);
   Files.createDirectory(c);Path child=Files.write(c.resolve(name('9')),bytes);
   Path link=dir.resolve(name('e'));Files.createSymbolicLink(link,wallpaper);
   eq(3,IconOverrideFiles.count(dir.toFile()));
   IconOverrideFiles.Result result=IconOverrideFiles.clear(dir.toFile());
   eq(3,result.cleared);eq(0,result.remaining);eq(0,IconOverrideFiles.count(dir.toFile()));
   if(!result.success()||Files.exists(a)||Files.exists(b)||!Files.exists(wallpaper)
       ||!Files.exists(prefs)||!Files.exists(malformed)||!Files.isSymbolicLink(link)||!Files.exists(child))
    throw new AssertionError("Reset scope incorrect");
   eq(0,IconOverrideFiles.clear(dir.toFile()).cleared);
   System.out.println("Scoped app-icon reset passed: sidecars, stale images, unrelated files and idempotence.");
  }finally{
   try(java.util.stream.Stream<Path> files=Files.walk(dir)){
    files.sorted(Comparator.reverseOrder()).forEach(new java.util.function.Consumer<Path>(){public void accept(Path p){try{Files.delete(p);}catch(Exception ignored){}}});
   }
  }
 }
}
