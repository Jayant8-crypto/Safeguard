package com.focusguard.app;

import android.content.Context;

final class Rules {

    static final String[] NAMES = {
        "Instagram", "Snapchat", "Facebook"
    };

    static final String[][] PACKAGES = {
        {"com.instagram.android", "com.instagram.lite"},
        {"com.snapchat.android"},
        {"com.facebook.katana", "com.facebook.lite"}
    };

    static int group(String pkg) {
        for (int i = 0; i < PACKAGES.length; i++)
            for (String p : PACKAGES[i])
                if (p.equals(pkg)) return i;
        return -1;
    }

    static String reason(Context c, int i) {
        return i >= 0 && i < NAMES.length
            ? "Always blocked" : null;
    }

    static boolean selected(android.content.SharedPreferences p, int i) {
        return true;
    }

    static android.content.SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("focus_rules", Context.MODE_PRIVATE);
    }

    static boolean usageAllowed(Context c) {
        return false;
    }

    static long usageToday(Context c, int group) {
        return -1;
    }
}
