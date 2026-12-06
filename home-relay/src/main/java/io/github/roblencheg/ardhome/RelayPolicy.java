package io.github.roblencheg.ardhome;

final class RelayPolicy {
    static final String STOCK_PACKAGE = "com.newlink.overseaslauncher";
    static final String STOCK_ACTIVITY = STOCK_PACKAGE + ".activity.MainActivity";
    static final String TARGET_PACKAGE = "io.github.roblencheg.ardy001";
    static final String TARGET_ACTIVITY = TARGET_PACKAGE + ".HomeActivity";
    static final long MANUAL_STOCK_MS = 60_000L;
    private static final long MIN_INTERVAL_MS = 1_200L;

    private RelayPolicy() {}

    static boolean shouldRedirect(CharSequence packageName, CharSequence activityName,
                                  boolean interactive, long now, long pausedUntil, long lastRedirect) {
        return interactive
                && STOCK_PACKAGE.contentEquals(packageName == null ? "" : packageName)
                && STOCK_ACTIVITY.contentEquals(activityName == null ? "" : activityName)
                && now >= pausedUntil
                && (lastRedirect < 0 || now - lastRedirect >= MIN_INTERVAL_MS);
    }
}
