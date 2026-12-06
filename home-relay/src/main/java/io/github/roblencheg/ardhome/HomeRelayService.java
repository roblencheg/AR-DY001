package io.github.roblencheg.ardhome;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.util.Log;

public final class HomeRelayService extends AccessibilityService {
    private static volatile long allowStockUntil;
    private static final String LOG = "ARDHomeRelay";
    private long lastRedirect = -1;
    private String lastWindow;

    static void allowStockForOneMinute() {
        allowStockUntil = SystemClock.elapsedRealtime() + RelayPolicy.MANUAL_STOCK_MS;
    }

    static void resumeRedirects() {
        allowStockUntil = 0;
    }

    static boolean isPaused() {
        return SystemClock.elapsedRealtime() < allowStockUntil;
    }

    static Intent ardyHome() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setClassName(RelayPolicy.TARGET_PACKAGE, RelayPolicy.TARGET_ACTIVITY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    @Override protected void onServiceConnected() {
        Log.i(LOG, "Connected");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }

        String window = event.getClassName() == null ? "" : event.getClassName().toString();
        if (!window.equals(lastWindow)) {
            lastWindow = window;
            Log.d(LOG, "Newlink window: " + window);
        }
        long now = SystemClock.elapsedRealtime();
        PowerManager power = getSystemService(PowerManager.class);
        if (!RelayPolicy.shouldRedirect(event.getPackageName(), event.getClassName(),
                power != null && power.isInteractive(), now, allowStockUntil, lastRedirect)) {
            return;
        }

        lastRedirect = now;
        try {
            startActivity(ardyHome());
            Log.i(LOG, "Requested AR-DY001 Home");
        } catch (ActivityNotFoundException | SecurityException error) {
            Log.w(LOG, "AR-DY001 Home unavailable: " + error.getClass().getSimpleName());
        }
    }

    @Override public void onInterrupt() {}
}
