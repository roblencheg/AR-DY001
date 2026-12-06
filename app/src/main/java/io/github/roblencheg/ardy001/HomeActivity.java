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
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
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

import java.io.IOException;
import java.io.InputStream;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
    private static final int DEFAULT_COLUMNS = 5;
    private static final int HOME_ROLE_REQUEST = 8;
    private static final int WALLPAPER_REQUEST = 9;
    private static final int VIDEO_WALLPAPER_REQUEST = 10;
    private static final int PHOTO = -1;
    private static final int VIDEO = -2;
    private static final int DEFAULT_WALLPAPER = 4;
    private static final int DENALI = 7;
    private static final int FIREPLACE = 8;
    private static final String FIREPLACE_LOOP = "fireplace-loop.webp";
    private static final String FIREPLACE_POSTER = "fireplace-poster.webp";
    private static final String ARDY_PACKAGE = "io.github.roblencheg.ardy001";
    private static final String PREVIEW_PACKAGE = ARDY_PACKAGE + ".preview";
    private static final String[] WALLPAPER_NAMES = {
            "Тёмный", "Графит", "Сумерки", "Лес", "Северное сияние", "Тёплый горизонт", "Морская дымка", "Денали", "Камин"
    };
    private static final int[][] WALLPAPER_COLORS = {
            {BACKGROUND, BACKGROUND}, {0xff242832, 0xff0d1016},
            {0xff242742, 0xff101523}, {0xff1a302b, 0xff0d1516}
    };
    private static final String[] ICON_SIZES = {"Средние", "Крупные", "Очень крупные"};
    private static final String[] DIM_LEVELS = {"Слабое", "Среднее", "Сильное"};
    private static final int[] ICON_LIMIT_DP = {70, 96, 123};
    private static final float[] ICON_RELATIVE_SIZE = {.47f, .59f, .67f};
    private static final int[] PHOTO_DARKNESS = {55, 96, 155};
    private static final String[] DOCK_OPACITY = {"Прозрачная", "Полупрозрачная", "Плотная"};
    private static final int[] DOCK_ALPHA = {65, 156, 226};
    private static final String[] PALETTE_NAMES = {
            "Графит", "Синий", "Зелёный", "Сливовый", "Бордовый", "Песочный"
    };
    private static final int[] PALETTE = {
            SURFACE, 0xff182336, 0xff172d27, 0xff281f34, 0xff322025, 0xff30291e
    };

    private SharedPreferences preferences;
    private ScrollView scroll;
    private Page page = Page.HOME;
    private Page tileReturn = Page.HOME;
    private Tile selectedTile;
    private String restoreTileId;
    private final Map<Page, String> settingsFocus = new EnumMap<>(Page.class);
    private final ExecutorService wallpaperExecutor = Executors.newSingleThreadExecutor();
    private WallpaperStore wallpaperStore;
    private Bitmap wallpaper;
    private Bitmap videoPoster;
    private boolean loadingVideoPoster;
    private boolean resumed;
    private AmbienceView ambienceView;
    private Animatable fireplaceView;
    private boolean hasFireplace;
    private VideoWallpaperView videoView;
    private TextView focusedTitle;
    private String searchText = "";
    private boolean loadingWallpaper;
    private boolean importingWallpaper;
    private int wallpaperSelectionRevision;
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
        wallpaperStore = new WallpaperStore(this);
        try (InputStream poster = getAssets().open(FIREPLACE_POSTER)) {
            hasFireplace = poster.read() >= 0;
        } catch (IOException ignored) {
            hasFireplace = false;
        }
        if (state != null) {
            focusedTile = state.getString("tile", focusedTile);
            page = Page.valueOf(state.getString("page", Page.HOME.name()));
            tileReturn = Page.valueOf(state.getString("tileReturn", Page.HOME.name()));
            restoreTileId = state.getString("editing");
        }
    }

    @Override public void onResume() {
        super.onResume();
        resumed = true;
        if (restoreTileId != null) {
            List<Tile> tiles = tilesFor(installedApps(), true);
            int index = indexOfTile(tiles, restoreTileId);
            selectedTile = index < 0 ? null : tiles.get(index);
            restoreTileId = null;
        }
        if (page == Page.HOME) {
            List<AppEntry> apps = installedApps();
            if (scroll == null || !apps.toString().equals(appSnapshot)) {
                render(apps);
            }
        } else {
            renderSettings();
        }
        loadWallpaper();
        updateWallpaperMotion();
        statusHandler.removeCallbacks(statusRefresh);
        statusHandler.post(statusRefresh);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.hasCategory(Intent.CATEGORY_HOME) && page != Page.HOME) {
            showPage(Page.HOME);
        }
    }

    @Override public void onBackPressed() {
        if (page == Page.HOME) {
            if (!getPackageName().equals(defaultHomePackage())) {
                super.onBackPressed();
            }
            return;
        }
        if (page == Page.SEARCH) {
            showPage(Page.HOME);
        } else if (page == Page.POSITION) {
            showPage(Page.TILE);
        } else if (page == Page.TILE) {
            showPage(tileReturn);
        } else if (page == Page.SETTINGS) {
            showPage(Page.HOME);
        } else {
            showPage(Page.SETTINGS);
        }
    }

    @Override protected void onPause() {
        resumed = false;
        updateWallpaperMotion();
        statusHandler.removeCallbacks(statusRefresh);
        super.onPause();
    }

    @Override protected void onDestroy() {
        wallpaperExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("tile", focusedTile);
        state.putString("page", page.name());
        state.putString("tileReturn", tileReturn.name());
        if (selectedTile != null) {
            state.putString("editing", selectedTile.id);
        }
        super.onSaveInstanceState(state);
    }

    private void showPage(Page next) {
        page = next;
        updateWallpaperMotion();
        renderCurrent();
    }

    private void renderCurrent() {
        if (page == Page.HOME) {
            render(installedApps());
            loadWallpaper();
        } else {
            renderSettings();
        }
    }

    private void render(List<AppEntry> apps) {
        appSnapshot = apps.toString();
        releaseWallpaperViews();
        FrameLayout root = new FrameLayout(this);
        applyWallpaper(root, true);

        LinearLayout shell = column();
        root.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        int available = getResources().getConfiguration().screenWidthDp;
        int height = getResources().getConfiguration().screenHeightDp;
        int inset = available < 700 ? 22 : 36;
        int headerHeight = height < 400 ? 72 : 93;
        shell.setPadding(dp(inset), dp(12), dp(inset), 0);
        shell.addView(buildHeader(), new LinearLayout.LayoutParams(-1, dp(headerHeight)));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, dp(18));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout grid = column();
        grid.setClipChildren(false);
        scroll.addView(grid, new ScrollView.LayoutParams(-1, -2));

        List<Tile> tiles = tilesFor(apps, false);
        int width = dp(Math.max(1, available - inset * 2));
        int space = dp(12);
        int columns = preferences.getInt("grid_columns", DEFAULT_COLUMNS);
        boolean banners = preferences.getBoolean("wide_tiles", true);
        int tileWidth = Math.max(1, (width - 2 * space - (columns - 1) * space) / columns);
        int tileHeight = banners ? Math.round(tileWidth * .5625f) : tileWidth;
        int stageHeight = Math.min(dp((int) (height * .59f)),
                dp(height) - tileHeight - dp(38));
        View stage = new View(this);
        grid.addView(stage, new LinearLayout.LayoutParams(1,
                Math.max(dp(14), stageHeight - dp(headerHeight + 54))));

        focusedTitle = label(tiles.isEmpty() ? "" : tileTitle(tiles.get(0)), 26, TEXT, true);
        focusedTitle.setSingleLine(true);
        focusedTitle.setEllipsize(TextUtils.TruncateAt.END);
        focusedTitle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (!tiles.isEmpty()) {
            LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(-1, dp(39));
            titlePosition.leftMargin = space;
            grid.addView(focusedTitle, titlePosition);
        }

        for (int first = 0; first < tiles.size(); first += columns) {
            LinearLayout line = row();
            line.setClipChildren(false);
            line.setClipToPadding(false);
            line.setPadding(space, dp(9), space, dp(9));
            if (first == 0) {
                int alpha = DOCK_ALPHA[preferences.getInt("dock_opacity", 1)];
                line.setBackground(surface(Color.argb(alpha, 8, 12, 19), 0x35dbe6f5, 23));
            }
            for (int i = first; i < Math.min(first + columns, tiles.size()); i++) {
                Tile tile = tiles.get(i);
                LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(tileWidth, tileHeight);
                if (i > first) {
                    position.leftMargin = space;
                }
                line.addView(buildTile(tile, tileWidth, tileHeight, banners), position);
            }
            LinearLayout.LayoutParams linePosition = new LinearLayout.LayoutParams(-1, -2);
            linePosition.bottomMargin = first == 0 ? dp(9) : 0;
            grid.addView(line, linePosition);
        }

        String restoreTile = focusedTile;
        setContentView(root);
        refreshConnectivity();
        updateWallpaperMotion();
        grid.post(() -> {
            if (page != Page.HOME || !grid.isAttachedToWindow()) {
                return;
            }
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

        LinearLayout time = column();
        TextClock clock = new TextClock(this);
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        clock.setFormat12Hour(DateFormat.getBestDateTimePattern(locale, "hm"));
        clock.setFormat24Hour("HH:mm");
        clock.setTextColor(TEXT);
        clock.setTextSize(41);
        clock.setIncludeFontPadding(false);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        time.addView(clock);
        TextClock date = new TextClock(this);
        String format = DateFormat.getBestDateTimePattern(locale, "EEEE d MMM");
        date.setFormat12Hour(format);
        date.setFormat24Hour(format);
        date.setTextColor(0xffcbd6e5);
        date.setTextSize(14);
        date.setIncludeFontPadding(false);
        time.addView(date);
        LinearLayout.LayoutParams timePosition = new LinearLayout.LayoutParams(-2, -2);
        timePosition.rightMargin = dp(12);
        header.addView(time, timePosition);

        wifiIcon = headerIcon(header, "wifi", "Wi-Fi", HeaderIcon.Kind.WIFI,
                () -> openSystemSettings(Settings.ACTION_WIFI_SETTINGS));
        bluetoothIcon = headerIcon(header, "bluetooth", "Bluetooth", HeaderIcon.Kind.BLUETOOTH,
                this::openBluetooth);
        header.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        headerIcon(header, "wallpapers", "Обои", HeaderIcon.Kind.WALLPAPER, () -> showPage(Page.WALLPAPER));
        headerIcon(header, "search", "Поиск приложений", HeaderIcon.Kind.SEARCH, () -> {
            searchText = "";
            showPage(Page.SEARCH);
        });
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
        icon.setBackground(selectableSurface(0x75101722, 18));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(dp(42), dp(40));
        position.leftMargin = dp(6);
        parent.addView(icon, position);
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

    private LinearLayout buildTile(Tile tile, int width, int height, boolean wide) {
        String title = tileTitle(tile);
        boolean monogram = preferences.getBoolean("monogram:" + tile.id, false);
        boolean labels = preferences.getBoolean("show_labels", true);
        LinearLayout card = wide ? row() : column();
        card.setTag(tile.id);
        card.setContentDescription(title);
        card.setFocusable(true);
        card.setGravity(Gravity.CENTER);

        int defaultColor = tile.app == null ? 4 : 0;
        int palette = preferences.getInt("color:" + tile.id, defaultColor);
        Drawable banner = wide && !monogram && palette == 0
                && title.equals(tile.title) ? appBanner(tile) : null;
        if (banner != null) {
            card.setBackground(surface(PALETTE[palette], Color.TRANSPARENT, 15));
            card.setClipToOutline(true);
            card.setForeground(tileFocus());
            ImageView image = new ImageView(this);
            image.setImageDrawable(banner);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(image, new LinearLayout.LayoutParams(-1, -1));
        } else {
            card.setPadding(dp(9), dp(5), dp(9), dp(5));
            card.setBackground(selectableSurface(PALETTE[palette], 15));
            int iconSize = preferences.getInt("icon_size", 1);
            int artSize = Math.min(dp(ICON_LIMIT_DP[iconSize]),
                    Math.round(Math.min(width, height) * ICON_RELATIVE_SIZE[iconSize]));
            View art;
            if (monogram) {
                TextView letter = label(title.substring(0, title.offsetByCodePoints(0, 1)), 44, TEXT, true);
                letter.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, artSize * .59f);
                letter.setGravity(Gravity.CENTER);
                art = letter;
            } else if (tile.app == null) {
                HeaderIcon play = new HeaderIcon(this, HeaderIcon.Kind.PLAY);
                play.setActive(true, null);
                art = play;
            } else {
                ImageView image = new ImageView(this);
                image.setImageDrawable(tile.app.info.loadIcon(getPackageManager()));
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                art = image;
            }
            card.addView(art, new LinearLayout.LayoutParams(artSize, artSize));
            if (labels) {
                TextView name = label(title, wide ? 16 : 15, TEXT, true);
                name.setGravity(wide ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
                name.setMaxLines(wide ? 2 : 1);
                name.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams namePosition = new LinearLayout.LayoutParams(
                        wide ? -2 : -1, -2);
                if (wide) {
                    namePosition.leftMargin = dp(8);
                } else {
                    namePosition.topMargin = dp(7);
                }
                card.addView(name, namePosition);
            }
        }
        card.setOnClickListener(v -> openTile(tile));
        card.setOnLongClickListener(v -> {
            editTile(tile);
            return true;
        });
        card.setOnFocusChangeListener((v, focused) -> {
            if (focused && page == Page.HOME) {
                focusedTile = tile.id;
                focusedTitle.setText(title);
            }
            v.setTranslationZ(focused ? dp(4) : 0);
            v.animate().scaleX(focused ? 1.035f : 1f).scaleY(focused ? 1.035f : 1f)
                    .setDuration(125).start();
        });
        return card;
    }

    private StateListDrawable tileFocus() {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, surface(Color.TRANSPARENT, FOCUS, 15));
        states.addState(new int[0], surface(Color.TRANSPARENT, Color.TRANSPARENT, 15));
        return states;
    }

    private Drawable appBanner(Tile tile) {
        if (tile.app == null) {
            return null;
        }
        try {
            PackageManager manager = getPackageManager();
            Drawable banner = tile.app.info.activityInfo.loadBanner(manager);
            return banner != null ? banner : tile.app.info.activityInfo.applicationInfo.loadBanner(manager);
        } catch (RuntimeException error) {
            return null;
        }
    }

    private void openTile(Tile tile) {
        if (tile.app == null) {
            openSmartTube();
        } else {
            openApp(tile.app.packageName, tile.app.component);
        }
    }

    private String tileTitle(Tile tile) {
        return preferences.getString("label:" + tile.id, tile.title);
    }

    private void editTile(Tile tile) {
        selectedTile = tile;
        tileReturn = page;
        settingsFocus.remove(Page.TILE);
        settingsFocus.remove(Page.POSITION);
        showPage(Page.TILE);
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
                    renderCurrent();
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
                    renderCurrent();
                }).show();
    }

    private void editIcon(Tile tile) {
        new AlertDialog.Builder(this).setTitle("Значок плитки")
                .setSingleChoiceItems(new String[]{"Стандартный", "Первая буква названия"},
                        preferences.getBoolean("monogram:" + tile.id, false) ? 1 : 0, (dialog, index) -> {
                            preferences.edit().putBoolean("monogram:" + tile.id, index == 1).apply();
                            dialog.dismiss();
                            renderCurrent();
                        }).show();
    }

    private void moveTileTo(Tile tile, int position) {
        List<AppEntry> apps = installedApps();
        List<Tile> visible = tilesFor(apps, false);
        int index = indexOfTile(visible, tile.id);
        if (index < 0 || position < 0 || position >= visible.size() || index == position) {
            return;
        }
        List<String> allIds = new ArrayList<>();
        List<String> visibleIds = new ArrayList<>();
        for (Tile item : tilesFor(apps, true)) {
            allIds.add(item.id);
        }
        for (Tile item : visible) {
            visibleIds.add(item.id);
        }
        List<String> order = TileOrder.move(allIds, visibleIds, index, position);
        preferences.edit().putString("tile_order", TextUtils.join(",", order)).apply();
        settingsFocus.put(Page.TILES, tile.id);
        showPage(Page.TILE);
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
        showPage(Page.SETTINGS);
    }

    private void renderSettings() {
        releaseWallpaperViews();
        scroll = null;
        focusedTitle = null;
        wifiIcon = null;
        bluetoothIcon = null;
        if ((page == Page.TILE || page == Page.POSITION) && selectedTile == null) {
            page = Page.TILES;
        }

        Page current = page;
        FrameLayout backdrop = new FrameLayout(this);
        backdrop.setBackgroundColor(BACKGROUND);
        LinearLayout shell = column();
        int width = getResources().getConfiguration().screenWidthDp;
        int inset = width < 700 ? 24 : Math.max(40, (width - 900) / 2);
        shell.setPadding(dp(inset), dp(14), dp(inset), 0);
        backdrop.addView(shell, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout header = row();
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = label("‹", 29, TEXT, true);
        back.setTag("back");
        back.setContentDescription("Назад");
        back.setGravity(Gravity.CENTER);
        back.setFocusable(true);
        back.setBackground(selectableSurface(SURFACE, 12));
        back.setOnClickListener(v -> onBackPressed());
        LinearLayout.LayoutParams backPosition = new LinearLayout.LayoutParams(dp(42), dp(42));
        backPosition.rightMargin = dp(13);
        header.addView(back, backPosition);
        header.addView(label(current == Page.TILE ? tileTitle(selectedTile) : current.title,
                28, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(50)));

        ScrollView panel = new ScrollView(this);
        panel.setVerticalScrollBarEnabled(false);
        panel.setClipToPadding(false);
        panel.setPadding(0, dp(10), 0, dp(18));
        LinearLayout rows = column();
        panel.addView(rows, new ScrollView.LayoutParams(-1, -2));
        shell.addView(panel, new LinearLayout.LayoutParams(-1, 0, 1));
        populateSettings(rows);

        String lastFocus = settingsFocus.get(current);
        setContentView(backdrop);
        rows.post(() -> {
            if (current != page) {
                return;
            }
            View target = lastFocus == null ? null : rows.findViewWithTag(lastFocus);
            if (target == null) {
                List<View> candidates = rows.getFocusables(View.FOCUS_FORWARD);
                if (!candidates.isEmpty()) {
                    target = candidates.get(0);
                }
            }
            if (target == null || !target.requestFocus()) {
                back.requestFocus();
            }
        });
    }

    private void populateSettings(LinearLayout rows) {
        switch (page) {
            case SETTINGS:
                preference(rows, "home", "Лаунчер по умолчанию", homeSummary(), () -> showPage(Page.HOME_ROLE));
                preference(rows, "tiles", "Плитки и порядок", null, () -> showPage(Page.TILES));
                preference(rows, "appearance", "Оформление", null, () -> showPage(Page.APPEARANCE));
                preference(rows, "wallpaper", "Обои", wallpaperSummary(), () -> showPage(Page.WALLPAPER));
                preference(rows, "hidden", "Скрытые плитки", null, () -> showPage(Page.HIDDEN));
                preference(rows, "projector", "Приложения проектора", null, () -> showPage(Page.PROJECTOR));
                preference(rows, "android", "Настройки Android TV", null,
                        () -> openSystemSettings(Settings.ACTION_SETTINGS));
                break;
            case HOME_ROLE:
                preference(rows, "default", "Назначить AR-DY001", homeSummary(), this::requestHome);
                preference(rows, "system", "Выбор главного экрана в Android", null, this::openAndroidHomeSettings);
                preference(rows, "stock", "Открыть заводской экран", null, this::openStockHome);
                break;
            case TILES:
                addTileRows(rows, false);
                break;
            case HIDDEN:
                addTileRows(rows, true);
                break;
            case TILE:
                addTileSettings(rows);
                break;
            case POSITION:
                addPositionRows(rows);
                break;
            case APPEARANCE:
                addAppearance(rows);
                break;
            case SEARCH:
                addSearch(rows);
                break;
            case WALLPAPER:
                addWallpaperSettings(rows);
                break;
            case PROJECTOR:
                for (SystemShortcut app : PROJECTOR_APPS) {
                    preference(rows, app.label, app.label, null, () -> openProjectorApp(app));
                }
                break;
            default:
                break;
        }
    }

    private void preference(LinearLayout rows, String id, String title, String value, Runnable action) {
        Page current = page;
        LinearLayout item = row();
        item.setTag(id);
        item.setFocusable(true);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setMinimumHeight(dp(50));
        item.setPadding(dp(15), dp(7), dp(15), dp(7));
        item.setBackground(selectableSurface(SURFACE, 13));
        item.setContentDescription(value == null ? title : title + ", " + value);
        TextView name = label(title, 17, TEXT, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        item.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        if (value != null) {
            TextView detail = label(value, 14, MUTED, false);
            detail.setMaxWidth(dp(230));
            detail.setSingleLine(true);
            detail.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
            position.leftMargin = dp(16);
            item.addView(detail, position);
        }
        item.setOnFocusChangeListener((view, focused) -> {
            if (focused && page == current) {
                settingsFocus.put(current, id);
            }
        });
        item.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        position.bottomMargin = dp(7);
        rows.addView(item, position);
    }

    private void addTileRows(LinearLayout rows, boolean showHidden) {
        Set<String> hidden = preferences.getStringSet("hidden_tiles", Collections.emptySet());
        int rank = 0;
        for (Tile tile : tilesFor(installedApps(), true)) {
            if (hidden.contains(tile.id) == showHidden) {
                String value = showHidden ? "Вернуть на экран" : Integer.toString(++rank);
                preference(rows, tile.id, tileTitle(tile), value, () -> {
                    if (showHidden) {
                        setTileHidden(tile, false);
                        renderSettings();
                    } else {
                        editTile(tile);
                    }
                });
            }
        }
        if (rows.getChildCount() == 0) {
            rows.addView(label(showHidden ? "Скрытых плиток нет" : "Все плитки скрыты", 16, MUTED, false));
        }
    }

    private void addTileSettings(LinearLayout rows) {
        Tile tile = selectedTile;
        List<Tile> visible = tilesFor(installedApps(), false);
        int rank = indexOfTile(visible, tile.id);
        if (rank >= 0 && visible.size() > 1) {
            preference(rows, "position", "Переместить", (rank + 1) + " из " + visible.size(),
                    () -> showPage(Page.POSITION));
        }
        preference(rows, "label", "Название", tileTitle(tile), () -> editLabel(tile));
        preference(rows, "color", "Цвет", PALETTE_NAMES[preferences.getInt("color:" + tile.id,
                tile.app == null ? 4 : 0)], () -> editColor(tile));
        preference(rows, "icon", "Значок", preferences.getBoolean("monogram:" + tile.id, false)
                ? "Первая буква" : "Стандартный", () -> editIcon(tile));
        preference(rows, "reset", "Сбросить оформление", null, () -> {
            preferences.edit().remove("label:" + tile.id).remove("color:" + tile.id)
                    .remove("monogram:" + tile.id).apply();
            renderSettings();
        });
        preference(rows, "hide", "Скрыть плитку", null, () -> {
            setTileHidden(tile, true);
            showPage(tileReturn);
        });
    }

    private void addPositionRows(LinearLayout rows) {
        List<Tile> visible = tilesFor(installedApps(), false);
        int current = indexOfTile(visible, selectedTile.id);
        for (int i = 0; i < visible.size(); i++) {
            int position = i;
            String value = i == current ? "Текущая" : tileTitle(visible.get(i));
            preference(rows, "position:" + i, "Позиция " + (i + 1), value, () -> {
                if (position == current) {
                    showPage(Page.TILE);
                } else {
                    moveTileTo(selectedTile, position);
                }
            });
        }
    }

    private void addSearch(LinearLayout rows) {
        EditText query = new EditText(this);
        query.setTag("query");
        query.setSingleLine(true);
        query.setHint("Название приложения");
        query.setTextColor(TEXT);
        query.setHintTextColor(MUTED);
        query.setText(searchText);
        query.setTextSize(18);
        query.setPadding(dp(13), 0, dp(13), 0);
        query.setBackground(selectableSurface(SURFACE, 13));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, dp(52));
        position.bottomMargin = dp(10);
        rows.addView(query, position);
        LinearLayout results = column();
        rows.addView(results);
        List<Tile> apps = tilesFor(installedApps(), false);
        Runnable update = () -> {
            results.removeAllViews();
            String filter = searchText.trim().toLowerCase(Locale.ROOT);
            for (Tile app : apps) {
                String title = tileTitle(app);
                if (title.toLowerCase(Locale.ROOT).contains(filter)) {
                    preference(results, app.id, title, null, () -> openTile(app));
                }
            }
            if (results.getChildCount() == 0) {
                results.addView(label("Приложения не найдены", 15, MUTED, false));
            }
        };
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) {
                searchText = value.toString();
                update.run();
            }
            @Override public void afterTextChanged(Editable value) {}
        });
        update.run();
    }

    private void addAppearance(LinearLayout rows) {
        int columns = preferences.getInt("grid_columns", DEFAULT_COLUMNS);
        preference(rows, "columns", "Плиток в ряду", Integer.toString(columns),
                () -> choose("Плиток в ряду", new String[]{"4", "5", "6", "7"}, columns - 4,
                        index -> preferences.edit().putInt("grid_columns", index + 4).apply()));
        boolean wide = preferences.getBoolean("wide_tiles", true);
        preference(rows, "shape", "Форма плиток", wide ? "ТВ‑баннеры" : "Квадратные",
                () -> choose("Форма плиток", new String[]{"ТВ‑баннеры", "Квадратные"}, wide ? 0 : 1,
                        index -> preferences.edit().putBoolean("wide_tiles", index == 0).apply()));
        int opacity = preferences.getInt("dock_opacity", 1);
        preference(rows, "dock", "Панель приложений", DOCK_OPACITY[opacity],
                () -> choose("Панель приложений", DOCK_OPACITY, opacity,
                        index -> preferences.edit().putInt("dock_opacity", index).apply()));
        int size = preferences.getInt("icon_size", 1);
        preference(rows, "icon-size", "Размер значков", ICON_SIZES[size],
                () -> choose("Размер значков", ICON_SIZES, size,
                        index -> preferences.edit().putInt("icon_size", index).apply()));
        boolean labels = preferences.getBoolean("show_labels", true);
        preference(rows, "labels", "Подписи плиток", labels ? "Включены" : "Выключены", () -> {
            preferences.edit().putBoolean("show_labels", !labels).apply();
            renderSettings();
        });
    }

    private void choose(String title, String[] choices, int current, java.util.function.IntConsumer save) {
        new AlertDialog.Builder(this).setTitle(title)
                .setSingleChoiceItems(choices, current, (dialog, index) -> {
                    save.accept(index);
                    dialog.dismiss();
                    renderSettings();
                }).show();
    }

    private void addWallpaperSettings(LinearLayout rows) {
        FrameLayout preview = new FrameLayout(this);
        applyWallpaper(preview, false);
        preview.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(15));
            }
        });
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams previewPosition = new LinearLayout.LayoutParams(-1, dp(130));
        previewPosition.bottomMargin = dp(10);
        rows.addView(preview, previewPosition);

        int current = selectedWallpaper();
        int presetCount = hasFireplace ? WALLPAPER_NAMES.length : FIREPLACE;
        for (int start = 0; start < presetCount; start += 2) {
            LinearLayout line = row();
            for (int i = start; i < Math.min(start + 2, presetCount); i++) {
                int preset = i;
                FrameLayout option = new FrameLayout(this);
                String name = WALLPAPER_NAMES[i];
                option.setContentDescription(current == i ? name + ", выбрано" : name);
                option.setTag("preset:" + i);
                option.setFocusable(true);
                option.setOnClickListener(v -> selectWallpaper(preset));
                option.setOnFocusChangeListener((v, focused) -> {
                    if (focused) {
                        settingsFocus.put(Page.WALLPAPER, "preset:" + preset);
                    }
                });
                applyPreset(option, i, false);
                TextView title = label(current == i ? name + "  ✓" : name, 16, TEXT, true);
                title.setPadding(dp(10), dp(5), dp(10), dp(5));
                title.setBackgroundColor(0xa0131824);
                option.addView(title, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
                option.setForeground(tileFocus());
                LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, dp(70), 1f);
                if (i > start) {
                    position.leftMargin = dp(8);
                }
                line.addView(option, position);
            }
            if (line.getChildCount() == 1) {
                line.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
            }
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
            position.bottomMargin = dp(7);
            rows.addView(line, position);
        }

        preference(rows, "photo", "Импортировать фото", importingWallpaper ? "Загрузка…" : null,
                () -> pickWallpaper(false));
        preference(rows, "video", "Импортировать видео", "MP4 до 100 МБ, Full HD",
                () -> pickWallpaper(true));
        if (wallpaperStore.hasImage()) {
            preference(rows, "custom", "Моё фото", current == PHOTO ? "Выбрано" : null,
                    () -> selectWallpaper(PHOTO));
        }
        if (wallpaperStore.videoFile().isFile()) {
            preference(rows, "custom-video", "Моё видео", current == VIDEO ? "Выбрано" : null,
                    () -> selectWallpaper(VIDEO));
        }
        int dim = preferences.getInt("wallpaper_dim", 1);
        preference(rows, "dim", "Затемнение фото и видео", DIM_LEVELS[dim],
                () -> choose("Затемнение фото и видео", DIM_LEVELS, dim,
                        index -> preferences.edit().putInt("wallpaper_dim", index).apply()));
        boolean animated = preferences.getBoolean("animate_wallpaper", true);
        preference(rows, "motion", "Движение фона", animated ? "Включено" : "Выключено", () -> {
            preferences.edit().putBoolean("animate_wallpaper", !animated).apply();
            renderSettings();
        });
        preference(rows, "credits", "Авторы обоев", "Денали · Cmccleanon", () -> {
            String source = "https://commons.wikimedia.org/wiki/File:Alaska%27s_Mt_Denali_landscape.jpg";
            new AlertDialog.Builder(this).setTitle("Фото «Денали»")
                    .setMessage("Cmccleanon · CC BY-SA 4.0. Фото кадрировано и уменьшено.")
                    .setPositiveButton("Открыть источник", (dialog, button) -> {
                        if (!tryStart(new Intent(Intent.ACTION_VIEW, Uri.parse(source)))) {
                            toast("Браузер недоступен");
                        }
                    })
                    .setNegativeButton("Закрыть", null).show();
        });
        if (hasFireplace) {
            preference(rows, "fireplace-credits", "Камин · Larvis", "CC BY-SA 4.0", () -> {
                Uri source = Uri.parse("https://commons.wikimedia.org/wiki/File:Kaminfeuer.webm");
                if (!tryStart(new Intent(Intent.ACTION_VIEW, source))) {
                    toast("Браузер недоступен");
                }
            });
        }
    }

    private int selectedWallpaper() {
        int initial = hasFireplace && getPackageName().equals(PREVIEW_PACKAGE)
                ? FIREPLACE : DEFAULT_WALLPAPER;
        int selection = preferences.getInt("wallpaper", initial);
        return selection == FIREPLACE && !hasFireplace ? DEFAULT_WALLPAPER : selection;
    }

    private void selectWallpaper(int preset) {
        wallpaperSelectionRevision++;
        preferences.edit().putInt("wallpaper", preset).apply();
        renderSettings();
        loadWallpaper();
    }

    private String wallpaperSummary() {
        int value = selectedWallpaper();
        if (value == VIDEO) {
            return "Моё видео";
        }
        return value == PHOTO ? "Моё фото" : WALLPAPER_NAMES[value];
    }

    private void applyWallpaper(FrameLayout root, boolean home) {
        int preset = selectedWallpaper();
        if (preset < 0) {
            root.setBackgroundColor(BACKGROUND);
            Bitmap poster = preset == VIDEO ? videoPoster : wallpaper;
            ImageView image = new ImageView(this);
            image.setBackgroundColor(BACKGROUND);
            image.setImageBitmap(poster);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if (preset == VIDEO && home && preferences.getBoolean("animate_wallpaper", true)
                    && wallpaperStore.videoFile().isFile()) {
                videoView = new VideoWallpaperView(this, wallpaperStore.videoFile(),
                        rendered -> image.setVisibility(rendered ? View.INVISIBLE : View.VISIBLE));
                root.addView(videoView, new FrameLayout.LayoutParams(-1, -1));
            }
            root.addView(image, new FrameLayout.LayoutParams(-1, -1));
            View shade = new View(this);
            int alpha = PHOTO_DARKNESS[preferences.getInt("wallpaper_dim", 1)];
            shade.setBackgroundColor(Color.argb(alpha, 0, 0, 0));
            root.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        } else {
            applyPreset(root, preset, home);
        }
        if (home) {
            View edge = new View(this);
            edge.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0x4804080d, 0x0004080d, 0x9a04080d}));
            root.addView(edge, new FrameLayout.LayoutParams(-1, -1));
        }
    }

    private void applyPreset(FrameLayout root, int preset, boolean home) {
        if (preset == FIREPLACE) {
            applyFireplace(root, home);
            return;
        }
        if (preset == DENALI) {
            ImageView image = new ImageView(this);
            image.setImageResource(R.drawable.wallpaper_denali);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            root.addView(image, new FrameLayout.LayoutParams(-1, -1));
            return;
        }
        if (preset < WALLPAPER_COLORS.length) {
            root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    WALLPAPER_COLORS[preset]));
            return;
        }
        AmbienceView scene = new AmbienceView(this, preset - WALLPAPER_COLORS.length);
        root.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        if (home) {
            ambienceView = scene;
        }
    }

    private void applyFireplace(FrameLayout root, boolean home) {
        root.setBackgroundColor(BACKGROUND);
        boolean motion = home && preferences.getBoolean("animate_wallpaper", true);
        Drawable drawable = motion ? animatedFireplace() : null;
        if (drawable == null) {
            try (InputStream poster = getAssets().open(FIREPLACE_POSTER)) {
                drawable = Drawable.createFromStream(poster, FIREPLACE_POSTER);
            } catch (IOException ignored) {
                return;
            }
        }
        ImageView image = new ImageView(this);
        image.setImageDrawable(drawable);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(image, new FrameLayout.LayoutParams(-1, -1));
        if (drawable instanceof Animatable) {
            fireplaceView = (Animatable) drawable;
        }
    }

    private Drawable animatedFireplace() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return null;
        }
        try {
            Drawable drawable = ImageDecoder.decodeDrawable(
                    ImageDecoder.createSource(getAssets(), FIREPLACE_LOOP));
            if (drawable instanceof AnimatedImageDrawable) {
                ((AnimatedImageDrawable) drawable).setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
                return drawable;
            }
        } catch (IOException | RuntimeException ignored) {
            // Keep the poster visible if the image decoder is unavailable.
        }
        return null;
    }

    private void updateWallpaperMotion() {
        boolean play = resumed && page == Page.HOME && preferences.getBoolean("animate_wallpaper", true);
        if (ambienceView != null) {
            ambienceView.setRunning(play);
        }
        if (videoView != null) {
            videoView.setRunning(play);
        }
        if (fireplaceView != null) {
            if (play && !fireplaceView.isRunning()) {
                fireplaceView.start();
            } else if (!play) {
                fireplaceView.stop();
            }
        }
    }

    private void releaseWallpaperViews() {
        if (fireplaceView != null) {
            fireplaceView.stop();
            fireplaceView = null;
        }
        if (ambienceView != null) {
            ambienceView.setRunning(false);
            ambienceView = null;
        }
        if (videoView != null) {
            videoView.setRunning(false);
            videoView = null;
        }
    }

    @SuppressWarnings("deprecation")
    private void pickWallpaper(boolean video) {
        if (importingWallpaper) {
            return;
        }
        for (String action : new String[]{Intent.ACTION_OPEN_DOCUMENT, Intent.ACTION_GET_CONTENT}) {
            Intent picker = new Intent(action).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(video ? "video/mp4" : "image/*");
            try {
                startActivityForResult(picker, video ? VIDEO_WALLPAPER_REQUEST : WALLPAPER_REQUEST);
                return;
            } catch (ActivityNotFoundException | SecurityException ignored) {
                // Some projector firmware ships without a document picker.
            }
        }
        toast("На проекторе нет приложения для выбора файла");
    }

    private void loadWallpaper() {
        boolean video = selectedWallpaper() == VIDEO;
        if (video ? videoPoster != null || loadingVideoPoster
                : selectedWallpaper() != PHOTO || wallpaper != null || loadingWallpaper) {
            return;
        }
        if (video) {
            loadingVideoPoster = true;
        } else {
            loadingWallpaper = true;
        }
        wallpaperExecutor.execute(() -> {
            Bitmap loaded = null;
            try {
                loaded = video ? wallpaperStore.loadVideoPoster() : wallpaperStore.load();
            } catch (IOException ignored) {
                // A missing file falls back to the dark background.
            }
            Bitmap image = loaded;
            runOnUiThread(() -> {
                if (isDestroyed()) {
                    return;
                }
                if (video) {
                    loadingVideoPoster = false;
                    if (videoPoster == null) {
                        videoPoster = image;
                    }
                } else {
                    loadingWallpaper = false;
                    if (wallpaper == null) {
                        wallpaper = image;
                    }
                }
                if (image != null && (page == Page.HOME || page == Page.WALLPAPER)
                        && selectedWallpaper() == (video ? VIDEO : PHOTO)) {
                    renderCurrent();
                }
            });
        });
    }

    private void importWallpaper(Uri uri, boolean video) {
        importingWallpaper = true;
        int selection = ++wallpaperSelectionRevision;
        wallpaperExecutor.execute(() -> {
            Bitmap image;
            try {
                image = video ? wallpaperStore.importVideo(getContentResolver(), uri)
                        : wallpaperStore.importImage(getContentResolver(), uri);
            } catch (IOException | RuntimeException ignored) {
                image = null;
            }
            Bitmap result = image;
            runOnUiThread(() -> {
                if (isDestroyed()) {
                    return;
                }
                importingWallpaper = false;
                if (result == null) {
                    toast(video ? "Не удалось открыть MP4. Проверьте размер и разрешение."
                            : "Не удалось открыть изображение");
                } else {
                    if (video) {
                        videoPoster = result;
                    } else {
                        wallpaper = result;
                    }
                    if (selection == wallpaperSelectionRevision) {
                        preferences.edit().putInt("wallpaper", video ? VIDEO : PHOTO).apply();
                    }
                }
                if (page == Page.WALLPAPER || page == Page.HOME) {
                    renderCurrent();
                }
            });
        });
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if ((request == WALLPAPER_REQUEST || request == VIDEO_WALLPAPER_REQUEST)
                && result == RESULT_OK && data != null && data.getData() != null) {
            importWallpaper(data.getData(), request == VIDEO_WALLPAPER_REQUEST);
        } else if (request == HOME_ROLE_REQUEST && page == Page.HOME_ROLE) {
            renderSettings();
        }
    }

    private void openProjectorApp(SystemShortcut app) {
        for (String packageName : app.packages) {
            if (launch(packageName, null)) {
                return;
            }
        }
        toast("Не удалось открыть «" + app.label + "»");
    }

    private void openStockHome() {
        if (!launch(STOCK_HOME, new ComponentName(STOCK_HOME, STOCK_HOME + ".activity.MainActivity"))
                && !tryStart(new Intent(Intent.ACTION_MAIN).setComponent(
                new ComponentName("com.newlink.nlprovision", "com.newlink.nlprovision.MainActivity")))) {
            toast("Заводской экран недоступен");
        }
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

    private String defaultHomePackage() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo result = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        return result == null || result.activityInfo == null ? "" : result.activityInfo.packageName;
    }

    private String homeSummary() {
        String current = defaultHomePackage();
        if (getPackageName().equals(current)) {
            return "AR-DY001 активен";
        }
        if (current.equals("com.newlink.nlprovision") || current.equals(STOCK_HOME)) {
            return "Активен заводской лаунчер";
        }
        return current.isEmpty() || current.equals("android") ? "Проверьте системный выбор" : current;
    }

    @SuppressWarnings("deprecation")
    private void requestHome() {
        if (getPackageName().equals(defaultHomePackage())) {
            toast("AR-DY001 уже назначен");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager roleManager = getSystemService(RoleManager.class);
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)
                    && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    startActivityForResult(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                            HOME_ROLE_REQUEST);
                    return;
                } catch (ActivityNotFoundException | SecurityException ignored) {
                    // Fall back to the system home settings if the picker is absent.
                }
            }
        }
        openAndroidHomeSettings();
    }

    private void openAndroidHomeSettings() {
        if (!tryStart(new Intent(Settings.ACTION_HOME_SETTINGS))) {
            toast("Выбор главного экрана недоступен. Команда ADB есть в README.");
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
            if (name.equals(ARDY_PACKAGE) || name.equals(PREVIEW_PACKAGE)
                    || name.equals(YOUTUBE) || name.equals(SMARTTUBE)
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

    private enum Page {
        HOME("Главная"), SETTINGS("Настройки"), APPEARANCE("Оформление"),
        WALLPAPER("Обои"), TILES("Плитки и порядок"), HIDDEN("Скрытые плитки"),
        PROJECTOR("Приложения проектора"), HOME_ROLE("Лаунчер по умолчанию"),
        TILE("Плитка"), POSITION("Переместить плитку"), SEARCH("Поиск приложений");

        final String title;

        Page(String title) {
            this.title = title;
        }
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
