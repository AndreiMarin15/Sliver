package me.arc.sliver;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import java.util.List;

final class DirectCoverDiagnostics {
    static String details(Context context) {
        String strStatus = DirectCoverService.status();
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService(ActivityManager.class);
            if (activityManager == null) {
                return strStatus;
            }
            StringBuilder sb = new StringBuilder(strStatus);
            if (activityManager.isBackgroundRestricted()) {
                sb.append("\nAndroid background battery use: restricted");
            }
            if (Build.VERSION.SDK_INT >= 30) {
                appendExit(sb, activityManager, context.getPackageName());
            }
            return sb.toString();
        } catch (RuntimeException e) {
            return strStatus;
        }
    }

    private static void appendExit(StringBuilder text, ActivityManager manager, String pkg) {
        List<ApplicationExitInfo> exits=manager.getHistoricalProcessExitReasons(pkg,0,5);
        if(exits==null)return;
        for(ApplicationExitInfo exit:exits){
            if(exit==null||!pkg.equals(exit.getProcessName()))continue;
            long timestamp=exit.getTimestamp(), minutes=(System.currentTimeMillis()-timestamp)/60000;
            if(timestamp>0&&minutes>=0&&minutes<10080){
                String ago=minutes<1?"just now":minutes<60?minutes+" min ago":minutes<1440?(minutes/60)+" h ago":(minutes/1440)+" d ago";
                text.append("\nLast Android-recorded app exit: ").append(reason(exit.getReason())).append(" (").append(ago).append(")");
            }
            return;
        }
    }

    private static String reason(int i) {
        switch (i) {
            case 3:
                return "low memory";
            case 4:
            case 5:
                return "app crashed";
            case 6:
                return "app not responding";
            case 7:
            case 11:
            case 12:
            case 13:
            case 15:
            default:
                return "Android reason " + i;
            case 8:
                return "permission changed";
            case 9:
                return "Android resource limit";
            case 10:
                return "stopped via system controls";
            case 14:
                return "Android closed a cached process";
            case 16:
                return "app updated";
        }
    }

    private DirectCoverDiagnostics() {
    }
}
