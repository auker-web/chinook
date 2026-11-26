package com.novatool.flipweather.ui;

/** User guide only — About / legal live in Settings → About. */
final class HelpText {
    private HelpText() {}

    static final String HELP =
            "Getting started\n"
                    + "Tabs along the bottom (or ← →):\n"
                    + "Home · Days · Place · Hourly · Hunt · Radar\n"
                    + "Press # (or the black tip box) for Menu.\n"
                    + "\n"
                    + "Home\n"
                    + "Current conditions for your place. Open the Days tab for the multi-day forecast.\n"
                    + "\n"
                    + "Days\n"
                    + "Multi-day outlook (length depends on forecast source).\n"
                    + "↑ ↓ select a day. OK opens a plain-language summary.\n"
                    + "\n"
                    + "Place\n"
                    + "Use my location, or type a ZIP / city — matches appear as you type.\n"
                    + "Press the upper left soft key to switch ZIP ↔ City.\n"
                    + "Clear recent locations with the button above Recent.\n"
                    + "\n"
                    + "Hourly & Hunt\n"
                    + "↑ ↓ selects a row. OK opens details.\n"
                    + "\n"
                    + "Radar\n"
                    + "D-Pad pans. 1 / 3 zoom. 0 play/pause. 7 / 9 frames. 5 recenter.\n"
                    + "Back or Clear returns Home. # opens Menu.\n"
                    + "Colors (RainViewer Universal Blue): blue→green→yellow→red = heavier rain; "
                    + "light blue/white = snow when shown. Mix may show mixed colors.\n"
                    + "\n"
                    + "Alerts\n"
                    + "Turn severe alerts on or off in Menu → Options.\n"
                    + "When alerts are on, Chinook checks for NWS watches/warnings and unhealthy air quality.\n"
                    + "A red banner on Home means an alert is active — open it, or choose Open Alerts in Menu.\n"
                    + "Alerts are guidance only; always follow official local guidance.\n"
                    + "\n"
                    + "Forecast sources (Menu)\n"
                    + "• National Weather Service — official U.S. forecasts (states & territories).\n"
                    + "• Open-Meteo — global forecasts worldwide (up to 16 days).\n"
                    + "• MET Norway — best for Nordic & Arctic; global coverage via ECMWF elsewhere.\n"
                    + "Outside the U.S., Chinook may suggest Open-Meteo if NWS is selected.\n"
                    + "\n"
                    + "Tips\n"
                    + "Chinook keeps your last place and forecast so Home can open offline, then refreshes when online.\n"
                    + "For My Location, use High accuracy in phone Location settings.\n";
}
