package com.novatool.flipweather.ui;

final class HelpText {
    private HelpText() {}

    static final String HELP =
            "Chinook User Guide\n"
                    + "\n"
                    + "Overview\n"
                    + "Chinook delivers current conditions, hourly outlook, a 10-day forecast, live radar, hunt/fish best times, and severe weather alerts. Built for keypad Flip phones including Kyocera E4830.\n"
                    + "\n"
                    + "My Location (E4830)\n"
                    + "Uses Android LocationManager (GPS / Network / Passive) only — never Google Play Services or Fused Location, which are unavailable on the E4830.\n"
                    + "\n"
                    + "Place\n"
                    + "ZIP mode accepts a 5-digit postal code. Use “Switch to City search” (or *) for city mode; multitap works on number keys.\n"
                    + "D-Pad left/right flips Current ↔ Hourly ↔ Hunt/Fish.\n"
                    + "\n"
                    + "Weather sources\n"
                    + "All requests are HTTPS with a custom User-Agent so cellular networks do not block them:\n"
                    + "Open-Meteo · NWS · MET Norway\n"
                    + "\n"
                    + "Alerts\n"
                    + "NWS watches/warnings plus air quality when US AQI is Unhealthy (151+) or worse.\n"
                    + "\n"
                    + "Radar\n"
                    + "Open Radar from the far-right tab or ←→ from Hunt. D-Pad pans; Clear exits.\n"
                    + "1/3 zoom. 0 play/pause. 7/9 frames. 5 recenter. Menu or #.\n"
                    + "\n"
                    + "Shortcuts\n"
                    + "3 Radar · 5 Refresh · 6 Hunt · Menu (top right) or #";
}
