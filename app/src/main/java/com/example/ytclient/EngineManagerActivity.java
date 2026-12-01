package com.example.ytclient;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.ytclient.download.Downloader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;

/** Shows the engines in this build and lets you install any release of the app from GitHub (upgrade or downgrade). */
public class EngineManagerActivity extends Activity {

    private SharedPreferences state;
    private final Handler main = new Handler(Looper.getMainLooper());
    private EditText repoInput;
    private TextView status;
    private LinearLayout releasesBox;

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String s, float size, int topPad) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setPadding(0, dp(topPad), 0, dp(4));
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        state = getSharedPreferences("state", MODE_PRIVATE);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(16));

        root.addView(text("Engines in this build", 18, 4));
        root.addView(text("System WebView (active)\n" + webViewInfo(), 14, 4));
        root.addView(text("GeckoView\nNot included in this build. A Gecko build needs Android 5.0+ and is "
                + "published as a separate APK in Releases.", 14, 8));

        Button licenses = new Button(this);
        licenses.setText("Changelog and licenses");
        licenses.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(EngineManagerActivity.this, AboutActivity.class));
            }
        });
        root.addView(licenses);

        root.addView(text("Builds and updates", 18, 20));
        root.addView(text("Enter your GitHub repository (owner/name), check its releases and install any of them "
                + "over this app. Builds can contain different engines. Going back to an older version usually "
                + "needs you to uninstall the app first (Android blocks downgrades), so export your settings first.",
                13, 4));

        repoInput = new EditText(this);
        repoInput.setSingleLine(true);
        repoInput.setHint("owner/repository");
        repoInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        repoInput.setText(state.getString("update_repo", ""));
        root.addView(repoInput);

        Button check = new Button(this);
        check.setText("Check releases");
        check.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkReleases(); }
        });
        root.addView(check);

        Button dl = new Button(this);
        dl.setText("Open Downloads (to install a downloaded APK)");
        dl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(EngineManagerActivity.this, DownloadsActivity.class));
            }
        });
        root.addView(dl);

        status = text("", 13, 8);
        root.addView(status);
        releasesBox = new LinearLayout(this);
        releasesBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(releasesBox);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    private String webViewInfo() {
        String chrome = "?";
        try {
            Matcher m = Pattern.compile("Chrome/([\\d.]+)").matcher(WebSettings.getDefaultUserAgent(this));
            if (m.find()) chrome = m.group(1);
        } catch (Exception ignored) {
        }
        String provider = "";
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                android.content.pm.PackageInfo pi = WebView.getCurrentWebViewPackage();
                if (pi != null) provider = "\nProvider: " + pi.packageName + " " + pi.versionName
                        + "\n(on Android 5+ you can update or downgrade this WebView like any app)";
            } catch (Exception ignored) {
            }
        }
        return "Chromium " + chrome + provider;
    }

    // ------------------------------------------------------------------ releases

    private void checkReleases() {
        final String repo = repoInput.getText().toString().trim();
        if (!repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) {
            Toast.makeText(this, "Use the form owner/repository", Toast.LENGTH_SHORT).show();
            return;
        }
        state.edit().putString("update_repo", repo).apply();
        status.setText("Checking...");
        releasesBox.removeAllViews();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONArray arr = fetch("https://api.github.com/repos/" + repo + "/releases");
                    main.post(new Runnable() {
                        @Override public void run() { showReleases(arr); }
                    });
                } catch (final Exception e) {
                    main.post(new Runnable() {
                        @Override public void run() {
                            status.setText("Could not load releases: " + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private JSONArray fetch(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        if (c instanceof HttpsURLConnection && Build.VERSION.SDK_INT < 21) {
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, null, null);
            ((HttpsURLConnection) c).setSSLSocketFactory(new Tls12SocketFactory(ctx.getSocketFactory()));
        }
        c.setRequestProperty("User-Agent", "RustPipe");
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        int code = c.getResponseCode();
        if (code != 200) {
            throw new Exception("GitHub returned " + code
                    + (code == 404 ? " (repository not found or it has no releases)" : ""));
        }
        InputStream in = c.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return new JSONArray(bo.toString("UTF-8"));
    }

    private void showReleases(JSONArray arr) {
        releasesBox.removeAllViews();
        if (arr.length() == 0) {
            status.setText("No releases yet. Push a tag like v1.2 to create one.");
            return;
        }
        status.setText("Tap a release to choose an APK.");
        int count = Math.min(arr.length(), 15);
        for (int i = 0; i < count; i++) {
            final JSONObject rel = arr.optJSONObject(i);
            if (rel == null) continue;
            String tag = rel.optString("tag_name");
            String name = rel.optString("name");
            String date = rel.optString("published_at");
            if (date.length() > 10) date = date.substring(0, 10);
            String label = tag + (rel.optBoolean("prerelease") ? " (pre-release)" : "")
                    + "\n" + date + (name.length() > 0 && !name.equals(tag) ? "  -  " + name : "");
            TextView row = text(label, 15, 10);
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showAssets(rel); }
            });
            releasesBox.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private void showAssets(final JSONObject rel) {
        JSONArray assets = rel.optJSONArray("assets");
        final List<String> names = new ArrayList<String>();
        final List<String> urls = new ArrayList<String>();
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.optJSONObject(i);
                if (a == null) continue;
                String n = a.optString("name");
                if (n.toLowerCase().endsWith(".apk")) {
                    names.add(n + "  (" + Math.round(a.optLong("size") / 1048576.0) + " MB)");
                    urls.add(a.optString("browser_download_url"));
                }
            }
        }
        final String page = rel.optString("html_url");
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(rel.optString("tag_name"));
        if (names.isEmpty()) {
            b.setMessage("This release has no APK files.");
        } else {
            b.setItems(names.toArray(new String[0]), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    Downloader.start(EngineManagerActivity.this, urls.get(which), true, new Downloader.Callback() {
                        @Override public void onQueued(String fileName) {
                            Toast.makeText(EngineManagerActivity.this,
                                    "Downloading " + fileName + ". When done, open Downloads and tap it to install.",
                                    Toast.LENGTH_LONG).show();
                        }
                        @Override public void onError(String message) {
                            Toast.makeText(EngineManagerActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
        }
        if (page.length() > 0) {
            b.setNeutralButton("Open release page", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(page)));
                }
            });
        }
        b.setNegativeButton("Close", null);
        b.show();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
