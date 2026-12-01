package com.example.ytclient;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.ytclient.engine.BrowserEngine;

/**
 * Keeps a private copy of the sign-in cookies, outside the engine, so they can be restored if the engine's
 * cookies are lost or a different engine is used. Stored in the app's private storage.
 */
public final class CookieVault {
    private static final String FILE = "vault";
    private static final String KEY = "cookies";

    private CookieVault() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    private static boolean hasLogin(String json) {
        return json != null && (json.contains("SAPISID") || json.contains("LOGIN_INFO"));
    }

    public static void save(Context c, BrowserEngine e) {
        String cur = e.exportCookies();
        if (hasLogin(cur)) sp(c).edit().putString(KEY, cur).apply();
    }

    public static void restoreIfNeeded(Context c, BrowserEngine e) {
        String saved = sp(c).getString(KEY, null);
        if (!hasLogin(saved)) return;
        if (!hasLogin(e.exportCookies())) e.importCookies(saved);
    }

    public static void clear(Context c) {
        sp(c).edit().remove(KEY).apply();
    }
}
