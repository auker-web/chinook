# Chinook Flip 1.0.4 (Kyocera E4830)

- Application ID: `com.novatool.chinook`
- APK: `Chinook-1.0.4.apk`

## E4830 requirements
1. **Location** — `android.location.LocationManager` only (GPS/NETWORK/PASSIVE). No Google Play Services / FusedLocationProviderClient.
2. **Networking** — All weather/geocode/radar calls use `https://` and send a custom `User-Agent` via `Http.java`.

## Install
Uninstall any older Chinook build, then sideload this APK. Allow location when prompted.
