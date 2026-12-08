# M Download

An Android downloader. Paste a link or share one from any app, pick what you want, and the
file lands in `Download/M Download/`.

Built for the cases that actually come up: video at the best quality a site will give you,
audio only, images, and plain file links (apk, zip, pdf, mp4).

## What it does

- **Paste or share.** A paste box on the home screen, plus a share target, so a link from
  YouTube, Instagram, TikTok, a browser or a chat app comes straight in.
- **Read the link first.** The app resolves the title before downloading, so you know what
  you are about to get.
- **Four modes.** Video (best, 1080p, 720p, 480p), audio only (mp3, V0 quality), image, and
  direct file.
- **A real queue.** One download runs at a time in a foreground service, with progress in
  the notification and in the app. The queue survives the app being closed.
- **Cancel, retry, open, remove.**
- **Update engine.** Sites change constantly. This pulls a fresh yt-dlp build from GitHub
  without shipping a new APK.

## How it works

Two download paths behind one queue:

| Path | Used for | Why |
| --- | --- | --- |
| Embedded **yt-dlp** (`io.github.junkfood02.youtubedl-android` 0.18.1, with ffmpeg) | Anything a site serves through a player: YouTube, Instagram, TikTok, Facebook, X, Vimeo, SoundCloud, ~1000 more | One engine covers all of them, including merging separate video and audio tracks |
| **OkHttp** direct download | Links that are already a file | No Python process, real byte progress, fast |

The queue is a JSON file in app storage (`TaskStore`), deliberately not Room, so the build
stays free of annotation processors. A foreground service of type `dataSync` drains it.

Finished files go through `MediaStore.Downloads` on Android 10+ (no storage permission
needed) and through the public Downloads folder below that.

### Source map

```
app/src/main/java/com/moamenx/mdownload/
  MainActivity.kt          share intake, permission request, open-file
  data/Models.kt           DownloadTask, DownloadKind, TaskState
  data/TaskStore.kt        JSON-backed queue, StateFlow
  download/YtDlpEngine.kt  yt-dlp wrapper: resolve, download, cancel, update
  download/DirectDownloader.kt  OkHttp path
  download/MediaPublisher.kt    staging -> Download/M Download/
  download/DownloadQueue.kt     the sequential worker
  download/DownloadService.kt   foreground service (dataSync)
  ui/Theme.kt              the palette; one accent, light default, dark kept
  ui/HomeScreen.kt         paste/resolve screen and queue list
  ui/Components.kt         paste card, pills, task card, progress track
  ui/HomeViewModel.kt      screen state
```

## Build it

Requirements: Android Studio (Koala or newer) or JDK 17 plus the Android SDK, and the
Android SDK platform 35 with build-tools.

```bash
./gradlew assembleDebug          # debug APK, per ABI
./gradlew assembleRelease        # unsigned release APK
```

Install with `adb install app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`, or open the
folder in Android Studio and press Run.

The APK is large on purpose: the embedded Python runtime, yt-dlp and ffmpeg are inside it.
Expect roughly 50 to 70 MB per ABI with ffmpeg. Dropping the `ffmpeg` dependency in
`app/build.gradle.kts` halves that, but then separate video and audio tracks cannot be
merged, so YouTube caps out at the progressive 720p format.

### Version pinning

The Gradle, Android Gradle Plugin, Kotlin and Compose versions in this repo were pinned by
hand and have not been compiled in CI. If the first sync complains, the usual culprit is
the AGP to Gradle pairing: bump `distributionUrl` in
`gradle/wrapper/gradle-wrapper.properties` to the Gradle version the AGP wants, or drop the
AGP to a version that matches Gradle 8.9.

## Putting it on GitHub

The project is a normal git repo. From inside the folder:

```bash
git init -b main
git add .
git commit -m "M Download 0.1"
git remote add origin https://github.com/MOAMENXMEKKI/M-Download.git
git push -u origin main
```

`.github/workflows/build.yml` builds a debug APK on every push, so the Actions tab hands
you an installable APK without a local Android Studio setup. It is a debug build: install
it directly, or add a signing config and `assembleRelease` for something you keep.

## What it will not do

- No DRM circumvention, no paywall bypass, no private or paid content.
- No browser cookie import. If a site needs your login, this app does not have it.
- No playlists in this version, no scheduling, no batch queues.
- Not on Google Play. Downloader apps that pull YouTube video get removed under the Device
  and Network Abuse policy; this one is meant to be installed from GitHub.

Use it for content you have the right to download.

## License

GPL-3.0. The yt-dlp binary itself is Unlicense, but the Android wrapper
(`youtubedl-android`) is GPL-3.0, and linking it makes this app GPL-3.0 too. See `LICENSE`.
