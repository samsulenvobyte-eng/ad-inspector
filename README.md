# Ad Inspector

Lightweight, debug-only Android library (with a release `no-op` artifact) for inspecting AdMob ad lifecycle metrics in real time: requests, fills, load latency, failures, impressions, show rate, and wasted (loaded-but-never-shown) ads.

## Features

- **Zero-config initialization** via `ContentProvider` (`AdInspectorInitProvider`).
- **Live notification + Compose UI** showing per-placement stats, show rate, load latency, wasted ads, and an event timeline with one-tap report export.
- **Drop-in AdMob wrappers**:
  - `AdInspectorBannerListener` for `AdView` banners (tracks request, load time, failure, impression, and disposed-unshown ads).
  - `AdInspectorFullScreenCallback` for Interstitial, Rewarded, and App Open ads.
- **Manual tracking API** (`AdInspector.trackRequest`, `trackLoaded`, `trackLoadFailed`, `trackImpression`, `trackDestroyedUnshown`) for any ad network.
- **Zero overhead in release builds** via `ad-inspector-no-op` (all methods are empty and stripped by R8).
- **`compileOnly` AdMob dependency** so your app controls its own `play-services-ads` version.

## Screenshots

<table>
  <tr>
    <td align="center" valign="top">
      <img src="docs/screenshots/placements.png" width="260" alt="Placements Overview" />
      <br />
      <sub><b>Placements Overview</b><br />Session KPIs, show rate, load latency, and per-placement breakdown.</sub>
    </td>
    <td align="center" valign="top">
      <img src="docs/screenshots/timeline.png" width="260" alt="Event Timeline" />
      <br />
      <sub><b>Event Timeline</b><br />Chronological request, load, adapter, and impression log.</sub>
    </td>
    <td align="center" valign="middle">
      <img src="docs/screenshots/notification.png" width="260" alt="Live Notification" />
      <br />
      <sub><b>Live Notification</b><br />Real-time persistent status bar summary with one-tap UI launch.</sub>
    </td>
  </tr>
</table>

## Installation (JitPack)

1. Add JitPack to your `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

2. Add the debug and release dependencies in your app's `build.gradle.kts`:

```kotlin
dependencies {
    debugImplementation("com.github.samsulenvobyte-eng.ad-inspector:ad-inspector:v1.0.0")
    releaseImplementation("com.github.samsulenvobyte-eng.ad-inspector:ad-inspector-no-op:v1.0.0")
}
```

## Usage

### Banner Ads

```kotlin
val listener = AdInspectorBannerListener(
    placement = "Banner_Home",
    delegate = object : AdListener() {
        override fun onAdLoaded() { /* ... */ }
        override fun onAdFailedToLoad(error: LoadAdError) { /* ... */ }
    }
)

adView.adListener = listener
listener.onRequestStarted()
adView.loadAd(AdRequest.Builder().build())

// When destroying the banner:
listener.onDisposed()
adView.destroy()
```

### Interstitial / Rewarded Ads

```kotlin
AdInspector.trackRequest("Interstitial_Main", AdFormat.INTERSTITIAL)

// In onAdLoaded(ad):
AdInspector.trackLoaded(
    placement = "Interstitial_Main",
    format = AdFormat.INTERSTITIAL,
    loadTimeMs = loadTimeMs,
    adapter = ad.responseInfo.loadedAdapterResponseInfo?.adapterClassName
)

// In onAdFailedToLoad(error):
AdInspector.trackLoadFailed(
    placement = "Interstitial_Main",
    format = AdFormat.INTERSTITIAL,
    errorCode = error.code,
    message = error.message,
    loadTimeMs = loadTimeMs
)

// Before showing:
ad.fullScreenContentCallback = AdInspectorFullScreenCallback(
    placement = "Interstitial_Main",
    format = AdFormat.INTERSTITIAL,
    delegate = yourFullScreenContentCallback
)
```

### Launching the Inspector UI

Tap the persistent **Ad Inspector** notification in debug builds, or open it programmatically:

```kotlin
AdInspector.launchUi(context)
```

## License

MIT
