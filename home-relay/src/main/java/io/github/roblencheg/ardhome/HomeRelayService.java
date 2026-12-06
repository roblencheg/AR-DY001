package io.github.roblencheg.ardhome;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;

public final class HomeRelayService extends AccessibilityService {
    private static volatile long allowStockUntil;
    private long lastRedirect = -1;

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

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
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
        } catch (ActivityNotFoundException | SecurityException ignored) {
            // Leave the factory screen visible if AR-DY001 is unavailable.
        }
    }

    @Override public void onInterrupt() {}
}
