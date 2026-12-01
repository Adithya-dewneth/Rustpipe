package com.example.ytclient.download;

import android.net.Uri;

/** Handles plain links to files (.mp4, .zip, .pdf ...). */
public class DirectLinkProvider implements DownloadProvider {
    private static final String[] EXT = {".mp4", ".m4a", ".mp3", ".webm", ".ogg", ".wav", ".zip", ".rar", ".7z",
            ".apk", ".pdf", ".jpg", ".jpeg", ".png", ".gif", ".txt", ".iso"};

    @Override public String name() { return "Direct link"; }

    @Override
    public boolean canHandle(String url) {
        if (url == null) return false;
        Uri u = Uri.parse(url);
        String scheme = u.getScheme();
        if (scheme == null || !(scheme.equals("http") || scheme.equals("https"))) return false;
        String path = u.getPath();
        if (path == null) return false;
        path = path.toLowerCase();
        for (String e : EXT) if (path.endsWith(e)) return true;
        return false;
    }

    @Override
    public ResolvedDownload resolve(String url) {
        return new ResolvedDownload(url, fileNameFromUrl(url));
    }

    public static String fileNameFromUrl(String url) {
        String name = Uri.parse(url).getLastPathSegment();
        if (name == null || name.length() == 0) name = "download";
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (name.length() > 100) name = name.substring(name.length() - 100);
        return name;
    }
}
