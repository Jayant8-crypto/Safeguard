package com.focusguard.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;

public class BlockService extends AccessibilityService {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private int foreground=-1;
    private long lastBlock=0;
    private final Runnable tick=new Runnable() {
        @Override public void run() {
            enforce();
            handler.postDelayed(this, 3000);
        }
    };
    @Override protected void onServiceConnected() {
        handler.removeCallbacks(tick);
        handler.post(tick);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event==null || event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.getPackageName()==null) return;
        foreground=Rules.group(event.getPackageName().toString());
        enforce();
    }
    private void enforce() {
        int i=foreground;
        if (i<0) return;
        // Never target the launcher, Settings, phone or other apps.
        String reason=Rules.reason(this,i);
        if (reason==null || (lastBlock!=0 && SystemClock.elapsedRealtime()-lastBlock<800)) return;
        lastBlock=SystemClock.elapsedRealtime();
        if (performGlobalAction(GLOBAL_ACTION_HOME)) {
            foreground=-1;
            Toast.makeText(this,Rules.NAMES[i]+" restricted · "+reason,Toast.LENGTH_SHORT).show();
        }
    }
    @Override public void onInterrupt() { foreground=-1; }
    @Override public void onDestroy() { handler.removeCallbacks(tick); super.onDestroy(); }
}
