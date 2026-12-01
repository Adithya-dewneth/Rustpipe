package com.example.ytclient;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AboutActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }

        StringBuilder sb = new StringBuilder();
        sb.append("RustPipe ").append(version).append('\n');
        sb.append(getString(R.string.app_copyright)).append("\n\n");
        sb.append(engineInfo()).append("\n\n");
        sb.append("CHANGELOG\n\n").append(raw(R.raw.changelog)).append("\n\n");
        sb.append("LEGAL AND OPEN-SOURCE LICENSES\n\n").append(raw(R.raw.licenses));

        TextView tv = new TextView(this);
        tv.setText(sb.toString());
        tv.setTextSize(13);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        setContentView(sv);
    }

    private String engineInfo() {
        String chrome = "?";
        try {
            Matcher m = Pattern.compile("Chrome/([\\d.]+)").matcher(WebSettings.getDefaultUserAgent(this));
            if (m.find()) chrome = m.group(1);
        } catch (Exception ignored) {
        }
        String provider = "";
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                PackageInfo pi = WebView.getCurrentWebViewPackage();
                if (pi != null) provider = "\nWebView provider: " + pi.packageName + " " + pi.versionName;
            } catch (Exception ignored) {
            }
        }
        return "Engine: System WebView (Chromium " + chrome + ")" + provider
                + "\nAndroid " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
    }

    private String raw(int id) {
        try {
            InputStream in = getResources().openRawResource(id);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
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
