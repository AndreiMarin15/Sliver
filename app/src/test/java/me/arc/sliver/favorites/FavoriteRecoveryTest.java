package me.arc.sliver.favorites;

import me.arc.sliver.backup.BackupArchive;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class FavoriteRecoveryTest {
 private static void check(boolean value){if(!value)throw new AssertionError("Favorite recovery");}
 public static void main(String[] args)throws Exception {
  String left="demo.left/demo.left.Main", missing="demo.missing/demo.missing.Main", right="demo.right/demo.right.Main";
  String replacement="demo.new/demo.new.Main";
  String saved=String.join("\n",left,missing,right);
  ByteArrayOutputStream archive=new ByteArrayOutputStream();
  BackupArchive.write(archive,new BackupArchive.Data(Collections.singletonMap("pins",saved),Collections.emptyMap()));
  String restored=(String)BackupArchive.read(new ByteArrayInputStream(archive.toByteArray())).prefs.get("pins");
  List<String> ordered=new ArrayList<>(Arrays.asList(restored.split("\n")));
  check(FavoriteRecovery.missing(ordered,Arrays.asList(left,right)).equals(Collections.singletonList(missing)));
  check(ordered.equals(Arrays.asList(left,missing,right)));
  check(FavoriteRecovery.missing(ordered,Arrays.asList(left,missing,right)).isEmpty());
  check(FavoriteRecovery.watches(restored,"demo.missing"));
  check(!FavoriteRecovery.watches(restored,"demo.miss"));
  check(!FavoriteRecovery.replace(ordered,missing,"demo.right/demo.right.Other"));
  check(!FavoriteRecovery.replace(ordered,missing,"invalid"));
  check(FavoriteRecovery.replace(ordered,missing,replacement));
  check(ordered.equals(Arrays.asList(left,replacement,right)));
  check(!FavoriteRecovery.replace(ordered,missing,"demo.other/demo.other.Main"));
  check(ordered.remove(replacement)&&ordered.equals(Arrays.asList(left,right)));
  System.out.println("Backup round trip, missing slot, reinstall, replace, remove and event matching passed.");
 }
}
