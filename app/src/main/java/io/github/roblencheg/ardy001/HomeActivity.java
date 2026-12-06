package io.github.roblencheg.ardy001;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class HomeActivity extends Activity {
    private static final String YOUTUBE = "com.google.android.youtube.tv";
    private static final String SMARTTUBE = "org.smarttube.stable";
    private static final String SMARTTUBE_BETA = "org.smarttube.beta";
    private static final String STOCK_HOME = "com.newlink.overseaslauncher";
    private static final int TEXT = 0xfff3f6fb;
    private static final int MUTED = 0xffadc0d6;
    private static final int MINT = 0xffa0efd9;
    private static final int SURFACE = 0xff192538;

    private SharedPreferences preferences;
    private ScrollView scroll;
    private String focusedTile = "youtube";
    private int columns;
    private String appSnapshot;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("launcher", MODE_PRIVATE);
        if (state != null) {
            focusedTile = state.getString("tile", focusedTile);
        }
    }

    @Override public void onResume() {
        super.onResume();
        List<AppEntry> apps = installedApps();
        String snapshot = apps.toString();
        if (scroll == null || !snapshot.equals(appSnapshot)) {
            appSnapshot = snapshot;
            render(apps);
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("tile", focusedTile);
        super.onSaveInstanceState(state);
    }

    private void render(List<AppEntry> apps) {
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff111d2d, 0xff0a1220, 0xff0d1523}));
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout page = column();
        int horizontal = getResources().getConfiguration().screenWidthDp < 700 ? 24 : 56;
        page.setPadding(dp(horizontal), dp(29), dp(horizontal), dp(36));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));

        LinearLayout header = row();
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("Главная", 35, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour(DateFormat.getBestDateTimePattern(getResources()
                .getConfiguration().getLocales().get(0), "hm"));
        clock.setFormat24Hour("HH:mm");
        clock.setTextColor(MINT);
        clock.setTextSize(26);
        clock.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(clock);
        page.addView(header);

        LinearLayout shortcuts = row();
        addCard(shortcuts, "youtube", "YouTube", "SmartTube", 0xff512d38,
                0xffffa7a5, "▶", null, this::openSmartTube, null, 126);
        addCard(shortcuts, "settings", "Настройки", "Устройство и главный экран",
                0xff1d3841, MINT, "⚙", null, this::showSettings, null, 126);
        LinearLayout.LayoutParams heroPosition = new LinearLayout.LayoutParams(-1, -2);
        heroPosition.topMargin = dp(18);
        page.addView(shortcuts, heroPosition);

        Set<String> pinned = preferences.getStringSet("pins", Collections.emptySet());
        List<AppEntry> favorites = new ArrayList<>();
        List<AppEntry> others = new ArrayList<>();
        for (AppEntry app : apps) {
            (pinned.contains(app.packageName) ? favorites : others).add(app);
        }

        int contentWidth = getResources().getConfiguration().screenWidthDp - horizontal * 2;
        columns = Math.max(2, Math.min(5, contentWidth / 166));
        if (!favorites.isEmpty()) {
            section(page, "Избранное", favorites);
        }
        section(page, favorites.isEmpty() ? "Приложения" : "Все приложения", others);
        setContentView(root);

        String restoreTile = focusedTile;
        page.post(() -> {
            View selection = page.findViewWithTag(restoreTile);
            if (selection == null) {
                selection = page.findViewWithTag("youtube");
            }
            if (selection != null) {
                selection.requestFocus();
            }
        });
    }

    private void section(LinearLayout page, String title, List<AppEntry> apps) {
        if (apps.isEmpty()) {
            return;
        }
        TextView heading = label(title, 21, TEXT, true);
        LinearLayout.LayoutParams headingPosition = new LinearLayout.LayoutParams(-1, -2);
        headingPosition.topMargin = dp(22);
        headingPosition.bottomMargin = dp(8);
        page.addView(heading, headingPosition);
        for (int first = 0; first < apps.size(); first += columns) {
            LinearLayout line = row();
            for (int i = first; i < first + columns; i++) {
                if (i >= apps.size()) {
                    line.addView(new View(this), cardPosition(100));
                    continue;
                }
                AppEntry app = apps.get(i);
                addCard(line, app.packageName, app.label, null, SURFACE, MINT, null,
                        app, () -> openApp(app.packageName, app.component),
                        () -> showPinDialog(app), 100);
            }
            page.addView(line);
        }
    }

    private void showPinDialog(AppEntry app) {
        Set<String> pins = new LinkedHashSet<>(preferences.getStringSet(
                "pins", Collections.emptySet()));
        boolean pinned = pins.contains(app.packageName);
        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setItems(new String[]{pinned ? "Убрать из избранного" : "В избранное"},
                        (dialog, index) -> {
                            if (pinned) {
                                pins.remove(app.packageName);
                            } else {
                                pins.add(app.packageName);
                            }
                            preferences.edit().putStringSet("pins", pins).apply();
                            render(installedApps());
                        }).show();
    }

    private void addCard(LinearLayout line, String tag, String title, String detail,
                         int background, int accent, String symbol, AppEntry app,
                         Runnable click, Runnable hold, int height) {
        LinearLayout card = column();
        card.setTag(tag);
        card.setFocusable(true);
        card.setClickable(true);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(9), dp(16), dp(9));
        card.setBackground(cardBackground(background, accent));
        card.setOnClickListener(v -> click.run());
        card.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                focusedTile = tag;
            }
        });
        if (hold != null) {
            card.setOnLongClickListener(v -> {
                hold.run();
                return true;
            });
        }

        if (app != null) {
            ImageView image = new ImageView(this);
            image.setImageDrawable(app.info.loadIcon(getPackageManager()));
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(image, new LinearLayout.LayoutParams(dp(31), dp(31)));
        } else {
            card.addView(label(symbol, 21, accent, true));
        }
        TextView name = label(title, detail == null ? 16 : 27, TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams namePosition = new LinearLayout.LayoutParams(-1, -2);
        namePosition.topMargin = dp(5);
        card.addView(name, namePosition);
        if (detail != null) {
            card.addView(label(detail, 14, MUTED, false));
        }
        line.addView(card, cardPosition(height));
    }

    private LinearLayout.LayoutParams cardPosition(int height) {
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, dp(height), 1);
        position.setMargins(0, dp(4), dp(10), dp(4));
        return position;
    }

    private StateListDrawable cardBackground(int color, int accent) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, surface(color, Color.WHITE));
        states.addState(new int[]{android.R.attr.state_focused}, surface(color, accent));
        states.addState(new int[0], surface(color, Color.TRANSPARENT));
        return states;
    }

    private GradientDrawable surface(int color, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(18));
        shape.setStroke(dp(3), stroke);
        return shape;
    }

    private void openSmartTube() {
        if (launch(SMARTTUBE, null) || launch(SMARTTUBE_BETA, null)) {
            return;
        }
        toast("Установите SmartTube, чтобы открыть YouTube");
    }

    private void openApp(String packageName, ComponentName component) {
        if (!launch(packageName, component)) {
            toast("Не удалось открыть приложение");
        }
    }

    private boolean launch(String packageName, ComponentName component) {
        PackageManager manager = getPackageManager();
        Intent intent = manager.getLeanbackLaunchIntentForPackage(packageName);
        if (intent == null) {
            intent = manager.getLaunchIntentForPackage(packageName);
        }
        if (intent == null && component != null) {
            intent = new Intent(Intent.ACTION_MAIN).setComponent(component);
        }
        return tryStart(intent);
    }

    private boolean tryStart(Intent intent) {
        if (intent == null) {
            return false;
        }
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException ignored) {
            return false;
        }
    }

    private void showSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Настройки")
                .setItems(new String[]{"Настройки Android TV", "Выбрать главный экран",
                        "Заводской экран"}, (dialog, index) -> {
                    if (index == 0) {
                        if (!tryStart(new Intent(Settings.ACTION_SETTINGS))) {
                            toast("Настройки Android TV недоступны");
                        }
                    } else if (index == 1) {
                        requestHome();
                    } else if (!launch(STOCK_HOME, new ComponentName(STOCK_HOME,
                            STOCK_HOME + ".activity.MainActivity"))
                            && !tryStart(new Intent(Intent.ACTION_MAIN).setComponent(
                            new ComponentName("com.newlink.nlprovision",
                                    "com.newlink.nlprovision.MainActivity")))) {
                        toast("Заводской экран недоступен");
                    }
                }).show();
    }

    @SuppressWarnings("deprecation")
    private void requestHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager roleManager = getSystemService(RoleManager.class);
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)
                    && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    startActivityForResult(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME), 1);
                    return;
                } catch (ActivityNotFoundException | SecurityException ignored) {
                    // Some TV firmwares omit the role picker.
                }
            }
        }
        if (!tryStart(new Intent(Settings.ACTION_HOME_SETTINGS))) {
            toast("Выбор главного экрана в этой прошивке недоступен");
        }
    }

    private List<AppEntry> installedApps() {
        Map<String, AppEntry> entries = new LinkedHashMap<>();
        queryApps(Intent.CATEGORY_LEANBACK_LAUNCHER, entries);
        queryApps(Intent.CATEGORY_LAUNCHER, entries);
        List<AppEntry> apps = new ArrayList<>(entries.values());
        Collator collator = Collator.getInstance(getResources().getConfiguration().getLocales().get(0));
        apps.sort(Comparator.comparing(app -> app.label, collator));
        return apps;
    }

    private void queryApps(String category, Map<String, AppEntry> entries) {
        PackageManager manager = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
        for (ResolveInfo info : manager.queryIntentActivities(query, 0)) {
            if (info.activityInfo == null || !info.activityInfo.exported) {
                continue;
            }
            String name = info.activityInfo.packageName;
            if (name.equals(getPackageName()) || name.equals(YOUTUBE) || name.equals(SMARTTUBE)
                    || name.equals(SMARTTUBE_BETA) || name.equals(STOCK_HOME)) {
                continue;
            }
            entries.putIfAbsent(name, new AppEntry(name, info, manager));
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private TextView label(String text, int size, int color, boolean emphasis) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        if (emphasis) {
            label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return label;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class AppEntry {
        final String packageName;
        final String label;
        final ResolveInfo info;
        final ComponentName component;

        AppEntry(String packageName, ResolveInfo info, PackageManager manager) {
            this.packageName = packageName;
            this.info = info;
            CharSequence name = info.loadLabel(manager);
            this.label = TextUtils.isEmpty(name) ? packageName : name.toString();
            this.component = new ComponentName(packageName, info.activityInfo.name);
        }

        @Override public String toString() {
            return label + " " + component.flattenToShortString();
        }
    }
}
