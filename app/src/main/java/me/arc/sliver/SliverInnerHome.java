package me.arc.sliver;

import me.arc.sliver.nowbar.WidgetLiveMedia;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;


public final class SliverInnerHome extends Activity {
    private Map<String, ?> appearance;
    private DirectCoverOverlay launcher;
    private boolean openedApp;
    private boolean preview;
    private boolean resumed;
    private FrameLayout root;
    private Boolean statusHidden;
    private InnerSurface surface;
    private boolean watching;
    private final Runnable updateMedia=()->{if(resumed&&launcher!=null)launcher.updateMedia();};
    private final BroadcastReceiver packages = new BroadcastReceiver() { // from class: me.arc.sliver.SliverInnerHome.1
        @Override
        public void onReceive(Context context, Intent intent) {
            DirectCoverCatalog.invalidate(context);
            if (SliverInnerHome.this.launcher != null) {
                SliverInnerHome.this.launcher.refreshInstalledApps();
            }
        }
    };

    
     @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (!InnerSurface.main(this)) {
            finish();
            return;
        }
        this.preview = !getIntent().hasCategory("android.intent.category.HOME");
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        getWindow().setStatusBarColor(0);
        getWindow().setNavigationBarColor(0);
        FrameLayout frameLayout = new FrameLayout(this);
        this.root = frameLayout;
        setContentView(frameLayout);
        this.surface = new InnerSurface(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (this.root == null) {
            return;
        }
        IntentFilter intentFilter = new IntentFilter("android.intent.action.PACKAGE_ADDED");
        intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        intentFilter.addAction("android.intent.action.PACKAGE_REPLACED");
        intentFilter.addAction("android.intent.action.PACKAGE_CHANGED");
        intentFilter.addDataScheme("package");
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(this.packages, intentFilter, 4);
            } else {
                registerReceiver(this.packages, intentFilter);
            }
            this.watching = true;
        } catch (RuntimeException e) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (this.root == null || !InnerSurface.main(this)) {
            finish();
            return;
        }
        this.resumed = true;
        SharedPreferences sharedPreferences = this.surface.getSharedPreferences("sliver", 0);
        Map<String, ?> mapAppearance = appearance(sharedPreferences);
        if (this.launcher == null || !mapAppearance.equals(this.appearance)) {
            mount(sharedPreferences);
        } else if (this.launcher.getParent() == null) {
            this.root.addView(this.launcher, new FrameLayout.LayoutParams(-1, -1));
        }
        if (this.openedApp) {
            this.openedApp = false;
            this.launcher.resetForReturn();
        }
        WidgetLiveMedia.setInnerHost(this.surface, this.updateMedia, true);
        this.launcher.refreshVisibleContent();
        updateStatusBar();
    }

    private Map<String, ?> appearance(SharedPreferences sharedPreferences) {
        HashMap map = new HashMap();
        Map<String, ?> all = sharedPreferences.getAll();
        String[] strArr = {"theme_surface", "theme_accent", "theme_cover_backdrop", "theme_cover_opacity", "cover_clock_skin", "widget_clock_enabled", "widget_battery_mode", "widget_battery_inline", "cover_clock_dynamic_faces", "solar_arc_phase_dots", "solar_split_arc_size", "pins", "sliver_icon_pack", "inner_home_shared_icons", "inner_home_wallpaper", "inner_home_agenda", "inner_home_inline_alerts", "sliver_interface_font", "direct_cover_wallpaper_source", "direct_cover_photo_dim_enabled", "direct_cover_photo_strength", "direct_cover_widget_grid"};
        for (int i = 0; i < 22; i++) {
            String str = strArr[i];
            Object obj = all.get(str);
            if (obj != null) {
                map.put(str, obj);
            }
        }
        return map;
    }

    private void mount(SharedPreferences sharedPreferences) {
        DirectCoverOverlay directCoverOverlay = this.launcher;
        if (directCoverOverlay != null) {
            this.root.removeView(directCoverOverlay);
            this.launcher.dispose();
        }
        this.appearance = appearance(sharedPreferences);
        if (InnerSurface.systemWallpaper(sharedPreferences)) {
            getWindow().addFlags(1048576);
        } else {
            getWindow().clearFlags(1048576);
        }
        this.launcher = new DirectCoverOverlay(this.surface, new DirectCoverOverlay.Actions() { // from class: me.arc.sliver.SliverInnerHome.2
            @Override
            public void settings() {
                open(new Intent(SliverInnerHome.this, (Class<?>) InnerHomeSettings.class), null);
            }

            @Override
            public void samsungCover() {
            }

            @Override
            public void focusLost() {
            }

            @Override
            public void presentationChanged() {
                SliverInnerHome.this.updateStatusBar();
            }

            @Override
            public void open(Intent intent, String str) {
                SliverInnerHome.this.openInside(intent, str);
            }

            @Override
            public void openEvent(Intent intent) {
                SliverInnerHome.this.openInside(intent, null);
            }

            @Override
            public void openNotice(StatusBarNotification statusBarNotification) {
                SliverInnerHome.this.openNotification(statusBarNotification);
            }

            @Override
            public boolean privacy(boolean z) {
                if (z) {
                    SliverInnerHome.this.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
                    return true;
                }
                SliverInnerHome.this.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
                return true;
            }
        }, false);
        if (Build.VERSION.SDK_INT >= 30 && getWindow().getInsetsController() != null) {
            getWindow().getInsetsController().setSystemBarsAppearance(this.launcher.lightSurface() ? 24 : 0, 24);
        }
        this.root.addView(this.launcher, new FrameLayout.LayoutParams(-1, -1));
        this.launcher.requestFocus();
        this.launcher.requestApplyInsets();
    }

    
    public void updateStatusBar() {
        DirectCoverOverlay directCoverOverlay;
        if (!this.resumed || (directCoverOverlay = this.launcher) == null || this.surface == null) {
            return;
        }
        boolean z = false;
        if (directCoverOverlay.showingHomeSurface() && this.surface.getSharedPreferences("sliver", 0).getBoolean("inner_home_hide_status_bar", false)) {
            z = true;
        }
        Boolean bool = this.statusHidden;
        if (bool == null || bool.booleanValue() != z) {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController insetsController = getWindow().getInsetsController();
                if (insetsController == null) {
                    return;
                }
                if (z) {
                    insetsController.hide(WindowInsets.Type.statusBars());
                } else {
                    insetsController.show(WindowInsets.Type.statusBars());
                }
            } else {
                View decorView = getWindow().getDecorView();
                int systemUiVisibility = decorView.getSystemUiVisibility();
                decorView.setSystemUiVisibility(z ? systemUiVisibility | 4 : systemUiVisibility & (-5));
            }
            this.statusHidden = Boolean.valueOf(z);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            this.statusHidden = null;
            updateStatusBar();
        }
    }

    
    public void openInside(Intent intent, String str) {
        if (!this.resumed || !InnerSurface.main(this) || !LabNotifications.unlocked(this)) {
            return;
        }
        try {
            startActivity(intent);
            this.openedApp = str != null;
        } catch (RuntimeException e) {
            this.launcher.blocked("Couldn’t open this here. Try again.");
        }
    }

    
    public void openNotification(StatusBarNotification statusBarNotification) {
        if (!this.resumed || !InnerSurface.main(this) || !LabNotifications.unlocked(this)) {
            return;
        }
        StatusBarNotification statusBarNotificationFresh = LabNotifications.fresh(this, statusBarNotification);
        if (statusBarNotificationFresh == null) {
            this.launcher.blocked("Notification changed. Reopen it to continue.");
            return;
        }
        PendingIntent pendingIntent = statusBarNotificationFresh.getNotification().contentIntent;
        if (Objects.equals(pendingIntent, statusBarNotification.getNotification().contentIntent)) {
            if (pendingIntent != null && pendingIntent.isActivity() && statusBarNotificationFresh.getPackageName().equals(pendingIntent.getCreatorPackage())) {
                try {
                    pendingIntent.send();
                    this.openedApp = true;
                    return;
                } catch (PendingIntent.CanceledException e) {
                } catch (RuntimeException e2) {
                }
            }
            Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(statusBarNotificationFresh.getPackageName());
            if (launchIntentForPackage != null && launchIntentForPackage.getComponent() != null && statusBarNotificationFresh.getPackageName().equals(launchIntentForPackage.getComponent().getPackageName())) {
                openInside(launchIntentForPackage.addFlags(268435456), statusBarNotificationFresh.getPackageName());
            } else {
                this.launcher.blocked("This notification can’t open its app.");
            }
        }
    }

    @Override
    protected void onPause() {
        this.resumed = false;
        InnerSurface innerSurface = this.surface;
        if (innerSurface != null) {
            WidgetLiveMedia.setInnerHost(innerSurface, this.updateMedia, false);
        }
        DirectCoverOverlay directCoverOverlay = this.launcher;
        if (directCoverOverlay != null) {
            directCoverOverlay.closePrivatePanels();
        }
        super.onPause();
    }

    @Override
    protected void onStop() {
        DirectCoverOverlay directCoverOverlay = this.launcher;
        if (directCoverOverlay != null) {
            this.root.removeView(directCoverOverlay);
        }
        if (this.watching) {
            unregisterReceiver(this.packages);
            this.watching = false;
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        DirectCoverOverlay directCoverOverlay = this.launcher;
        if (directCoverOverlay != null) {
            directCoverOverlay.dispose();
        }
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        this.preview = !intent.hasCategory("android.intent.category.HOME");
        DirectCoverOverlay directCoverOverlay = this.launcher;
        if (directCoverOverlay != null) {
            directCoverOverlay.resetForReturn();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        DirectCoverOverlay directCoverOverlay;
        if (keyEvent.getKeyCode() == 4 && (directCoverOverlay = this.launcher) != null && directCoverOverlay.hasBackTarget() && this.launcher.dispatchKeyEvent(keyEvent)) {
            return true;
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    @Override
    public void onBackPressed() {
        DirectCoverOverlay directCoverOverlay = this.launcher;
        if ((directCoverOverlay == null || !directCoverOverlay.handleBack()) && this.preview) {
            super.onBackPressed();
        }
    }
}
