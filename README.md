# Luma Music (Offline Edition)

A **100% offline**, privacy-first Android music player built with **Kotlin** and **Jetpack Compose** by **EvilLord Satya**, featuring an iOS-inspired **Liquid Glass** interface and **Media3 ExoPlayer** background playback.

> **Zero Network Permissions:** No `INTERNET` or `ACCESS_NETWORK_STATE` permissions are declared. Every feature runs strictly on-device.

## Features

- **iOS-Style Opening Splash** — Smooth Liquid Glass spring animation with the **Luma Music** logo, name, and *"made by EvilLord Satya"* attribution.
- **Liquid Glass UI** — Translucent glass surfaces with directional specular rims, reflection sheen, Dark Matte & Light Liquid Glass themes, floating mini-player, and capsule bottom navigation.
- **Aesthetic Fallback Cover Art** — Real embedded album art via `Coil`, paired with a minimalist frosted vinyl-ring music emblem over a unique per-song gradient (no letter initials) when cover art is missing.
- **Living Artwork Background** — Dynamically extracts a 3-color palette from the active song's album cover (`Palette`) to drive the animated mesh backdrop.
- **Unified Media3 Background Playback** — Single `ExoPlayer` owned by `LumaPlaybackService` (`MediaSessionService`), bound via `MediaController` for lock-screen, notification, Bluetooth, and gapless playback controls.
- **100% Offline Synced Lyrics** — Automatically reads `.lrc` sidecar files, supports word-level enhanced LRC (`<mm:ss.xx>word`), tap-to-seek, and includes an in-app **Import `.lrc`** picker persisted locally.
- **Complete Local Library** — Scan device audio (`MediaStore`), browse **Tracks**, **Albums**, **Artists**, and custom **Playlists**, save **Favorites**, and search/filter offline.
- **Settings (All Audio & App Controls in One Place)**
  - **5-Band Equalizer** with presets (`Flat`, `Liquid Bass`, `Vocal Air`, `Studio`, `Late Night`) & **Bass Boost**
  - **Playback Speed** (`0.75×–2.0×`) & **Sleep Timer** (`15m–60m` or `Track End`)
  - **Appearance** (Dark Matte / Light Liquid Glass toggle), **Rescan Local Music**, and real persisted **On-Device Listening Stats**
  - **About** section with **Built by EvilLord Satya** and **Check for Updates** (opens GitHub Releases in the system browser without adding internet permissions to the app)

## Build Locally

Open in Android Studio (JDK 17, Android SDK 34) or run:

```bash
./gradlew assembleDebug
```

Debug APKs are generated at `app/build/outputs/apk/debug/app-debug.apk`.
