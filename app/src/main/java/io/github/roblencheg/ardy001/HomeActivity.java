package io.github.roblencheg.ardy001;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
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
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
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
    private static final String OFFICE_SUITE = "com.mobisystems.editor.office";
    private static final String OFFICE_SUITE_REGISTERED = OFFICE_SUITE + "_registered";
    private static final SystemShortcut[] PROJECTOR_APPS = {
            new SystemShortcut("Магазин приложений", "com.zhiying.appstore"),
            new SystemShortcut("Bluetooth‑динамик", "com.zhiying.bluetoothmodelservice"),
            new SystemShortcut("iOS Cast", "com.newlink.cast", "com.newlink.castplus", "com.ecloud.eairplay"),
            new SystemShortcut("Miracast", "com.hisilicon.miracast", "com.newlink.miracast", "com.sstar.miracast")
    };
    private static final int TEXT = 0xfff1f3f6;
    private static final int MUTED = 0xffa1a8b4;
    private static final int FOCUS = 0xffe6edf7;
    private static final int BACKGROUND = 0xff0c0e12;
    private static final int SURFACE = 0xff181b22;
    private static final int BLUETOOTH_REQUEST = 7;
    private static final int GRID_COLUMNS = 5;
    private static final String[] PALETTE_NAMES = {
            "Графит", "Синий", "Зелёный", "Сливовый", "Бордовый", "Песочный"
    };
    private static final int[] PALETTE = {
            SURFACE, 0xff182336, 0xff172d27, 0xff281f34, 0xff322025, 0xff30291e
    };

    private SharedPreferences preferences;
    private ScrollView scroll;
    private String focusedTile = "youtube";
    private String appSnapshot;
    private HeaderIcon wifiIcon;
    private HeaderIcon bluetoothIcon;
    private final Handler statusHandler = new Handler(Looper.getMainLooper());
    private final Runnable statusRefresh = new Runnable() {
        @Override public void run() {
            refreshConnectivity();
            statusHandler.postDelayed(this, 2500);
        }
    };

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
        statusHandler.removeCallbacks(statusRefresh);
        statusHandler.post(statusRefresh);
    }

    @Override protected void onPause() {
        statusHandler.removeCallbacks(statusRefresh);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("tile", focusedTile);
        super.onSaveInstanceState(state);
    }

    private void render(List<AppEntry> apps) {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BACKGROUND);

        LinearLayout shell = column();
        root.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        int available = getResources().getConfiguration().screenWidthDp;
        int inset = available < 700 ? 20 : 30;
        shell.setPadding(dp(inset), dp(16), dp(inset), dp(12));
        shell.addView(buildHeader(), new LinearLayout.LayoutParams(-1, dp(49)));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, dp(14), 0, dp(16));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout grid = column();
        scroll.addView(grid, new ScrollView.LayoutParams(-1, -2));

        List<Tile> tiles = tilesFor(apps, false);
        int width = dp(Math.max(1, available - inset * 2));
        int space = dp(10);
        int tileSize = Math.max(1, (width - (GRID_COLUMNS - 1) * space) / GRID_COLUMNS);
        for (int first = 0; first < tiles.size(); first += GRID_COLUMNS) {
            LinearLayout line = row();
            for (int i = first; i < Math.min(first + GRID_COLUMNS, tiles.size()); i++) {
                Tile tile = tiles.get(i);
                LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(tileSize, tileSize);
                position.bottomMargin = space;
                if (i > first) {
                    position.leftMargin = space;
                }
                line.addView(buildTile(tile, tileSize), position);
            }
            grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
        }
        String restoreTile = focusedTile;
        setContentView(root);
        refreshConnectivity();
        grid.post(() -> {
            View selection = shell.findViewWithTag(restoreTile);
            if (selection == null && !tiles.isEmpty()) {
                selection = shell.findViewWithTag(tiles.get(0).id);
            }
            if (selection == null) {
                selection = shell.findViewWithTag("settings");
            }
            if (selection != null) {
                selection.requestFocus();
            }
        });
    }

    private LinearLayout buildHeader() {
        LinearLayout header = row();
        header.setGravity(Gravity.CENTER_VERTICAL);

        wifiIcon = headerIcon(header, "wifi", "Wi-Fi", HeaderIcon.Kind.WIFI,
                () -> openSystemSettings(Settings.ACTION_WIFI_SETTINGS));
        bluetoothIcon = headerIcon(header, "bluetooth", "Bluetooth", HeaderIcon.Kind.BLUETOOTH,
                this::openBluetooth);
        header.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        TextClock clock = new TextClock(this);
        clock.setFormat12Hour(DateFormat.getBestDateTimePattern(getResources()
                .getConfiguration().getLocales().get(0), "hm"));
        clock.setFormat24Hour("HH:mm");
        clock.setTextColor(TEXT);
        clock.setTextSize(25);
        clock.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams clockPosition = new LinearLayout.LayoutParams(-2, -2);
        clockPosition.rightMargin = dp(10);
        header.addView(clock, clockPosition);
        headerIcon(header, "settings", "Настройки", HeaderIcon.Kind.SETTINGS, this::showSettings);
        return header;
    }

    private HeaderIcon headerIcon(LinearLayout parent, String tag, String description,
                                  HeaderIcon.Kind kind, Runnable action) {
        HeaderIcon icon = new HeaderIcon(this, kind);
        icon.setTag(tag);
        icon.setContentDescription(description);
        icon.setFocusable(true);
        icon.setOnClickListener(v -> action.run());
        icon.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                focusedTile = tag;
            }
        });
        icon.setBackground(selectableSurface(BACKGROUND, 13));
        parent.addView(icon, new LinearLayout.LayoutParams(dp(45), dp(43)));
        return icon;
    }

    private void refreshConnectivity() {
        if (wifiIcon == null || bluetoothIcon == null) {
            return;
        }
        ConnectivityManager manager = getSystemService(ConnectivityManager.class);
        Network active = manager == null ? null : manager.getActiveNetwork();
        NetworkCapabilities capabilities = active == null ? null : manager.getNetworkCapabilities(active);
        boolean wifi = capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        wifiIcon.setActive(wifi, wifi ? "Wi-Fi подключён" : "Wi-Fi не используется для текущего подключения");

        boolean allowed = canReadBluetooth();
        boolean bluetooth = false;
        if (allowed) {
            try {
                BluetoothManager bluetoothManager = getSystemService(BluetoothManager.class);
                BluetoothAdapter adapter = bluetoothManager == null ? null : bluetoothManager.getAdapter();
                bluetooth = adapter != null && adapter.isEnabled();
            } catch (SecurityException ignored) {
                allowed = false;
            }
        }
        bluetoothIcon.setActive(bluetooth,
                !allowed ? "Bluetooth, состояние недоступно" : bluetooth ? "Bluetooth включён" : "Bluetooth выключен");
    }

    private boolean canReadBluetooth() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void openBluetooth() {
        if (canReadBluetooth() || preferences.getBoolean("bluetooth_prompted", false)) {
            openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS);
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Bluetooth")
                    .setItems(new String[]{"Открыть настройки", "Показывать состояние Bluetooth"},
                            (dialog, index) -> {
                                if (index == 0) {
                                    openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS);
                                } else {
                                    preferences.edit().putBoolean("bluetooth_prompted", true).apply();
                                    requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                                            BLUETOOTH_REQUEST);
                                }
                            }).show();
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] result) {
        super.onRequestPermissionsResult(code, permissions, result);
        if (code == BLUETOOTH_REQUEST) {
            refreshConnectivity();
        }
    }

    private void openSystemSettings(String action) {
        if (!tryStart(new Intent(action)) && !tryStart(new Intent(Settings.ACTION_SETTINGS))) {
            toast("Настройки Android TV недоступны");
        }
    }

    private List<Tile> tilesFor(List<AppEntry> apps, boolean includeHidden) {
        List<Tile> tiles = new ArrayList<>();
        tiles.add(new Tile("youtube", "YouTube", null));
        for (AppEntry app : apps) {
            tiles.add(new Tile(app.packageName, app.label, app));
        }
        List<String> order = Arrays.asList(preferences.getString("tile_order", "").split(","));
        Set<String> pinned = preferences.getStringSet("pins", Collections.emptySet());
        Set<String> hidden = preferences.getStringSet("hidden_tiles", Collections.emptySet());
        tiles.sort(Comparator.comparingInt(tile -> {
            int rank = order.indexOf(tile.id);
            return rank >= 0 ? rank : order.size() + (pinned.contains(tile.id) ? 0 : 1);
        }));
        if (!includeHidden) {
            tiles.removeIf(tile -> hidden.contains(tile.id));
        }
        return tiles;
    }

    private LinearLayout buildTile(Tile tile, int size) {
        String title = tileTitle(tile);
        LinearLayout card = column();
        card.setTag(tile.id);
        card.setContentDescription(title);
        card.setFocusable(true);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(7), dp(5), dp(7), dp(5));
        int defaultColor = tile.app == null ? 4 : 0;
        int palette = preferences.getInt("color:" + tile.id, defaultColor);
        card.setBackground(selectableSurface(PALETTE[palette], 17));
        card.setOnClickListener(v -> {
            if (tile.app == null) {
                openSmartTube();
            } else {
                openApp(tile.app.packageName, tile.app.component);
            }
        });
        card.setOnLongClickListener(v -> {
            editTile(tile);
            return true;
        });
        card.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                focusedTile = tile.id;
            }
        });

        int artSize = Math.min(dp(96), Math.round(size * .59f));
        if (preferences.getBoolean("monogram:" + tile.id, false)) {
            TextView letter = label(title.substring(0, title.offsetByCodePoints(0, 1)), 44, TEXT, true);
            letter.setGravity(Gravity.CENTER);
            card.addView(letter, new LinearLayout.LayoutParams(artSize, artSize));
        } else if (tile.app == null) {
            HeaderIcon play = new HeaderIcon(this, HeaderIcon.Kind.PLAY);
            play.setActive(true, null);
            card.addView(play, new LinearLayout.LayoutParams(artSize, artSize));
        } else {
            ImageView image = new ImageView(this);
            image.setImageDrawable(tile.app.info.loadIcon(getPackageManager()));
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(image, new LinearLayout.LayoutParams(artSize, artSize));
        }

        TextView name = label(title, 16, TEXT, true);
        name.setGravity(Gravity.CENTER);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams namePosition = new LinearLayout.LayoutParams(-1, -2);
        namePosition.topMargin = dp(7);
        card.addView(name, namePosition);
        return card;
    }

    private String tileTitle(Tile tile) {
        return preferences.getString("label:" + tile.id, tile.title);
    }

    private void editTile(Tile tile) {
        List<Tile> tiles = tilesFor(installedApps(), false);
        int index = indexOfTile(tiles, tile.id);
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        editOption(labels, actions, "Название", () -> editLabel(tile));
        editOption(labels, actions, "Цвет", () -> editColor(tile));
        editOption(labels, actions, "Значок", () -> editIcon(tile));
        if (index > 0) {
            editOption(labels, actions, "Влево / выше", () -> moveTile(tile, -1));
        }
        if (index >= 0 && index < tiles.size() - 1) {
            editOption(labels, actions, "Вправо / ниже", () -> moveTile(tile, 1));
        }
        editOption(labels, actions, "Скрыть плитку", () -> setTileHidden(tile, true));
        editOption(labels, actions, "Сбросить оформление", () -> {
            preferences.edit().remove("label:" + tile.id).remove("color:" + tile.id)
                    .remove("monogram:" + tile.id).apply();
            render(installedApps());
        });
        new AlertDialog.Builder(this).setTitle(tileTitle(tile))
                .setItems(labels.toArray(new String[0]), (dialog, position) -> actions.get(position).run())
                .show();
    }

    private void editOption(List<String> labels, List<Runnable> actions, String text, Runnable action) {
        labels.add(text);
        actions.add(action);
    }

    private void editLabel(Tile tile) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        input.setText(tileTitle(tile));
        input.selectAll();
        FrameLayout frame = new FrameLayout(this);
        frame.setPadding(dp(22), 0, dp(22), 0);
        frame.addView(input, new FrameLayout.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Название плитки").setView(frame)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (ignored, button) -> {
                    String name = input.getText().toString().trim();
                    SharedPreferences.Editor editor = preferences.edit();
                    if (name.isEmpty() || name.equals(tile.title)) {
                        editor.remove("label:" + tile.id);
                    } else {
                        editor.putString("label:" + tile.id, name);
                    }
                    editor.apply();
                    render(installedApps());
                }).create();
        dialog.show();
        input.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }

    private void editColor(Tile tile) {
        new AlertDialog.Builder(this).setTitle("Цвет плитки")
                .setSingleChoiceItems(PALETTE_NAMES, preferences.getInt("color:" + tile.id,
                        tile.app == null ? 4 : 0), (dialog, index) -> {
                    preferences.edit().putInt("color:" + tile.id, index).apply();
                    dialog.dismiss();
                    render(installedApps());
                }).show();
    }

    private void editIcon(Tile tile) {
        new AlertDialog.Builder(this).setTitle("Значок плитки")
                .setSingleChoiceItems(new String[]{"Стандартный", "Первая буква названия"},
                        preferences.getBoolean("monogram:" + tile.id, false) ? 1 : 0, (dialog, index) -> {
                            preferences.edit().putBoolean("monogram:" + tile.id, index == 1).apply();
                            dialog.dismiss();
                            render(installedApps());
                        }).show();
    }

    private void moveTile(Tile tile, int offset) {
        List<Tile> all = tilesFor(installedApps(), true);
        List<Tile> visible = tilesFor(installedApps(), false);
        int index = indexOfTile(visible, tile.id);
        int other = index + offset;
        if (index < 0 || other < 0 || other >= visible.size()) {
            return;
        }
        int first = indexOfTile(all, tile.id);
        int second = indexOfTile(all, visible.get(other).id);
        Collections.swap(all, first, second);
        List<String> order = new ArrayList<>();
        for (Tile item : all) {
            order.add(item.id);
        }
        preferences.edit().putString("tile_order", TextUtils.join(",", order)).apply();
        render(installedApps());
    }

    private int indexOfTile(List<Tile> tiles, String id) {
        for (int i = 0; i < tiles.size(); i++) {
            if (tiles.get(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private void setTileHidden(Tile tile, boolean hide) {
        Set<String> hidden = new LinkedHashSet<>(preferences.getStringSet("hidden_tiles", Collections.emptySet()));
        if (hide) {
            hidden.add(tile.id);
        } else {
            hidden.remove(tile.id);
        }
        preferences.edit().putStringSet("hidden_tiles", hidden).apply();
        render(installedApps());
    }

    private void showHiddenTiles() {
        Set<String> ids = preferences.getStringSet("hidden_tiles", Collections.emptySet());
        List<Tile> tiles = tilesFor(installedApps(), true);
        tiles.removeIf(tile -> !ids.contains(tile.id));
        if (tiles.isEmpty()) {
            toast("Скрытых плиток нет");
            return;
        }
        String[] names = new String[tiles.size()];
        for (int i = 0; i < tiles.size(); i++) {
            names[i] = tileTitle(tiles.get(i));
        }
        new AlertDialog.Builder(this).setTitle("Показать плитку")
                .setItems(names, (dialog, position) -> setTileHidden(tiles.get(position), false))
                .show();
    }

    private StateListDrawable selectableSurface(int color, int radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, surface(0xff333944, FOCUS, radius));
        states.addState(new int[]{android.R.attr.state_focused}, surface(color, FOCUS, radius));
        states.addState(new int[0], surface(color, Color.TRANSPARENT, radius));
        return states;
    }

    private GradientDrawable surface(int color, int stroke, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        shape.setStroke(dp(2), stroke);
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
                        "Заводской экран", "Скрытые плитки", "Приложения проектора"}, (dialog, index) -> {
                    if (index == 0) {
                        if (!tryStart(new Intent(Settings.ACTION_SETTINGS))) {
                            toast("Настройки Android TV недоступны");
                        }
                    } else if (index == 1) {
                        requestHome();
                    } else if (index == 3) {
                        showHiddenTiles();
                    } else if (index == 4) {
                        showProjectorApps();
                    } else if (!launch(STOCK_HOME, new ComponentName(STOCK_HOME,
                            STOCK_HOME + ".activity.MainActivity"))
                            && !tryStart(new Intent(Intent.ACTION_MAIN).setComponent(
                            new ComponentName("com.newlink.nlprovision",
                                    "com.newlink.nlprovision.MainActivity")))) {
                        toast("Заводской экран недоступен");
                    }
                }).show();
    }

    private void showProjectorApps() {
        String[] names = new String[PROJECTOR_APPS.length];
        for (int i = 0; i < PROJECTOR_APPS.length; i++) {
            names[i] = PROJECTOR_APPS[i].label;
        }
        new AlertDialog.Builder(this).setTitle("Приложения проектора")
                .setItems(names, (dialog, index) -> {
                    SystemShortcut shortcut = PROJECTOR_APPS[index];
                    for (String packageName : shortcut.packages) {
                        if (launch(packageName, null)) {
                            return;
                        }
                    }
                    toast("Не удалось открыть «" + shortcut.label + "»");
                }).show();
    }

    private boolean isProjectorApp(String packageName) {
        for (SystemShortcut shortcut : PROJECTOR_APPS) {
            for (String candidate : shortcut.packages) {
                if (candidate.equals(packageName)) {
                    return true;
                }
            }
        }
        return false;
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
                    || name.equals(SMARTTUBE_BETA) || name.equals(STOCK_HOME)
                    || name.equals(OFFICE_SUITE) || name.equals(OFFICE_SUITE_REGISTERED)
                    || isProjectorApp(name)) {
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

    private static final class SystemShortcut {
        final String label;
        final String[] packages;

        SystemShortcut(String label, String... packages) {
            this.label = label;
            this.packages = packages;
        }
    }

    private static final class Tile {
        final String id;
        final String title;
        final AppEntry app;

        Tile(String id, String title, AppEntry app) {
            this.id = id;
            this.title = title;
            this.app = app;
        }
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
