package io.github.roblencheg.ardhome;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public final class HomeRelayService extends AccessibilityService {
    private static volatile long allowStockUntil;
    private static final String LOG = "ARDHomeRelay";
    private long lastRedirect = -1;
    private String lastWindow;
    private final SparseIntArray homePresses = new SparseIntArray();

    static void allowStockForOneMinute() {
        allowStockUntil = SystemClock.elapsedRealtime() + RelayPolicy.MANUAL_STOCK_MS;
    }

    static void resumeRedirects() {
        allowStockUntil = 0;
    }

    static boolean isPaused() {
        return SystemClock.elapsedRealtime() < allowStockUntil;
    }

    static Intent ardyHome(Context context) {
        Intent preview = homeIntent(RelayPolicy.TARGET_PACKAGE + ".preview");
        return context.getPackageManager().resolveActivity(preview, 0) != null
                ? preview : homeIntent(RelayPolicy.TARGET_PACKAGE);
    }

    private static Intent homeIntent(String packageName) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setClassName(packageName, RelayPolicy.TARGET_ACTIVITY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    @Override protected void onServiceConnected() {
        Log.i(LOG, "Connected");
    }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_HOME) {
            return false;
        }
        int device = event.getDeviceId();
        int scan = event.getScanCode();
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() > 0) {
                return homePresses.get(device, -1) == scan;
            }
            homePresses.delete(device);
            if (!canHandleHomeKey()) {
                return false;
            }
            homePresses.put(device, scan);
            return true;
        }
        if (event.getAction() != KeyEvent.ACTION_UP || homePresses.get(device, -1) != scan) {
            return false;
        }
        homePresses.delete(device);
        if (!event.isCanceled()) {
            resumeRedirects();
            if (!launchHome("key")) {
                performGlobalAction(GLOBAL_ACTION_HOME);
            }
        }
        return true;
    }

    private boolean canHandleHomeKey() {
        KeyguardManager keyguard = getSystemService(KeyguardManager.class);
        PowerManager power = getSystemService(PowerManager.class);
        return (keyguard == null || !keyguard.isKeyguardLocked())
                && power != null && power.isInteractive()
                && getPackageManager().resolveActivity(ardyHome(this), 0) != null;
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

        launchHome("window");
    }

    private boolean launchHome(String trigger) {
        lastRedirect = SystemClock.elapsedRealtime();
        try {
            startActivity(ardyHome(this));
            Log.i(LOG, "Requested AR-DY001 Home (" + trigger + ")");
            return true;
        } catch (ActivityNotFoundException | SecurityException error) {
            Log.w(LOG, "AR-DY001 Home unavailable: " + error.getClass().getSimpleName());
            return false;
        }
    }

    @Override public void onInterrupt() {}
}
