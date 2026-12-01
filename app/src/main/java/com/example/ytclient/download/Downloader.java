package com.example.ytclient.download;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;

import java.util.Map;

/** Resolves a link through the providers (background thread) and queues it in Android's DownloadManager. */
public final class Downloader {

    public interface Callback {
        void onQueued(String fileName);
        void onError(String message);
    }

    private Downloader() {}

    public static void start(Context context, final String url, final boolean forceDirect, final Callback cb) {
        final Context app = context.getApplicationContext();
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final ResolvedDownload r = Providers.resolve(url, forceDirect);
                    if (r == null) {
                        main.post(new Runnable() {
                            @Override public void run() {
                                cb.onError("No download provider can handle this link. See docs/DOWNLOAD_PROVIDERS.md");
                            }
                        });
                        return;
                    }
                    enqueue(app, r);
                    main.post(new Runnable() {
                        @Override public void run() { cb.onQueued(r.fileName); }
                    });
                } catch (final Exception e) {
                    main.post(new Runnable() {
                        @Override public void run() {
                            cb.onError(e.getMessage() != null ? e.getMessage() : e.toString());
                        }
                    });
                }
            }
        }).start();
    }

    private static void enqueue(Context app, ResolvedDownload r) {
        DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(r.url));
        req.setTitle(r.fileName);
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        req.setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, r.fileName);
        if (r.headers != null) {
            for (Map.Entry<String, String> h : r.headers.entrySet()) {
                req.addRequestHeader(h.getKey(), h.getValue());
            }
        }
        dm.enqueue(req);
    }
}
