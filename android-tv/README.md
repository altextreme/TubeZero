# TubeZero for Android TV

An early native Android TV port of TubeZero, written in Kotlin with Compose for TV and Media3 ExoPlayer.
YouTube data comes from [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) (GPL-3.0),
so the app needs no Google account or API key. Like the rest of the repo it is AGPL-3.0.

The Roku app's BrightScript can't run on Android, so this is a rewrite, not a build of the same code.

## What works in 0.1.0

- A browse/search screen: a search box, recent searches and starter chips, and a 4-column grid of
  16:9 cards with duration and LIVE badges, white focus borders and the Roku app's near-black palette.
- A player: up to 1080p (H.264 preferred), original-language audio, HLS for live streams.
  With the controls hidden, Left/Right skip 10 seconds and OK pauses.
- SponsorBlock auto-skip (sponsor, self-promotion, subscribe reminders, intros, outros), with a toast.

Not ported yet: sign-in, Home/Subscriptions/You feeds, Shorts, channel pages, captions, quality and speed
menus, comments, the Kids profile, the phone remote and the Live tab. See `docs/PLAN.md` for the Roku feature list.

## Status

The APK compiles and passes Android Lint, but it has **not been run on a TV or emulator yet**. Expect
first-run bugs. YouTube changes regularly break extraction; when that happens, update NewPipeExtractor
in `app/build.gradle.kts` to its latest release.

## Install (sideload)

Download `TubeZero-TV-*.apk` from the repo's Releases page (`android-tv-canary` is the latest build). The newest
canary is always at https://github.com/altextreme/TubeZero/releases/download/android-tv-canary/TubeZero-TV.apk,
which is the URL to give testers or turn into a Downloader code. Then:

- **adb:** turn on Developer options and USB/network debugging on the TV, then
  `adb connect <tv-ip>` and `adb install -r TubeZero-TV-*.apk`.
- **Downloader app:** allow "Install unknown apps" for Downloader and open the APK's release URL in it.

If an install fails with a signature error, uninstall the old build first (see Signing).

## Build

Requirements: JDK 17 or newer and the Android SDK with platform 36 (`ANDROID_HOME` or `local.properties`).

```bash
cd android-tv
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
./gradlew lintRelease
```

The version name and code come from `TUBEZERO_VERSION_NAME` / `TUBEZERO_VERSION_CODE`. CI sets them;
the base version is in `VERSION`.

## Releases

`.github/workflows/android-tv.yml` builds on every push that touches `android-tv/` and replaces the
`android-tv-canary` prerelease. Pushing a tag such as `android-tv-v0.1.0` publishes a versioned release.

## Signing

Android only installs an update over an APK signed with the same key. Without signing secrets, CI signs
each build with that runner's throwaway debug key, so every update needs an uninstall first, which also
clears your recent searches. To get stable signing, create a key once and keep it safe:

```bash
keytool -genkeypair -v -keystore tubezero-tv.jks -alias tubezero -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 tubezero-tv.jks   # value for ANDROID_TV_KEYSTORE_BASE64
```

Then add these repository secrets: `ANDROID_TV_KEYSTORE_BASE64`, `ANDROID_TV_KEYSTORE_PASSWORD`,
`ANDROID_TV_KEY_ALIAS` and `ANDROID_TV_KEY_PASSWORD`. Never commit the `.jks` file; `android-tv/.gitignore` ignores it.

## Layout

```
app/src/main/java/com/tubezero/tv/
  TubeZeroApp.kt          NewPipe and Coil setup
  MainActivity.kt         hosts the Compose browse screen
  data/                   OkHttp clients, NewPipe downloader, search/stream repository, SponsorBlock
  ui/                     theme, browse screen and its ViewModel
  player/                 PlayerActivity (Media3) and stream selection
```

`data/Http.kt` copies how NewPipe's player requests googlevideo.com media: POST with a two-byte body,
web Origin/Referer headers for web-client URLs and a visionOS user agent for visionOS-client URLs.
Without that, YouTube answers stream requests with 403.
