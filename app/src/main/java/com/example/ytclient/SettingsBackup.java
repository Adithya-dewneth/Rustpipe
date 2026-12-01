package com.example.ytclient;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.Map;

/** Exports / imports the app settings as a JSON text (settings only, not sign-in data). */
public final class SettingsBackup {
    private SettingsBackup() {}

    public static String export(Context c) {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(c);
        JSONObject root = new JSONObject();
        try {
            JSONObject s = new JSONObject();
            for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                String k = e.getKey();
                Object v = e.getValue();
                if ((Prefs.isBoolKey(k) && v instanceof Boolean)
                        || (Prefs.isStringKey(k) && v instanceof String)) {
                    s.put(k, v);
                }
            }
            root.put("app", "rustpipe");
            root.put("version", 1);
            root.put("settings", s);
        } catch (JSONException ignored) {
        }
        return root.toString();
    }

    /** @return number of settings restored */
    public static int importJson(Context c, String json) throws JSONException {
        JSONObject s = new JSONObject(json.trim()).getJSONObject("settings");
        SharedPreferences.Editor ed = PreferenceManager.getDefaultSharedPreferences(c).edit();
        int n = 0;
        Iterator<String> it = s.keys();
        while (it.hasNext()) {
            String k = it.next();
            Object v = s.get(k);
            if (Prefs.isBoolKey(k) && v instanceof Boolean) {
                ed.putBoolean(k, (Boolean) v);
                n++;
            } else if (Prefs.isStringKey(k) && v instanceof String) {
                ed.putString(k, (String) v);
                n++;
            }
        }
        ed.apply();
        return n;
    }
}
