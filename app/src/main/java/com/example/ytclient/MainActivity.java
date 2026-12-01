package com.example.ytclient;

import android.accounts.AccountManager;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.ytclient.download.Downloader;
import com.example.ytclient.engine.BrowserEngine;
import com.example.ytclient.engine.EngineFactory;

public class MainActivity extends Activity implements BrowserEngine.Host {

    /** Lets the settings screen run actions (clear cache, ...) on the live engine. */
    static MainActivity instance;

    private static final int REQ_ACCOUNT = 7;
    private static final String MUSIC = "https://music.youtube.com";

    private Prefs prefs;
    private SharedPreferences state;
    private BrowserEngine engine;

    private FrameLayout root;
    private FrameLayout content;
    private LinearLayout bottomBar;
    private ProgressBar progress;
    private TextView memMeter;
    private final NavIcon[] nav = new NavIcon[5];

    private View customView;
    private Runnable customViewHidden;

    private final Handler handler = new Handler();
    private String appliedSignature = "";
    private String injectScript = "";
    private boolean serviceRunning;
    private boolean music;
    private boolean modernUi;

    private boolean discarded;
    private String discardedUrl;
    private Runnable discardTask;

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        prefs = new Prefs(this);
        state = getSharedPreferences("state", MODE_PRIVATE);

        buildUi();
        engine = EngineFactory.create(this, this);
        content.addView(engine.getView(), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        applyPrefs();
        if (prefs.cookieVault()) CookieVault.restoreIfNeeded(this, engine);
        engine.load(resolveStartUrl(getIntent(), savedInstanceState));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String u = urlFromIntent(intent);
        if (u != null) engine.load(u);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        String url = engine.getUrl();
        if (url != null) out.putString("url", url);
    }

    @Override
    protected void onStart() {
        super.onStart();
        cancelDiscard();
        if (discarded) {
            discarded = false;
            if (discardedUrl != null) engine.load(discardedUrl);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        engine.resume();
        String sig = prefs.signature();
        if (!sig.equals(appliedSignature)) {
            applyPrefs();
            engine.reload();
        }
    }

    @Override
    protected void onPause() {
        saveLastUrl();
        if (prefs.cookieVault()) CookieVault.save(this, engine);
        if (!prefs.backgroundPlay()) engine.pause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        if (!prefs.backgroundPlay()) scheduleDiscard();
        super.onStop();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (prefs.clearCacheOnTrim() && level >= TRIM_MEMORY_RUNNING_LOW) {
            engine.clearCache();
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        engine.clearCache();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopPlaybackService();
        if (isFinishing() && prefs.clearOnExit()) {
            engine.clearAllData();
            CookieVault.clear(this);
        }
        if (instance == this) instance = null;
        engine.destroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            onHideCustomView();
        } else if (engine.canGoBack()) {
            engine.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // ------------------------------------------------------------------ UI

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.getProgressDrawable().setColorFilter(0xFFFF6A1A, PorterDuff.Mode.SRC_IN);
        progress.setVisibility(View.INVISIBLE);
        col.addView(progress, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));

        content = new FrameLayout(this);
        col.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(0xFF0F0F0F);
        String[] labels = {"Home", "Search", "Subs", "Library", "More"};
        for (int i = 0; i < 5; i++) {
            nav[i] = new NavIcon(this, i, labels[i]);
            bottomBar.addView(nav[i], new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        }
        col.addView(bottomBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        root.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        memMeter = new TextView(this);
        memMeter.setTextSize(10);
        memMeter.setTextColor(0xFF00FF66);
        memMeter.setBackgroundColor(0xAA000000);
        memMeter.setPadding(dp(6), dp(2), dp(6), dp(2));
        memMeter.setVisibility(View.GONE);
        root.addView(memMeter, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END));

        setContentView(root);

        nav[NavIcon.HOME].setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { engine.load(music ? MUSIC + "/" : base() + "/"); }
        });
        nav[NavIcon.HOME].setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { engine.reload(); return true; }
        });
        nav[NavIcon.SEARCH].setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSearch(); }
        });
        nav[NavIcon.SUBS].setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                engine.load(music ? MUSIC + "/explore" : base() + "/feed/subscriptions");
            }
        });
        nav[NavIcon.LIBRARY].setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                engine.load(music ? MUSIC + "/library" : base() + "/feed/library");
            }
        });
        nav[NavIcon.MENU].setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showMenu(v); }
        });
    }

    private Drawable navBackground() {
        if (modernUi && Build.VERSION.SDK_INT >= 21) return Api21.ripple();
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(0x22FFFFFF));
        sld.addState(new int[]{}, new ColorDrawable(0x00000000));
        return sld;
    }

    private void setMusic(boolean m) {
        if (music == m) return;
        music = m;
        nav[NavIcon.SUBS].setLabel(m ? "Explore" : "Subs");
    }

    private void updateNav(String url) {
        int sel = -1;
        if (url != null) {
            Uri u = Uri.parse(url);
            String host = u.getHost();
            setMusic(host != null && host.endsWith("music.youtube.com"));
            String p = u.getPath();
            if (music) {
                if (p == null || p.length() == 0 || p.equals("/")) sel = NavIcon.HOME;
                else if (p.startsWith("/search")) sel = NavIcon.SEARCH;
                else if (p.startsWith("/explore")) sel = NavIcon.SUBS;
                else if (p.startsWith("/library")) sel = NavIcon.LIBRARY;
            } else {
                if (p == null || p.length() == 0 || p.equals("/")) sel = NavIcon.HOME;
                else if (p.startsWith("/results")) sel = NavIcon.SEARCH;
                else if (p.startsWith("/feed/subscriptions")) sel = NavIcon.SUBS;
                else if (p.startsWith("/feed/library") || p.startsWith("/feed/history")
                        || p.startsWith("/playlist")) sel = NavIcon.LIBRARY;
            }
        }
        for (int i = 0; i < nav.length; i++) nav[i].setSelectedItem(i == sel);
    }

    private void showSearch() {
        final EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setHint(music ? "Search YouTube Music" : "Search YouTube");
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("Search")
                .setView(et)
                .setPositiveButton("Search", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        doSearch(et.getText().toString());
                    }
                })
                .setNegativeButton("Cancel", null)
                .create();
        et.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    doSearch(v.getText().toString());
                    dlg.dismiss();
                    return true;
                }
                return false;
            }
        });
        dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dlg.show();
        et.requestFocus();
    }

    private void doSearch(String q) {
        q = q.trim();
        if (q.length() == 0) return;
        if (music) engine.load(MUSIC + "/search?q=" + Uri.encode(q));
        else engine.load(base() + "/results?search_query=" + Uri.encode(q));
    }

    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        Menu m = pm.getMenu();
        m.add(0, 1, 0, "Reload");
        m.add(0, 2, 1, "Share link");
        m.add(0, 3, 2, "Copy link");
        MenuItem desk = m.add(0, 4, 3, "Desktop site");
        desk.setCheckable(true);
        desk.setChecked(prefs.isDesktop());
        m.add(0, 8, 4, music ? "Switch to YouTube" : "Switch to YouTube Music");
        m.add(0, 9, 5, "Sign in with phone account");
        m.add(0, 6, 6, "Download this page");
        m.add(0, 7, 7, "Downloads");
        m.add(0, 10, 8, "Engines and updates");
        m.add(0, 5, 9, "Settings");
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                switch (item.getItemId()) {
                    case 1: engine.reload(); return true;
                    case 2: shareLink(); return true;
                    case 3: copyLink(); return true;
                    case 4: toggleDesktop(); return true;
                    case 5:
                        startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                        return true;
                    case 6: downloadCurrentPage(); return true;
                    case 7:
                        startActivity(new Intent(MainActivity.this, DownloadsActivity.class));
                        return true;
                    case 8: engine.load(music ? base() + "/" : MUSIC + "/"); return true;
                    case 9: pickAccount(); return true;
                    case 10:
                        startActivity(new Intent(MainActivity.this, EngineManagerActivity.class));
                        return true;
                    default: return false;
                }
            }
        });
        pm.show();
    }

    private void shareLink() {
        String url = engine.getUrl();
        if (url == null) return;
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, url);
        startActivity(Intent.createChooser(i, "Share link"));
    }

    private void copyLink() {
        String url = engine.getUrl();
        if (url == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("link", url));
        Toast.makeText(this, "Link copied", Toast.LENGTH_SHORT).show();
    }

    /** Hands the current page link to the download providers (see docs/DOWNLOAD_PROVIDERS.md). */
    private void downloadCurrentPage() {
        String url = engine.getUrl();
        if (url == null) return;
        Downloader.start(this, url, false, new Downloader.Callback() {
            @Override public void onQueued(String fileName) {
                Toast.makeText(MainActivity.this, "Downloading " + fileName, Toast.LENGTH_SHORT).show();
            }
            @Override public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void toggleDesktop() {
        boolean toDesktop = !prefs.isDesktop();
        prefs.setString(Prefs.UA_MODE, toDesktop ? "desktop" : "mobile");
        applyPrefs();
        String url = engine.getUrl();
        if (url == null) url = base() + "/";
        url = toDesktop ? url.replace("//m.youtube.com", "//www.youtube.com")
                : url.replace("//www.youtube.com", "//m.youtube.com");
        engine.load(url);
    }

    // ------------------------------------------------------------------ phone account

    /** Lets the user pick one of the phone's Google accounts and opens Google sign-in with that address filled in. */
    private void pickAccount() {
        try {
            Intent i;
            String[] types = new String[]{"com.google"};
            if (Build.VERSION.SDK_INT >= 26) {
                i = AccountManager.newChooseAccountIntent(null, null, types, null, null, null, null);
            } else {
                i = AccountManager.newChooseAccountIntent(null, null, types, false, null, null, null, null);
            }
            startActivityForResult(i, REQ_ACCOUNT);
        } catch (Exception e) {
            Toast.makeText(this, "No Google account picker on this device", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ACCOUNT && resultCode == RESULT_OK && data != null) {
            String name = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
            if (name == null) return;
            String url = "https://accounts.google.com/ServiceLogin?service=youtube&hl=en&passive=false"
                    + "&continue=" + Uri.encode("https://m.youtube.com/")
                    + "&Email=" + Uri.encode(name) + "&login_hint=" + Uri.encode(name);
            engine.load(url);
            Toast.makeText(this, "Enter your password on the Google page. If Google refuses to sign in "
                    + "inside this browser, that is a Google restriction on embedded browsers.", Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------------ URLs

    private String base() {
        return prefs.isDesktop() ? "https://www.youtube.com" : "https://m.youtube.com";
    }

    private String resolveStartUrl(Intent intent, Bundle saved) {
        String fromIntent = urlFromIntent(intent);
        if (fromIntent != null) return fromIntent;
        if (saved != null && saved.getString("url") != null) return saved.getString("url");
        String sp = prefs.startPage();
        if ("subs".equals(sp)) return base() + "/feed/subscriptions";
        if ("music".equals(sp)) return MUSIC + "/";
        if ("last".equals(sp)) {
            String last = state.getString("last_url", null);
            if (last != null) return last;
        }
        return base() + "/";
    }

    private String urlFromIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return null;
        Uri u = intent.getData();
        if (u == null || u.getHost() == null) return null;
        String host = u.getHost();
        if (host.equals("youtu.be")) {
            String id = u.getLastPathSegment();
            if (id == null) return null;
            String t = u.getQueryParameter("t");
            return base() + "/watch?v=" + Uri.encode(id) + (t != null ? "&t=" + Uri.encode(t) : "");
        }
        if ((host.equals("www.youtube.com") || host.equals("youtube.com")) && !prefs.isDesktop()) {
            return u.buildUpon().authority("m.youtube.com").build().toString();
        }
        return u.toString();
    }

    private void saveLastUrl() {
        String url = engine.getUrl();
        if (url != null && url.contains("youtube.com")) {
            state.edit().putString("last_url", url).apply();
        }
    }

    // ------------------------------------------------------------------ settings

    private void applyPrefs() {
        engine.setUserAgentMode(prefs.uaMode(), prefs.customUa());
        engine.setTextZoom(prefs.textZoom());
        engine.setBlockImages(prefs.blockImages());
        engine.setRenderMode(prefs.renderMode());
        injectScript = Injector.build(prefs);
        applyDarkCookie();

        modernUi = prefs.modernUi();
        for (NavIcon n : nav) {
            n.setModern(modernUi);
            n.setBackground(navBackground());
        }
        if (Build.VERSION.SDK_INT >= 21) Api21.setElevation(bottomBar, modernUi ? dp(8) : 0);

        String o = prefs.orientation();
        if ("portrait".equals(o)) setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else if ("landscape".equals(o)) setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        else setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        bottomBar.setVisibility(prefs.showBottomBar() ? View.VISIBLE : View.GONE);
        updateWindowFlags();

        if (prefs.showMemMeter()) {
            memMeter.setVisibility(View.VISIBLE);
            handler.removeCallbacks(memTick);
            handler.post(memTick);
        } else {
            memMeter.setVisibility(View.GONE);
        }

        if (prefs.backgroundPlay() && !serviceRunning) startPlaybackService();
        if (!prefs.backgroundPlay() && serviceRunning) stopPlaybackService();

        appliedSignature = prefs.signature();
    }

    private void updateWindowFlags() {
        Window w = getWindow();
        if (prefs.keepScreenOn() || customView != null) {
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if (prefs.fullscreenApp() || customView != null) {
            w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
    }

    /** Asks YouTube for dark/default theme through its PREF cookie (f6=400 is dark). */
    private void applyDarkCookie() {
        boolean want = prefs.darkTheme();
        boolean applied = state.getBoolean("dark_applied", false);
        if (!want && !applied) return;

        CookieManager cm = CookieManager.getInstance();
        String all = cm.getCookie("https://m.youtube.com");
        String pref = "";
        if (all != null) {
            for (String part : all.split(";")) {
                part = part.trim();
                if (part.startsWith("PREF=")) pref = part.substring(5);
            }
        }
        StringBuilder out = new StringBuilder();
        if (pref.length() > 0) {
            for (String kv : pref.split("&")) {
                if (kv.length() == 0 || kv.startsWith("f6=")) continue;
                if (out.length() > 0) out.append('&');
                out.append(kv);
            }
        }
        if (want) {
            if (out.length() > 0) out.append('&');
            out.append("f6=400");
        }
        cm.setCookie("https://m.youtube.com",
                "PREF=" + out + "; Domain=.youtube.com; Path=/; Max-Age=31536000; Secure");
        engine.flushCookies();
        state.edit().putBoolean("dark_applied", want).apply();
    }

    /** Called from the settings screen. */
    void doAction(String action) {
        if ("clear_cache".equals(action)) {
            engine.clearCache();
        } else if ("clear_cookies".equals(action)) {
            engine.clearCookies();
            CookieVault.clear(this);
            engine.reload();
        } else if ("clear_all".equals(action)) {
            engine.clearAllData();
            CookieVault.clear(this);
            engine.load(base() + "/");
        }
    }

    // ------------------------------------------------------------------ memory

    private final Runnable memTick = new Runnable() {
        @Override
        public void run() {
            if (memMeter.getVisibility() != View.VISIBLE) return;
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) >> 20;
            long max = rt.maxMemory() >> 20;
            long nat = Debug.getNativeHeapAllocatedSize() >> 20;
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            memMeter.setText("Java " + used + "/" + max + " MB  Native " + nat
                    + " MB  Free RAM " + (mi.availMem >> 20) + " MB");
            handler.postDelayed(this, 2000);
        }
    };

    private void scheduleDiscard() {
        cancelDiscard();
        int minutes = prefs.discardMinutes();
        if (minutes <= 0) return;
        discardTask = new Runnable() {
            @Override
            public void run() {
                String url = engine.getUrl();
                if (url == null || url.startsWith("about:")) return;
                discardedUrl = url;
                discarded = true;
                engine.load("about:blank");
                engine.clearCache();
            }
        };
        handler.postDelayed(discardTask, minutes * 60000L);
    }

    private void cancelDiscard() {
        if (discardTask != null) {
            handler.removeCallbacks(discardTask);
            discardTask = null;
        }
    }

    // ------------------------------------------------------------------ background play

    private void startPlaybackService() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        Intent i = new Intent(this, PlaybackService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
        serviceRunning = true;
    }

    private void stopPlaybackService() {
        stopService(new Intent(this, PlaybackService.class));
        serviceRunning = false;
    }

    // ------------------------------------------------------------------ BrowserEngine.Host

    @Override
    public void onShowCustomView(View view, Runnable onHidden) {
        if (customView != null) {
            onHidden.run();
            return;
        }
        customView = view;
        customViewHidden = onHidden;
        root.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        engine.getView().setVisibility(View.GONE);
        updateWindowFlags();
    }

    @Override
    public void onHideCustomView() {
        if (customView == null) return;
        root.removeView(customView);
        customView = null;
        engine.getView().setVisibility(View.VISIBLE);
        updateWindowFlags();
        Runnable cb = customViewHidden;
        customViewHidden = null;
        if (cb != null) cb.run();
    }

    @Override
    public void onProgress(int percent) {
        if (modernUi) {
            ObjectAnimator.ofInt(progress, "progress", percent).setDuration(150).start();
        } else {
            progress.setProgress(percent);
        }
        progress.setVisibility(percent < 100 ? View.VISIBLE : View.INVISIBLE);
    }

    @Override
    public void onPageStarted(String url) {
        engine.evaluateJs(injectScript);
    }

    @Override
    public void onPageFinished(String url) {
        engine.evaluateJs(injectScript);
        updateNav(url);
    }

    @Override
    public void onUrlChanged(String url) {
        updateNav(url);
    }
}
