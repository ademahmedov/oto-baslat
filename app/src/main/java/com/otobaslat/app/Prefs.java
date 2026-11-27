package com.otobaslat.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Ayarlari saklar: secilen uygulamalar (sirali), gecikme, aralik, acik/kapali. */
public final class Prefs {
    private static final String FILE = "otobaslat";
    private static final String KEY_APPS = "apps";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_DELAY = "delay_sec";
    private static final String KEY_INTERVAL = "interval_sec";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static List<String> getApps(Context c) {
        List<String> out = new ArrayList<>();
        String raw = sp(c).getString(KEY_APPS, "");
        for (String s : raw.split(",")) {
            if (!s.trim().isEmpty()) out.add(s.trim());
        }
        return out;
    }

    public static void setApps(Context c, List<String> apps) {
        StringBuilder b = new StringBuilder();
        for (String a : apps) {
            if (b.length() > 0) b.append(',');
            b.append(a);
        }
        sp(c).edit().putString(KEY_APPS, b.toString()).apply();
    }

    public static boolean isEnabled(Context c) { return sp(c).getBoolean(KEY_ENABLED, true); }
    public static void setEnabled(Context c, boolean v) { sp(c).edit().putBoolean(KEY_ENABLED, v).apply(); }

    /** Acilistan sonra ilk uygulama acilmadan once beklenecek saniye. */
    public static int getDelay(Context c) { return sp(c).getInt(KEY_DELAY, 15); }
    public static void setDelay(Context c, int v) { sp(c).edit().putInt(KEY_DELAY, Math.max(0, v)).apply(); }

    /** Iki uygulama arasindaki bekleme (saniye). */
    public static int getInterval(Context c) { return sp(c).getInt(KEY_INTERVAL, 4); }
    public static void setInterval(Context c, int v) { sp(c).edit().putInt(KEY_INTERVAL, Math.max(1, v)).apply(); }
}
