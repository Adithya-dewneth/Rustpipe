# Download providers: how to plug in your own code

RustPipe has a Downloads screen and a **Download this page** item in the More menu. They do not know how to
fetch anything by themselves except plain file links. All the "how do I get the file for this link" logic
lives in **providers**. You write a provider, the GUI does the rest (queue, progress, notification, list,
open, delete).

## How the pieces fit

```
More > "Download this page"  --\
                                 >--  Downloader.start(url)  -->  Providers.resolve(url)
Downloads > paste link > Download -/            (background thread)        |
                                                                           v
                                              first provider whose canHandle(url) is true
                                                                           |
                                                              provider.resolve(url)
                                                                           |
                                                                           v
                                            ResolvedDownload(directUrl, fileName, headers?)
                                                                           |
                                                                           v
                                              Android DownloadManager (progress + notification)
```

## Files (package `com.example.ytclient.download`)

| File | What it is |
|---|---|
| `DownloadProvider.java` | The interface you implement: `name()`, `canHandle(url)`, `resolve(url)` |
| `ResolvedDownload.java` | What `resolve` returns: direct URL, file name, optional request headers |
| `MyProvider.java` | **Your template.** Already registered, does nothing until you fill it in |
| `DirectLinkProvider.java` | Built-in: handles links that already end in a file extension |
| `Providers.java` | The registry. `MyProvider` is checked first, then `DirectLinkProvider` |
| `Downloader.java` | Runs `resolve` on a background thread and queues the result |

## Steps

1. Open `MyProvider.java`.
2. **`canHandle(String url)`** - return `true` for the links your provider understands (check the host/path).
   It runs on the main thread, so do **no network work** here.
3. **`resolve(String url)`** - runs on a background thread, so you can use `HttpURLConnection` etc.
   Work out the direct file URL and return:
   ```java
   return new ResolvedDownload(directUrl, "my-file.mp4");
   // optional headers:
   Map<String,String> h = new HashMap<String,String>();
   h.put("Referer", "https://example.com/");
   return new ResolvedDownload(directUrl, "my-file.mp4", h);
   ```
   If something fails, `throw new Exception("readable message")` - the message is shown to the user as a toast.
4. Nothing else to wire: `MyProvider` is already in the list in `Providers.java`. To add more providers, call
   `Providers.register(new SomethingProvider())` or add them in the static block.
5. Build with GitHub Actions as usual, install, open a page, then **More > Download this page**.
   Progress shows up under **More > Downloads**.

## Good to know

- Files are saved in the app's own folder (`Android/data/<package>/files/Download`). No storage permission needed.
- The Android DownloadManager does the actual transfer, retries and shows the notification.
- `HttpURLConnection` on Android 4.4 may fail on HTTPS sites that need newer certificates or TLS settings.
  If your `resolve` works on a new phone but not on 4.4, that's the first thing to check.
- Keep `canHandle` fast and side-effect free; it can be called often.
- Make sure you are allowed to download what your provider fetches (site terms, copyright).
