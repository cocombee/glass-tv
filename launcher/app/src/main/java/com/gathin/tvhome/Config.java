package com.gathin.tvhome;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The launcher's settings: the values in res/values/config.xml, with an optional overlay read from
 * {@code config.json} in the app's external files directory
 * ({@code /sdcard/Android/data/com.gathin.tvhome/files/}). Every key in the JSON is optional and an
 * unknown or badly typed key is ignored, so a theme can change the dock and the look without a rebuild:
 * {@code tools/theme.sh themes/<name>} pushes a theme folder there and restarts Home.
 *
 * Read once in {@link MainActivity#onCreate}; nothing here touches the network.
 */
final class Config {
    private static final String TAG = "TvHome.Config";
    static final String FILE_NAME = "config.json";
    static final String WALLPAPER_NAME = "wallpaper.jpg";
    /** Folder of pictures the launcher rotates through, in file-name order (tools/theme.sh pushes a theme's wallpapers/). */
    static final String WALLPAPERS_DIR = "wallpapers";
    /** Quotes shown above the dock instead of the place's words, one per line: "text | source". */
    static final String QUOTES_NAME = "quotes.txt";

    final List<String> dockApps;
    final List<String> hiddenApps;
    final String liveTvPackage;
    final String liveTvAction;
    final String sourcePanelService;
    final String sourcePanelAction;
    final String inputAction;
    final int columns;
    final int rowsBelowDock;
    final boolean shamsiDate;
    final boolean moduleCards;
    /** Calmer motion for weak GPUs (config.xml, reduced_motion): stiff spring, short fades, no replay. */
    final boolean reducedMotion;
    final String vpnApp;
    final boolean showHomeSettingsShortcut;
    /** The Wi-Fi / Ethernet pill in the top bar (config.xml, show_network_pill). */
    final boolean showNetworkPill;
    /** The Live TV row in the Inputs menu (config.xml, show_live_tv). */
    final boolean showLiveTv;
    /** Background colour behind everything, #RRGGBB; black unless a theme says otherwise. */
    final int backgroundColor;
    /** Full-screen picture behind the launcher, or null for the plain colour. */
    final File wallpaper;
    /** Pictures to rotate through, empty for none; when present they replace {@link #wallpaper}. */
    final List<File> wallpapers;
    /** Time between wallpaper changes (wallpaper_seconds, else wallpaper_minutes); 0 changes only when Home starts. */
    final long wallpaperIntervalMs;
    /** The room and the glass tinted in the selected app's colour (app_glow); false leaves the picture as it is. */
    final boolean appGlow;
    /** Pictures in a shuffled order, every one shown once before any comes back (wallpaper_shuffle). */
    final boolean wallpaperShuffle;
    /** Pictures of places to visit, renewed weekly (see PlaceWallpapers); "places": false keeps them off. */
    final boolean places;
    /** Days between clearing the TV's app caches (see CacheCleaner); 0 never does. */
    final int cacheCleanDays;
    /** The place's name, country and description above the dock (show_place_info); false keeps only the picture. */
    final boolean showPlaceInfo;
    /** Quotes from quotes.txt, each {text, source}; empty for none. */
    final List<String[]> quotes;
    /** Time each quote stays (quote_minutes, 1 to 1440, default 10). */
    final long quoteIntervalMs;
    /** Prayer times under the clock (prayer_times, with prayer_latitude and prayer_longitude); see PrayerTimes. */
    final boolean prayerTimes;
    final double prayerLatitude;
    final double prayerLongitude;
    /** Minutes added to each prayer time, Subuh to Isyak (prayer_adjust, five numbers, -15 to 15). */
    final int[] prayerAdjust;
    /** Whether the overlay file was present and parsed. */
    final boolean overlayApplied;

    private Config(List<String> dockApps, List<String> hiddenApps, String liveTvPackage, String liveTvAction,
                   String sourcePanelService, String sourcePanelAction, String inputAction,
                   int columns, int rowsBelowDock,
                   boolean shamsiDate, boolean moduleCards, boolean reducedMotion, String vpnApp,
                   boolean showHomeSettingsShortcut, boolean showNetworkPill, boolean showLiveTv,
                   int backgroundColor,
                   File wallpaper, List<File> wallpapers, long wallpaperIntervalMs, boolean wallpaperShuffle, boolean appGlow,
                   boolean places, int cacheCleanDays, boolean showPlaceInfo,
                   List<String[]> quotes, long quoteIntervalMs,
                   boolean prayerTimes, double prayerLatitude, double prayerLongitude, int[] prayerAdjust,
                   boolean overlayApplied) {
        this.dockApps = Collections.unmodifiableList(dockApps);
        this.hiddenApps = Collections.unmodifiableList(hiddenApps);
        this.liveTvPackage = liveTvPackage;
        this.liveTvAction = liveTvAction;
        this.sourcePanelService = sourcePanelService;
        this.sourcePanelAction = sourcePanelAction;
        this.inputAction = inputAction;
        this.columns = columns;
        this.rowsBelowDock = rowsBelowDock;
        this.shamsiDate = shamsiDate;
        this.moduleCards = moduleCards;
        this.reducedMotion = reducedMotion;
        this.vpnApp = vpnApp;
        this.showHomeSettingsShortcut = showHomeSettingsShortcut;
        this.showNetworkPill = showNetworkPill;
        this.showLiveTv = showLiveTv;
        this.backgroundColor = backgroundColor;
        this.wallpaper = wallpaper;
        this.wallpapers = Collections.unmodifiableList(wallpapers);
        this.wallpaperIntervalMs = wallpaperIntervalMs;
        this.wallpaperShuffle = wallpaperShuffle;
        this.appGlow = appGlow;
        this.places = places;
        this.cacheCleanDays = cacheCleanDays;
        this.showPlaceInfo = showPlaceInfo;
        this.quotes = Collections.unmodifiableList(quotes);
        this.quoteIntervalMs = quoteIntervalMs;
        this.prayerTimes = prayerTimes;
        this.prayerLatitude = prayerLatitude;
        this.prayerLongitude = prayerLongitude;
        this.prayerAdjust = prayerAdjust;
        this.overlayApplied = overlayApplied;
    }

    /** The folder the theme tools push into; null when external storage is unavailable. */
    static File dir(Context ctx) {
        return ctx.getExternalFilesDir(null);
    }

    static Config load(Context ctx) {
        Resources res = ctx.getResources();
        List<String> dock = new ArrayList<>(Arrays.asList(res.getStringArray(R.array.dock_apps)));
        List<String> hidden = new ArrayList<>(Arrays.asList(res.getStringArray(R.array.hidden_apps)));
        String liveTv = res.getString(R.string.live_tv_package).trim();
        String liveTvAction = res.getString(R.string.live_tv_action).trim();
        String panelService = res.getString(R.string.source_panel_service).trim();
        String panelAction = res.getString(R.string.source_panel_action).trim();
        String inputAction = res.getString(R.string.input_action).trim();
        int columns = res.getInteger(R.integer.columns);
        int rowsBelow = res.getInteger(R.integer.rows_below_dock);
        boolean shamsi = res.getBoolean(R.bool.shamsi_date);
        boolean moduleCards = res.getBoolean(R.bool.module_cards);
        boolean reducedMotion = res.getBoolean(R.bool.reduced_motion);
        String vpn = res.getString(R.string.vpn_app).trim();
        boolean homeSettings = res.getBoolean(R.bool.show_home_settings_shortcut);
        boolean networkPill = res.getBoolean(R.bool.show_network_pill);
        boolean liveTvRow = res.getBoolean(R.bool.show_live_tv);
        int background = 0xFF000000;
        boolean applied = false;

        File dir = dir(ctx);
        File file = dir != null ? new File(dir, FILE_NAME) : null;
        JSONObject json = read(file);
        if (json != null) {
            applied = true;
            dock = stringList(json, "dock_apps", dock);
            hidden = stringList(json, "hidden_apps", hidden);
            liveTv = string(json, "live_tv_package", liveTv);
            liveTvAction = string(json, "live_tv_action", liveTvAction);
            panelService = string(json, "source_panel_service", panelService);
            panelAction = string(json, "source_panel_action", panelAction);
            inputAction = string(json, "input_action", inputAction);
            columns = integer(json, "columns", columns, 1, 8);
            rowsBelow = integer(json, "rows_below_dock", rowsBelow, 0, 3);
            shamsi = bool(json, "shamsi_date", shamsi);
            moduleCards = bool(json, "module_cards", moduleCards);
            reducedMotion = bool(json, "reduced_motion", reducedMotion);
            vpn = string(json, "vpn_app", vpn);
            homeSettings = bool(json, "show_home_settings_shortcut", homeSettings);
            networkPill = bool(json, "show_network_pill", networkPill);
            liveTvRow = bool(json, "show_live_tv", liveTvRow);
            background = color(json, "background_color", background);
        }
        File wallpaper = dir != null ? new File(dir, WALLPAPER_NAME) : null;
        if (wallpaper != null && !(wallpaper.isFile() && wallpaper.length() > 0)) wallpaper = null;
        // A theme can also switch the wallpaper off while the file is still there.
        boolean wallpaperOn = !(json != null && json.has("wallpaper") && !bool(json, "wallpaper", true));
        if (!wallpaperOn) wallpaper = null;
        List<File> wallpapers = new ArrayList<>();
        File[] pics = dir != null && wallpaperOn ? new File(dir, WALLPAPERS_DIR).listFiles() : null;
        if (pics != null) {
            for (File f : pics) {
                String n = f.getName().toLowerCase(java.util.Locale.ROOT);
                if (f.isFile() && f.length() > 0 && (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))) wallpapers.add(f);
            }
            Collections.sort(wallpapers);
        }
        int wallpaperMinutes = json != null ? integer(json, "wallpaper_minutes", 30, 0, 1440) : 30;
        int wallpaperSeconds = json != null ? integer(json, "wallpaper_seconds", 0, 5, 86400) : 0;
        long wallpaperIntervalMs = wallpaperSeconds > 0 ? wallpaperSeconds * 1000L : wallpaperMinutes * 60_000L;
        boolean wallpaperShuffle = json != null && bool(json, "wallpaper_shuffle", false);
        boolean appGlow = json == null || bool(json, "app_glow", true);
        // On unless a theme says otherwise: a fresh install shows places with nothing to set up.
        boolean places = wallpaperOn && (json == null || bool(json, "places", true));
        int cacheCleanDays = json != null ? integer(json, "cache_clean_days", CacheCleaner.DEFAULT_DAYS, 0, 90)
                : CacheCleaner.DEFAULT_DAYS;
        boolean placeInfo = json == null || bool(json, "show_place_info", true);
        List<String[]> quotes = readQuotes(dir != null ? new File(dir, QUOTES_NAME) : null);
        long quoteIntervalMs = (json != null ? integer(json, "quote_minutes", 10, 1, 1440) : 10) * 60_000L;
        // Prayer times need a place: off unless the theme turns them on and gives both coordinates.
        double prayerLat = json != null ? decimal(json, "prayer_latitude", Double.NaN, -66, 66) : Double.NaN;
        double prayerLng = json != null ? decimal(json, "prayer_longitude", Double.NaN, -180, 180) : Double.NaN;
        boolean prayer = json != null && bool(json, "prayer_times", false) && !Double.isNaN(prayerLat) && !Double.isNaN(prayerLng);
        int[] prayerAdjust = new int[5];
        Object adjust = json != null ? json.opt("prayer_adjust") : null;
        if (adjust instanceof JSONArray && ((JSONArray) adjust).length() == 5) {
            for (int i = 0; i < 5; i++) {
                Object v = ((JSONArray) adjust).opt(i);
                int m = v instanceof Number ? ((Number) v).intValue() : 0;
                prayerAdjust[i] = Math.max(-15, Math.min(15, m));
            }
        }

        return new Config(dock, hidden, liveTv, liveTvAction, panelService, panelAction, inputAction,
                Math.max(1, columns), Math.max(0, rowsBelow), shamsi, moduleCards, reducedMotion,
                vpn, homeSettings, networkPill, liveTvRow, background, wallpaper, wallpapers, wallpaperIntervalMs, wallpaperShuffle, appGlow,
                places, cacheCleanDays, placeInfo, quotes, quoteIntervalMs, prayer, prayerLat, prayerLng, prayerAdjust, applied);
    }

    /** Reads and parses the overlay; any problem means "no overlay", never a crash on the home screen. */
    private static JSONObject read(File file) {
        if (file == null || !file.isFile()) return null;
        if (file.length() > 64 * 1024) {
            Log.w(TAG, "ignoring " + file + ": larger than 64 KB");
            return null;
        }
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[(int) file.length()];
            int n = 0, r;
            while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
            String text = new String(buf, 0, n, StandardCharsets.UTF_8);
            if (text.startsWith("﻿")) text = text.substring(1);   // Windows editors add a BOM
            return new JSONObject(text);
        } catch (Exception e) {
            Log.w(TAG, "ignoring " + file + ": " + e.getMessage());
            return null;
        }
    }

    /** One quote per line, "text | source" (the source is optional); blank lines and # comments skipped. */
    static List<String[]> parseQuotes(String text) {
        List<String[]> out = new ArrayList<>();
        for (String line : text.split("\r?\n")) {
            line = line.trim();
            if (line.startsWith("\uFEFF")) line = line.substring(1).trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int bar = line.lastIndexOf('|');
            String quote = (bar >= 0 ? line.substring(0, bar) : line).trim();
            String source = bar >= 0 ? line.substring(bar + 1).trim() : "";
            if (!quote.isEmpty()) out.add(new String[]{quote, source});
        }
        return out;
    }

    private static List<String[]> readQuotes(File file) {
        if (file == null || !file.isFile() || file.length() == 0 || file.length() > 64 * 1024) return new ArrayList<>();
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[(int) file.length()];
            int n = 0, r;
            while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
            return parseQuotes(new String(buf, 0, n, StandardCharsets.UTF_8));
        } catch (Exception e) {
            Log.w(TAG, "ignoring " + file + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private static String string(JSONObject o, String key, String fallback) {
        Object v = o.opt(key);
        return v instanceof String ? ((String) v).trim() : fallback;
    }

    private static boolean bool(JSONObject o, String key, boolean fallback) {
        Object v = o.opt(key);
        return v instanceof Boolean ? (Boolean) v : fallback;
    }

    private static int integer(JSONObject o, String key, int fallback, int min, int max) {
        Object v = o.opt(key);
        if (!(v instanceof Number)) return fallback;
        int i = ((Number) v).intValue();
        return i < min || i > max ? fallback : i;
    }

    private static double decimal(JSONObject o, String key, double fallback, double min, double max) {
        Object v = o.opt(key);
        if (!(v instanceof Number)) return fallback;
        double d = ((Number) v).doubleValue();
        return Double.isNaN(d) || d < min || d > max ? fallback : d;
    }

    private static int color(JSONObject o, String key, int fallback) {
        Object v = o.opt(key);
        if (!(v instanceof String)) return fallback;
        try {
            int c = Color.parseColor(((String) v).trim());
            return c | 0xFF000000;   // always opaque: the window behind is black anyway
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static List<String> stringList(JSONObject o, String key, List<String> fallback) {
        Object v = o.opt(key);
        if (!(v instanceof JSONArray)) return fallback;
        JSONArray a = (JSONArray) v;
        List<String> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            Object item = a.opt(i);
            if (item instanceof String && !((String) item).trim().isEmpty()) out.add(((String) item).trim());
        }
        return out;
    }
}
