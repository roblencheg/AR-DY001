package io.github.roblencheg.ardhome;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class RelayPolicyTest {
    @Test public void redirectsConfirmedFactoryHome() {
        assertTrue(RelayPolicy.shouldRedirect(RelayPolicy.STOCK_PACKAGE,
                RelayPolicy.STOCK_ACTIVITY, true, 5000, 0, -1));
    }

    @Test public void ignoresOtherWindowsEvenInTheFactoryLauncher() {
        assertFalse(RelayPolicy.shouldRedirect(RelayPolicy.STOCK_PACKAGE,
                "com.newlink.overseaslauncher.activity.MainCastActivity", true, 5000, 0, -1));
        assertFalse(RelayPolicy.shouldRedirect(RelayPolicy.TARGET_PACKAGE,
                RelayPolicy.STOCK_ACTIVITY, true, 5000, 0, -1));
        assertFalse(RelayPolicy.shouldRedirect(null, null, true, 5000, 0, -1));
    }

    @Test public void respectsDisplayStandbyManualOverrideAndDebounce() {
        assertFalse(RelayPolicy.shouldRedirect(RelayPolicy.STOCK_PACKAGE,
                RelayPolicy.STOCK_ACTIVITY, false, 5000, 0, -1));
        assertFalse(RelayPolicy.shouldRedirect(RelayPolicy.STOCK_PACKAGE,
                RelayPolicy.STOCK_ACTIVITY, true, 5000, 6000, -1));
        assertFalse(RelayPolicy.shouldRedirect(RelayPolicy.STOCK_PACKAGE,
                RelayPolicy.STOCK_ACTIVITY, true, 5000, 0, 4500));
        assertTrue(RelayPolicy.shouldRedirect(RelayPolicy.STOCK_PACKAGE,
                RelayPolicy.STOCK_ACTIVITY, true, 6200, 6000, 5000));
    }
}
