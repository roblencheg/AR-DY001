package io.github.roblencheg.ardhome;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class RelayActivity extends Activity {
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff0c0e12);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(40), dp(28), dp(40), dp(24));
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("Возврат Home");
        title.setTextSize(32);
        title.setTextColor(0xfff1f3f6);
        page.addView(title);

        status = new TextView(this);
        status.setTextSize(17);
        status.setTextColor(0xffa0efd9);
        status.setPadding(0, dp(9), 0, dp(12));
        page.addView(status);

        button(page, "Спецвозможности Android", () ->
                open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button(page, "Открыть AR-DY001", () -> {
            HomeRelayService.resumeRedirects();
            open(HomeRelayService.ardyHome(this));
        });
        button(page, "Открыть заводской экран на минуту", () -> {
            HomeRelayService.allowStockForOneMinute();
            Intent factory = new Intent(Intent.ACTION_MAIN)
                    .setClassName(RelayPolicy.STOCK_PACKAGE, RelayPolicy.STOCK_ACTIVITY);
            if (!open(factory)) {
                HomeRelayService.resumeRedirects();
            }
        });
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!serviceEnabled()) {
            status.setText("Включите «Возврат Home в AR-DY001» в спецвозможностях Android.");
        } else if (HomeRelayService.isPaused()) {
            status.setText("Возврат временно приостановлен. Открытие AR-DY001 возобновит его сразу.");
        } else {
            status.setText("Возврат включён. Нажмите Home на пульте для проверки.");
        }
    }

    private boolean serviceEnabled() {
        AccessibilityManager manager = getSystemService(AccessibilityManager.class);
        if (manager == null) {
            return false;
        }
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getResolveInfo() != null) {
                ServiceInfo service = info.getResolveInfo().serviceInfo;
                if (service != null && getPackageName().equals(service.packageName)
                        && HomeRelayService.class.getName().equals(service.name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void button(LinearLayout page, String title, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextSize(16);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, dp(53));
        position.topMargin = dp(7);
        page.addView(button, position);
    }

    private boolean open(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException error) {
            String message = Settings.ACTION_ACCESSIBILITY_SETTINGS.equals(intent.getAction())
                    ? "На проекторе нет меню спецвозможностей. Включите службу через ADB."
                    : "Не удалось открыть этот экран";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
