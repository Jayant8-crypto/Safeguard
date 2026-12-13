package com.focusguard.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.os.Process;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

final class Rules {
    static final String[] NAMES = {"Instagram", "Snapchat", "Facebook"};
    static final String[][] PACKAGES = {{"com.instagram.android", "com.instagram.lite"}, {"com.snapchat.android"}, {"com.facebook.katana", "com.facebook.lite"}};
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("focus_rules", Context.MODE_PRIVATE); }
    static int group(String pkg) {
        for (int i=0; i<PACKAGES.length; i++) for (String p:PACKAGES[i]) if (p.equals(pkg)) return i;
        return -1;
    }
    static boolean selected(SharedPreferences p, int i) { return p.getBoolean("selected_"+i, true); }
    static boolean usageAllowed(Context c) {
        AppOpsManager a = (AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);
        return a != null && a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }
    static boolean inSchedule(int now, int start, int end) {
        if (start == end) return true;
        return start < end ? now >= start && now < end : now >= start || now < end;
    }
    static String reason(Context c, int i) {
        SharedPreferences p = prefs(c);
        if (i < 0 || !p.getBoolean("enabled", false) || !selected(p,i)) return null;
        long now = System.currentTimeMillis();
        if (p.getLong("focus_until",0) > now) return "Focus session";
        if (p.getBoolean("always",false)) return "Always block";
        Calendar cal = Calendar.getInstance();
        int minute = cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE);
        if (p.getBoolean("schedule",false) && inSchedule(minute,p.getInt("start",540),p.getInt("end",1080))) return "Scheduled restriction";
        int cap = p.getInt("limit_"+i,0);
        if (cap > 0 && usageAllowed(c)) {
            long used = usageToday(c,i);
            if (used >= cap*60000L) return "Daily limit reached";
        }
        return null;
    }
    // Best-effort estimate from Android usage events; no event data is persisted.
    static long usageToday(Context c, int group) {
        if (!usageAllowed(c)) return -1;
        long now=System.currentTimeMillis();
        Calendar midnight=Calendar.getInstance();
        midnight.set(Calendar.HOUR_OF_DAY,0); midnight.set(Calendar.MINUTE,0); midnight.set(Calendar.SECOND,0); midnight.set(Calendar.MILLISECOND,0);
        long start=midnight.getTimeInMillis();
        UsageStatsManager manager=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
        if (manager==null) return -1;
        try {
            UsageEvents events=manager.queryEvents(start-86400000L,now);
            if (events==null) return -1;
            UsageEvents.Event e=new UsageEvents.Event();
            Map<String,Long> open=new HashMap<>(); long total=0;
            while (events.hasNextEvent()) {
                events.getNextEvent(e);
                String pkg=e.getPackageName();
                int type=e.getEventType();
                // Stop counting when the screen becomes non-interactive.
                if (type==16 || type==18) {
                    for (long t:open.values()) total+=Math.max(0,e.getTimeStamp()-Math.max(start,t));
                    open.clear(); continue;
                }
                if (group(pkg)!=group) continue;
                if (type==UsageEvents.Event.MOVE_TO_FOREGROUND) open.putIfAbsent(pkg,e.getTimeStamp());
                else if (type==UsageEvents.Event.MOVE_TO_BACKGROUND || type==23) {
                    Long t=open.remove(pkg);
                    if (t!=null) total+=Math.max(0,e.getTimeStamp()-Math.max(start,t));
                }
            }
            for (long t:open.values()) total+=Math.max(0,now-Math.max(start,t));
            return Math.min(total,now-start);
        } catch (RuntimeException e) { return -1; }
    }
}
