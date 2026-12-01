package com.example.ytclient;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.preference.PreferenceManager;

import java.util.TreeMap;

/** Typed access to the settings. Defaults here must match res/xml/preferences.xml. */
public final class Prefs {
    public static final String ENGINE = "engine";
    public static final String RENDER_MODE = "render_mode";
    public static final String UA_MODE = "ua_mode";
    public static final String CUSTOM_UA = "custom_ua";
    public static final String TEXT_ZOOM = "text_zoom";
    public static final String SHOW_BOTTOM_BAR = "show_bottom_bar";
    public static final String START_PAGE = "start_page";
    public static final String ORIENTATION = "orientation";
    public static final String FULLSCREEN_APP = "fullscreen_app";
    public static final String KEEP_SCREEN_ON = "keep_screen_on";
    public static final String DARK_THEME = "dark_theme";
    public static final String HIDE_YT_NAV = "hide_yt_nav";
    public static final String HIDE_TOPBAR = "hide_topbar";
    public static final String HIDE_SHORTS = "hide_shorts";
    public static final String HIDE_COMMENTS = "hide_comments";
    public static final String HIDE_RELATED = "hide_related";
    public static final String CUSTOM_CSS = "custom_css";
    public static final String BACKGROUND_PLAY = "background_play";
    public static final String PLAYBACK_SPEED = "playback_speed";
    public static final String MAX_QUALITY = "max_quality";
    public static final String LOW_RAM = "low_ram_mode";
    public static final String BLOCK_IMAGES = "block_images";
    public static final String REDUCE_ANIMATIONS = "reduce_animations";
    public static final String CLEAR_CACHE_ON_TRIM = "clear_cache_on_trim";
    public static final String DISCARD_MINUTES = "discard_minutes";
    public static final String SHOW_MEM_METER = "show_mem_meter";
    public static final String CLEAR_ON_EXIT = "clear_on_exit";

    public static final String CODEC_MODE = "codec_mode";
    public static final String LIMIT_30FPS = "limit_30fps";
    public static final String UI_MODE = "ui_mode";
    public static final String COOKIE_VAULT = "cookie_vault";

    private static final String[] BOOL_KEYS = {SHOW_BOTTOM_BAR, FULLSCREEN_APP, KEEP_SCREEN_ON, DARK_THEME,
            HIDE_YT_NAV, HIDE_TOPBAR, HIDE_SHORTS, HIDE_COMMENTS, HIDE_RELATED, BACKGROUND_PLAY, LIMIT_30FPS, COOKIE_VAULT,
            LOW_RAM, BLOCK_IMAGES, REDUCE_ANIMATIONS, CLEAR_CACHE_ON_TRIM, SHOW_MEM_METER, CLEAR_ON_EXIT};
    private static final String[] STRING_KEYS = {ENGINE, RENDER_MODE, UA_MODE, CUSTOM_UA, TEXT_ZOOM, START_PAGE,
            ORIENTATION, CUSTOM_CSS, PLAYBACK_SPEED, MAX_QUALITY, DISCARD_MINUTES, CODEC_MODE, UI_MODE};

    public static boolean isBoolKey(String k) {
        for (String x : BOOL_KEYS) if (x.equals(k)) return true;
        return false;
    }

    public static boolean isStringKey(String k) {
        for (String x : STRING_KEYS) if (x.equals(k)) return true;
        return false;
    }

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = PreferenceManager.getDefaultSharedPreferences(c.getApplicationContext());
    }

    private boolean b(String k, boolean def) { return sp.getBoolean(k, def); }

    private String s(String k, String def) {
        String v = sp.getString(k, def);
        return v == null ? def : v;
    }

    private int i(String k, int def) {
        try { return Integer.parseInt(s(k, String.valueOf(def))); } catch (Exception e) { return def; }
    }

    public void setString(String k, String v) { sp.edit().putString(k, v).apply(); }

    /** Changes whenever any setting changes. */
    public String signature() {
        return new TreeMap<String, Object>(sp.getAll()).toString();
    }

    public String renderMode() { return s(RENDER_MODE, "auto"); }
    public String uaMode() { return s(UA_MODE, "mobile"); }
    public boolean isDesktop() { return "desktop".equals(uaMode()); }
    public String customUa() { return s(CUSTOM_UA, ""); }
    public int textZoom() { return i(TEXT_ZOOM, 100); }

    public boolean showBottomBar() { return b(SHOW_BOTTOM_BAR, true); }
    public String startPage() { return s(START_PAGE, "home"); }
    public String orientation() { return s(ORIENTATION, "auto"); }
    public boolean fullscreenApp() { return b(FULLSCREEN_APP, false); }
    public boolean keepScreenOn() { return b(KEEP_SCREEN_ON, false); }
    public boolean darkTheme() { return b(DARK_THEME, false); }

    public boolean hideYtNav() { return b(HIDE_YT_NAV, true) && showBottomBar(); }
    public boolean hideTopbar() { return b(HIDE_TOPBAR, false); }
    public boolean hideShorts() { return b(HIDE_SHORTS, false); }
    public boolean hideComments() { return b(HIDE_COMMENTS, false); }
    public boolean hideRelated() { return b(HIDE_RELATED, false); }
    public String customCss() { return s(CUSTOM_CSS, ""); }

    public boolean backgroundPlay() { return b(BACKGROUND_PLAY, false); }
    public double playbackSpeed() {
        try { return Double.parseDouble(s(PLAYBACK_SPEED, "1")); } catch (Exception e) { return 1.0; }
    }
    /** 0 = auto. */
    public int maxQuality() { return i(MAX_QUALITY, 0); }

    public boolean lowRam() { return b(LOW_RAM, false); }
    public boolean blockImages() { return b(BLOCK_IMAGES, false); }
    public boolean reduceAnimations() { return b(REDUCE_ANIMATIONS, false) || lowRam(); }
    public boolean clearCacheOnTrim() { return b(CLEAR_CACHE_ON_TRIM, true) || lowRam(); }
    public int discardMinutes() {
        int v = i(DISCARD_MINUTES, 0);
        if (v == 0 && lowRam()) v = 2;
        return v;
    }
    public boolean showMemMeter() { return b(SHOW_MEM_METER, false); }
    public boolean clearOnExit() { return b(CLEAR_ON_EXIT, false); }

    /** auto | h264 */
    public String codecMode() { return s(CODEC_MODE, "auto"); }
    public boolean limit30fps() { return b(LIMIT_30FPS, false); }

    /** auto | classic | modern. Auto = modern on Android 5.0+. */
    public boolean modernUi() {
        String m = s(UI_MODE, "auto");
        if ("modern".equals(m)) return true;
        if ("classic".equals(m)) return false;
        return Build.VERSION.SDK_INT >= 21;
    }

    public boolean cookieVault() { return b(COOKIE_VAULT, false); }
}
