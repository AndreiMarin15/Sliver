package me.arc.sliver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class DirectCoverBoot extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && "android.intent.action.BOOT_COMPLETED".equals(intent.getAction())) {
            DirectCoverStartup.resumeUpgrade(context);
        }
    }
}
