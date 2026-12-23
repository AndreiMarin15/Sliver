package me.arc.sliver;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public final class DirectCoverUpgrade extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  if(i!=null&&Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))DirectCoverStartup.replaced(c);
 }
}
