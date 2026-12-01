package com.example.ytclient.download;

/**
 * YOUR provider goes here. Step-by-step guide: docs/DOWNLOAD_PROVIDERS.md
 *
 * It is already registered in Providers and does nothing until canHandle() returns true.
 */
public class MyProvider implements DownloadProvider {

    @Override
    public String name() {
        return "My provider";
    }

    @Override
    public boolean canHandle(String url) {
        // TODO: return true for the links your provider understands.
        return false;
    }

    @Override
    public ResolvedDownload resolve(String url) throws Exception {
        // TODO: runs on a background thread. Work out the direct file URL, then:
        //   return new ResolvedDownload(directUrl, "file-name.mp4");
        throw new Exception("MyProvider is not implemented yet");
    }
}
