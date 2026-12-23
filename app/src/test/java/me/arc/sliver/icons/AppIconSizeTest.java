package me.arc.sliver.icons;

import me.arc.sliver.backup.BackupArchive;
import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Collections;
import java.io.*;
final class AppIconSizeTest {
 static void same(int want,int actual){if(want!=actual)throw new AssertionError(want+" != "+actual);}
 public static void main(String[] argv)throws Exception {
  final HashMap<String,Integer> values=new HashMap<>();
  SharedPreferences p=(SharedPreferences)Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),
   new Class[]{SharedPreferences.class},new java.lang.reflect.InvocationHandler(){
    public Object invoke(Object instance,java.lang.reflect.Method m,Object[] a){
     if("contains".equals(m.getName()))return values.containsKey(a[0]);
     if("getInt".equals(m.getName()))return values.containsKey(a[0])?values.get(a[0]):a[1];
     throw new UnsupportedOperationException(m.getName());
    }
   });
  same(60,AppIconSize.percent(Integer.MIN_VALUE));same(140,AppIconSize.percent(Integer.MAX_VALUE));
  same(85,AppIconSize.percent(83));same(17,AppIconSize.dp(60));same(39,AppIconSize.dp(140));
  same(28,AppIconSize.favorite(p));same(100,AppIconSize.initial(p));same(25,AppIconSize.view(p,25));
  values.put(FavoriteIcons.KEY,2);
  same(34,AppIconSize.favorite(p));same(120,AppIconSize.initial(p));same(32,AppIconSize.view(p,32));
  values.put(AppIconSize.KEY,85);
  same(24,AppIconSize.favorite(p));same(24,AppIconSize.view(p,32));same(24,AppIconSize.view(p,25));same(85,AppIconSize.initial(p));
  same(38,AppIconSize.row(38,24));same(43,AppIconSize.row(38,39));
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  BackupArchive.write(buffer,new BackupArchive.Data(Collections.<String,Object>singletonMap(AppIconSize.KEY,85),Collections.<String,byte[]>emptyMap()));
  same(85,(Integer)BackupArchive.read(new ByteArrayInputStream(buffer.toByteArray())).prefs.get(AppIconSize.KEY));
  System.out.println("Global size, clamping, retained legacy Favorites, row bounds, and backup round-trip passed.");
 }
}
