# RustPipe

![Build](../../actions/workflows/build.yml/badge.svg)
![License](https://img.shields.io/badge/license-MIT-blue.svg)
![Android](https://img.shields.io/badge/Android-4.4%2B-green.svg)

A lightweight Android client for the YouTube mobile website, made to run on old, low-RAM phones (Android 4.4.4 and up)
with a native bottom bar, lots of settings, memory controls and a pluggable engine layer.

> RustPipe is an independent project. It is not affiliated with, endorsed by or sponsored by YouTube or Google.
> YouTube and Google are trademarks of Google LLC.

## Features
- Works on Android 4.4.4+ (minSdk 19), no third-party libraries
- Native bottom bar: Home, Search, Subscriptions, Library, More
- Settings: hardware acceleration, user agent / desktop site, text size, start page, orientation, dark theme
- Layout cleanup: hide YouTube's bars, Shorts, comments, related videos, plus your own CSS
- Playback: background play, default speed, preferred quality, H.264-only codec option, 30 fps limit
- Memory: Low RAM mode, block images, reduce animations, cache clearing, free page in background, memory meter
- Privacy: clear cache / cookies / all data, clear on exit
- Modern animated interface (Android 5+) or classic interface
- YouTube Music mode and a phone-account picker for sign-in
- Engines and updates screen: install any release from GitHub, upgrade or downgrade
- Opens youtube.com, youtu.be and music.youtube.com links from other apps
- Downloads screen with a pluggable provider hook ([guide](docs/DOWNLOAD_PROVIDERS.md))
- Settings export / import, in-app changelog and licenses

Layout cleanup, codec options, background play, quality and dark theme are best effort and depend on how the
YouTube page is built.

## Install
1. Open the **Actions** tab, pick the latest **Build APK** run and download the **ytclient-debug-apk** artifact.
2. Unzip it, copy `app-debug.apk` to your phone and install it (allow unknown sources).

Tags like `v1.2` also attach the APK to a GitHub Release (named `RustPipe-<tag>.apk`).
Builds are signed with the fixed key in `app/debug.keystore`, so each new build installs over the previous one.
If you installed an earlier build that used a different key, uninstall it once first.

## Build
Everything builds in GitHub Actions (`.github/workflows/build.yml`). To build locally: Android Studio, or JDK 17,
the Android SDK and Gradle 7.6+ with `gradle assembleDebug`.

## Project layout
- `app/src/main/java/com/example/ytclient/engine/` - `BrowserEngine` interface and engines
- `app/src/main/java/com/example/ytclient/download/` - download providers
- `docs/` - guides and roadmap

## Roadmap
See [docs/ROADMAP.md](docs/ROADMAP.md).

## License
[MIT](LICENSE)
