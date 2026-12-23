package me.arc.sliver;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.WindowManager;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;


public final class InnerSurface extends ContextWrapper {
    static final String EXTRA = "me.arc.sliver.INNER_SURFACE";
    static final String PREFIX = "inner_surface.";
    public static final int WIDGET_HOST = 5822;
    private final Profile profile;

    InnerSurface(Context context) {
        super(context);
        this.profile = new Profile(context.getSharedPreferences("sliver", 0));
    }

    public static boolean is(Context context) {
        if (context instanceof InnerSurface) {
            return true;
        }
        return (context instanceof Activity) && requested((Activity) context);
    }

    static boolean requested(Activity activity) {
        return !(activity instanceof SliverInnerHome) && activity.getIntent() != null && activity.getIntent().getBooleanExtra(EXTRA, false) && main(activity);
    }

    static boolean main(Context context) {
        Display defaultDisplay;
        if (Build.VERSION.SDK_INT >= 30) {
            defaultDisplay = context.getDisplay();
        } else {
            WindowManager windowManager = (WindowManager) context.getSystemService(WindowManager.class);
            defaultDisplay = windowManager == null ? null : windowManager.getDefaultDisplay();
        }
        return defaultDisplay != null && defaultDisplay.getDisplayId() == 0;
    }

    public static boolean live(Context context) {
        if (is(context)) {
            if (main(context) && LabNotifications.unlocked(context)) {
                return true;
            }
        } else if (DirectCoverDisplay.current(context) != null) {
            return true;
        }
        return false;
    }

    static boolean systemWallpaper(SharedPreferences sharedPreferences) {
        return sharedPreferences.getBoolean("inner_home_wallpaper", false);
    }

    @Override
    public SharedPreferences getSharedPreferences(String str, int i) {
        return "sliver".equals(str) ? this.profile : super.getSharedPreferences(str, i);
    }

    @Override
    public Object getSystemService(String str) {
        return "layout_inflater".equals(str) ? LayoutInflater.from(getBaseContext()).cloneInContext(this) : super.getSystemService(str);
    }

    
    static String key(String name) {
        switch(name){
            case "inner_home_wallpaper":return name;
            case "pins":return "inner_home_pins";
            case "direct_cover_favorite_names":return "inner_home_names";
            case "widget_clock_enabled":return "inner_home_clock";
            default:return PREFIX+name;
        }
    }
    public static boolean isolated(String str) {
        return "pins".equals(str) || "hidden_cover_packages".equals(str) || "cover_favorite_groups_data".equals(str) || "cover_favorite_groups_enabled".equals(str) || "direct_cover_grid_pin_order".equals(str);
    }

    static final class Profile implements SharedPreferences {
        final Map<SharedPreferences.OnSharedPreferenceChangeListener, SharedPreferences.OnSharedPreferenceChangeListener> listeners = new HashMap();
        final SharedPreferences raw;

        Profile(SharedPreferences sharedPreferences) {
            this.raw = sharedPreferences;
        }

        private String read(String str) {
            String strKey = InnerSurface.key(str);
            return (this.raw.contains(strKey) || InnerSurface.isolated(str)) ? strKey : str;
        }

        @Override
        public Map<String, ?> getAll() {
            HashMap map = new HashMap(this.raw.getAll());
            String[] strArr = {"pins", "hidden_cover_packages", "cover_favorite_groups_data", "cover_favorite_groups_enabled", "direct_cover_grid_pin_order"};
            for (int i = 0; i < 5; i++) {
                map.remove(strArr[i]);
            }
            for (Map.Entry<String, ?> entry : this.raw.getAll().entrySet()) {
                if (entry.getKey().startsWith(InnerSurface.PREFIX)) {
                    map.put(entry.getKey().substring(InnerSurface.PREFIX.length()), entry.getValue());
                }
            }
            String[] strArr2 = {"pins", "widget_clock_enabled", "direct_cover_favorite_names"};
            for (int i2 = 0; i2 < 3; i2++) {
                String str = strArr2[i2];
                if (this.raw.contains(InnerSurface.key(str))) {
                    map.put(str, this.raw.getAll().get(InnerSurface.key(str)));
                }
            }
            return map;
        }

        @Override
        public String getString(String str, String str2) {
            return (!"sliver_icon_pack".equals(str) || this.raw.getBoolean("inner_home_shared_icons", true)) ? this.raw.getString(read(str), str2) : str2;
        }

        @Override
        public Set<String> getStringSet(String str, Set<String> set) {
            return this.raw.getStringSet(read(str), set);
        }

        @Override
        public int getInt(String str, int i) {
            return this.raw.getInt(read(str), i);
        }

        @Override
        public long getLong(String str, long j) {
            return this.raw.getLong(read(str), j);
        }

        @Override
        public float getFloat(String str, float f) {
            return this.raw.getFloat(read(str), f);
        }

        @Override
        public boolean getBoolean(String str, boolean z) {
            if ("direct_cover_favorite_names".equals(str)) {
                z = false;
            }
            return this.raw.getBoolean(read(str), z);
        }

        @Override
        public boolean contains(String str) {
            return this.raw.contains(read(str));
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(final SharedPreferences.OnSharedPreferenceChangeListener onSharedPreferenceChangeListener) {
            if (this.listeners.containsKey(onSharedPreferenceChangeListener)) {
                return;
            }
            SharedPreferences.OnSharedPreferenceChangeListener onSharedPreferenceChangeListener2 =
                (prefs,name)->notifyProfile(onSharedPreferenceChangeListener,prefs,name);
            this.listeners.put(onSharedPreferenceChangeListener, onSharedPreferenceChangeListener2);
            this.raw.registerOnSharedPreferenceChangeListener(onSharedPreferenceChangeListener2);
        }

        
         void notifyProfile(SharedPreferences.OnSharedPreferenceChangeListener onSharedPreferenceChangeListener, SharedPreferences sharedPreferences, String str) {
            if (str != null) {
                if (str.startsWith(InnerSurface.PREFIX)) {
                    onSharedPreferenceChangeListener.onSharedPreferenceChanged(this, str.substring(InnerSurface.PREFIX.length()));
                    return;
                }
                if (!str.equals("inner_home_pins")) {
                    if (!str.equals("inner_home_clock")) {
                        if (!str.equals("inner_home_names")) {
                            if (InnerSurface.isolated(str) || this.raw.contains(InnerSurface.key(str))) {
                                return;
                            }
                            onSharedPreferenceChangeListener.onSharedPreferenceChanged(this, str);
                            return;
                        }
                        onSharedPreferenceChangeListener.onSharedPreferenceChanged(this, "direct_cover_favorite_names");
                        return;
                    }
                    onSharedPreferenceChangeListener.onSharedPreferenceChanged(this, "widget_clock_enabled");
                    return;
                }
                onSharedPreferenceChangeListener.onSharedPreferenceChanged(this, "pins");
                return;
            }
            onSharedPreferenceChangeListener.onSharedPreferenceChanged(this, null);
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(SharedPreferences.OnSharedPreferenceChangeListener onSharedPreferenceChangeListener) {
            SharedPreferences.OnSharedPreferenceChangeListener onSharedPreferenceChangeListenerRemove = this.listeners.remove(onSharedPreferenceChangeListener);
            if (onSharedPreferenceChangeListenerRemove != null) {
                this.raw.unregisterOnSharedPreferenceChangeListener(onSharedPreferenceChangeListenerRemove);
            }
        }

        @Override
        public SharedPreferences.Editor edit() {
            final SharedPreferences.Editor editorEdit = this.raw.edit();
            return new SharedPreferences.Editor() { // from class: me.arc.sliver.InnerSurface.Profile.1
                @Override
                public SharedPreferences.Editor putString(String str, String str2) {
                    editorEdit.putString(InnerSurface.key(str), str2);
                    return this;
                }

                @Override
                public SharedPreferences.Editor putStringSet(String str, Set<String> set) {
                    editorEdit.putStringSet(InnerSurface.key(str), set);
                    return this;
                }

                @Override
                public SharedPreferences.Editor putInt(String str, int i) {
                    editorEdit.putInt(InnerSurface.key(str), i);
                    return this;
                }

                @Override
                public SharedPreferences.Editor putLong(String str, long j) {
                    editorEdit.putLong(InnerSurface.key(str), j);
                    return this;
                }

                @Override
                public SharedPreferences.Editor putFloat(String str, float f) {
                    editorEdit.putFloat(InnerSurface.key(str), f);
                    return this;
                }

                @Override
                public SharedPreferences.Editor putBoolean(String str, boolean z) {
                    editorEdit.putBoolean(InnerSurface.key(str), z);
                    return this;
                }

                @Override
                public SharedPreferences.Editor remove(String str) {
                    editorEdit.remove(InnerSurface.key(str));
                    return this;
                }

                @Override
                public SharedPreferences.Editor clear() {
                    for (String str : Profile.this.raw.getAll().keySet()) {
                        if (str.startsWith(InnerSurface.PREFIX) || str.equals("inner_home_pins") || str.equals("inner_home_clock") || str.equals("inner_home_names")) {
                            editorEdit.remove(str);
                        }
                    }
                    return this;
                }

                @Override
                public boolean commit() {
                    return editorEdit.commit();
                }

                @Override
                public void apply() {
                    editorEdit.apply();
                }
            };
        }
    }
}
