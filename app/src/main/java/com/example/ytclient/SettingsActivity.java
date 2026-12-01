package com.example.ytclient;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.view.MenuItem;
import android.webkit.WebSettings;
import android.widget.EditText;
import android.widget.Toast;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SettingsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
        getFragmentManager().beginTransaction()
                .replace(android.R.id.content, new SettingsFragment())
                .commit();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public static class SettingsFragment extends PreferenceFragment {

        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            addPreferencesFromResource(R.xml.preferences);

            bindAction("clear_cache", "clear_cache", "Cache cleared");
            bindAction("clear_cookies", "clear_cookies", "Cookies cleared");
            bindAction("clear_all", "clear_all", "All browsing data cleared");

            findPreference("licenses").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    startActivity(new Intent(getActivity(), AboutActivity.class));
                    return true;
                }
            });

            findPreference("export_settings").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_SUBJECT, "RustPipe settings backup");
                    i.putExtra(Intent.EXTRA_TEXT, SettingsBackup.export(getActivity()));
                    startActivity(Intent.createChooser(i, "Save settings backup"));
                    return true;
                }
            });

            findPreference("import_settings").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    final EditText et = new EditText(getActivity());
                    et.setHint("Paste backup text here");
                    et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                    et.setMinLines(3);
                    new AlertDialog.Builder(getActivity())
                            .setTitle("Import settings")
                            .setView(et)
                            .setPositiveButton("Import", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    try {
                                        int n = SettingsBackup.importJson(getActivity(), et.getText().toString());
                                        Toast.makeText(getActivity(), n + " settings restored", Toast.LENGTH_SHORT).show();
                                        getActivity().recreate();
                                    } catch (Exception e) {
                                        Toast.makeText(getActivity(), "That is not a valid backup", Toast.LENGTH_SHORT).show();
                                    }
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    return true;
                }
            });

            findPreference("reset").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    new AlertDialog.Builder(getActivity())
                            .setTitle("Reset all settings?")
                            .setPositiveButton("Reset", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    PreferenceManager.getDefaultSharedPreferences(getActivity())
                                            .edit().clear().commit();
                                    getActivity().recreate();
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    return true;
                }
            });

            findPreference("engines").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    startActivity(new Intent(getActivity(), EngineManagerActivity.class));
                    return true;
                }
            });

            fillAbout();
        }

        private void bindAction(String key, final String action, final String message) {
            findPreference(key).setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
                @Override
                public boolean onPreferenceClick(Preference preference) {
                    if (MainActivity.instance != null) {
                        MainActivity.instance.doAction(action);
                        Toast.makeText(getActivity(), message, Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }
            });
        }

        private void fillAbout() {
            String chrome = "?";
            try {
                String ua = WebSettings.getDefaultUserAgent(getActivity());
                Matcher m = Pattern.compile("Chrome/([\\d.]+)").matcher(ua);
                if (m.find()) chrome = m.group(1);
            } catch (Exception ignored) {
            }
            ActivityManager am = (ActivityManager) getActivity().getSystemService(Context.ACTIVITY_SERVICE);
            findPreference("about").setSummary("Engine: System WebView (Chromium " + chrome + ")\n"
                    + "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                    + "App memory limit: " + am.getMemoryClass() + " MB\n"
                    + "RustPipe 1.2");
            findPreference("certs").setSummary("Uses the Android system certificate store. "
                    + "Very old Android versions may lack newer root certificates; "
                    + "an engine with its own store can be added later.");
        }
    }
}
