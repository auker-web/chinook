# Chinook: D-pad weather app for flip phones (Kyocera E4830 & other Android flip phones)

> **Built for keypad flip phones with a D-pad, not for touchscreen smartphones.** Chinook is designed to be driven by the D-pad, number keys and soft keys. Taps work on some tabs, rows and buttons, but the radar map has no touch pan or zoom, several functions are key-only (`#` Menu, soft keys, `0`-`9`), and the text is small. On a touchscreen phone it will feel awkward, so it is not recommended there.

**Chinook** is a free, open-source **weather app for Android keypad flip phones** such as the
**Kyocera DuraXE Epic (E4830)** and other D-pad-only Android flip phones **without Google services**
(no Google Play Services, no Google account, no API keys). Everything is driven by the **D-pad,
number keys and soft keys**: no touchscreen required (and not designed for one). A good **KaiOS-style weather app alternative**
for Android 7+ flip phones.

**[Download the latest APK](https://github.com/auker-web/chinook/releases/latest/download/chinook.apk)**
(stable link, always the newest release) · [All releases](https://github.com/auker-web/chinook/releases)

## Features

- **Current conditions**, **hourly forecast** (48 hours) and **multi-day forecast** (up to 16 days, depends on source)
- **RainViewer weather radar** with animated loop, D-pad panning, zoom and a color legend
- **Hunting and fishing times** (solunar, sun and moon based ratings)
- **Layouts**: Simple (just Current, Daily, Hourly, wider tabs), Standard (adds Radar, the default) or Advanced (adds Hunt / Fish); change it any time in Menu > Display / Themes > Layout
- **Status bar temperature** (optional, off by default): the current temperature as a number in the phone's top bar, updated every 5, 20, 40 or 60 minutes
- **Daily forecast** (optional, off by default): one notification a day at the time you choose (7:00 AM unless changed) with today's high/low, condition and chance of precipitation, plus any active alerts when expanded
- **Check for updates** (optional, in Menu): asks GitHub for the newest release only when you choose it; no background checks, no automatic installs
- **Severe weather alerts** from the **National Weather Service (NWS)** plus **unhealthy air quality** alerts, with optional notifications
- **Air quality** (US AQI, PM2.5, PM10)
- **Sunrise/sunset**, record highs and lows, plain-language summaries
- **Offline cache**: the last place and forecast open instantly without signal, then refresh when online
- **Place search** by ZIP, city, or GPS/network location (`LocationManager` only, works without Google location services)
- Choice of color **themes**, built-in **Help** and **License & Terms** screens, HTTPS-only networking
- Small: about 225 KB, no native libraries and no third-party libraries: all of Chinook's code, including the Menu / Back softkey bar, is its own and written in Java

## Screenshots

<img src="docs/dpad-navigation.gif" alt="Animated demo: switching Chinook tabs with the D-pad, ending on the radar loop" width="240">

Driven with the D-pad only: Home, Days, Hourly, Hunt / Fish, then the animated radar.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_home.png" alt="Chinook Home: current conditions" title="Home: current conditions" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02_days.png" alt="Chinook Days: 8-day forecast" title="Days: 8-day forecast" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03_hourly.png" alt="Chinook Hourly: 48-hour forecast" title="Hourly: 48-hour forecast" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04_hunt_fish.png" alt="Chinook Hunt / Fish ratings" title="Hunt / Fish ratings" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05_radar.png" alt="Chinook Radar loop with precipitation" title="Radar loop with precipitation" width="170">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06_radar_zoomed_out.png" alt="Chinook Radar zoomed out" title="Radar zoomed out" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07_alerts.png" alt="Chinook Alerts list" title="Alerts list" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08_alert_banner.png" alt="Chinook Home alert banner" title="Home alert banner" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/09_alert_detail.png" alt="Chinook Alert details" title="Alert details" width="170"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/10_menu.png" alt="Chinook Menu: forecast source, units, alerts" title="Menu: forecast source, units, alerts" width="170">

Left to right: Home, Days, Hourly, Hunt / Fish, Radar, Radar zoomed out, Alerts, Home with an alert banner, Alert details, Menu.
Captured on a 240x320 keypad-phone screen (Android emulator; sample places Neillsville, WI, and Pueblo, CO for the alerts).

## Supported phones

Built and tuned for the **Kyocera DuraXE Epic E4830** (240x320, Android 10, no touch, no GMS). It targets
Android 11 (API 30) and runs on **Android 7.0+ (API 24+)**, so it should also work on similar Android
flip phones (other Android keypad phones in general).

## Data sources

| Source | Used for |
| --- | --- |
| [National Weather Service (api.weather.gov)](https://www.weather.gov/documentation/services-web-api) | U.S. forecasts and severe weather alerts |
| [Open-Meteo](https://open-meteo.com/) | Global forecasts, geocoding/city search, air quality, historical records |
| [MET Norway (api.met.no)](https://api.met.no/) | Alternative forecast source (best for Nordic and Arctic regions) |
| [RainViewer](https://www.rainviewer.com/api.html) | Weather radar tiles |
| [OpenStreetMap](https://www.openstreetmap.org/copyright) / Nominatim | Radar base map and place lookup |
| [Esri ArcGIS](https://www.arcgis.com/) | Street and topographic base map tiles |
| [Zippopotam.us](https://zippopotam.us/) | ZIP code lookup |
| [BigDataCloud](https://www.bigdatacloud.com/) | Reverse geocoding (nearest town for GPS fixes) |

No API keys are needed or included.

> **Open-Meteo licensing note:** Open-Meteo's free API is for **non-commercial use only**. If you
> redistribute Chinook commercially (or ship it on a product you sell), you need your own
> [Open-Meteo commercial plan](https://open-meteo.com/en/pricing) (and should check the terms of the
> other providers above too). Please also keep request volume reasonable for NWS, MET Norway,
> Nominatim and the map tile servers, and follow their attribution and usage policies.

## Install

1. On the phone, download the APK: <https://github.com/auker-web/chinook/releases/latest/download/chinook.apk>
   (or copy it over by USB/SD card, or use `adb install chinook.apk`).
2. Allow installs from your file manager or browser: *Settings > Apps & notifications > Special app access >
   Install unknown apps* (on some phones *Settings > Security > Unknown sources*).
3. Open the file and choose **Install**, then open **Chinook** from the app list.
4. Accept the terms, pick a theme, and set your place (ZIP, city, or "Use my location").
   For GPS, turn Location on with *High accuracy*.

Upgrades install over the old version because every release is signed with the same key.
Verify a download with `SHA256SUMS` from the release page: `sha256sum -c SHA256SUMS`.

### Keys

| Key | Action |
| --- | --- |
| Left / Right | Switch tabs (Simple: Current, Daily, Hourly; Standard: Current, Daily, Hourly, Radar; Advanced: Current, Daily, Hourly, Hunt, Radar). Place is in Menu > Place |
| Up / Down, OK | Select a row, open details |
| `#` or the phone's Menu key | Menu |
| Left / right soft key | What the softkey bar says (usually Menu / Back). Set the bar in Menu > Display > Softkey bar (Standard and Advanced): Automatic, On or Off |
| `*` on Place | Switch ZIP / City |
| Radar: D-pad, `1`/`3`, `0`, `7`/`9`, `5`, `2` | Pan, zoom, play/pause, step frames, recenter, legend |
| Back / Clear | Go back / return Home |

## Build

Requirements: JDK 17, Android SDK (platform 30, build-tools 34+), internet for Gradle.

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties   # or set ANDROID_HOME
./gradlew assembleRelease     # unsigned release APK -> app/build/outputs/apk/release/
./gradlew assembleDebug       # debug-signed APK
```

To sign a release with your own key, copy `keystore.properties.example` to `keystore.properties`
(gitignored) or set `CHINOOK_STORE_FILE`, `CHINOOK_STORE_PASSWORD`, `CHINOOK_KEY_ALIAS` and
`CHINOOK_KEY_PASSWORD`. Without them the release APK is left unsigned. The official release key is
**not** in this repository, so your own builds have a different signature and cannot be installed
over the official APK (uninstall first).

## Project layout

- `app/src/main/java/com/novatool/flipweather/` : data providers (NWS, Open-Meteo, MET Norway), UI activities, solunar and sun math
- `app/src/main/res/` : layouts, drawables, themes

## License

Chinook is free software: you can redistribute it and/or modify it under the terms of the
**GNU General Public License, version 2 or (at your option) any later version**
(SPDX: GPL-2.0-or-later). See [LICENSE](LICENSE) for the full GPL-2.0 text and [NOTICE](NOTICE).
It comes with NO WARRANTY.

Versions up to and including 1.0.42 were released under GPL-3.0-or-later.

---
Keywords: flip phone weather app, Kyocera E4830 weather, Kyocera DuraXE Epic apps, Android keypad phone,
D-pad weather app, no Google Play Services weather, KaiOS alternative, NWS weather alerts, Open-Meteo,
RainViewer radar, hunting and fishing times.
