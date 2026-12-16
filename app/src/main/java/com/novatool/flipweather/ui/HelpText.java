package com.novatool.flipweather.ui;

/** User guide only — About / legal live in Settings → About. */
final class HelpText {
    private HelpText() {}

    /** Help for the layout in use: only the tabs you have are listed. Menu is the same in every layout. */
    static String forLayout(LayoutMode m) {
        String tabs;
        switch (m) {
            case SIMPLE: tabs = "Current · Daily · Hourly"; break;
            case STANDARD: tabs = "Current · Daily · Hourly · Radar"; break;
            default: tabs = "Current · Daily · Hourly · Hunt · Radar"; break;
        }
        String out = HELP.replace("@TABS@", tabs);
        if (!m.canOpen(SectionNav.Section.RADAR)) out = cut(out, "Radar\n", "Alerts\n");
        if (!m.isAdvanced()) out = out.replace("Hourly & Hunt\n", "Hourly\n");
        return out.replace("\nPlace\n", "\nPlace (Menu > Place)\n");
    }

    /** Removes the block that starts at {@code from} up to (not including) {@code until}. */
    private static String cut(String s, String from, String until) {
        int a = s.indexOf(from);
        int b = s.indexOf(until, a < 0 ? 0 : a);
        if (a < 0 || b < 0) return s;
        return s.substring(0, a) + s.substring(b);
    }

    private static final String HELP =
            "Getting started\n"
                    + "Tabs along the bottom (or ← →):\n"
                    + "@TABS@\n"
                    + "Layout: Menu > Display / Themes > Layout switches between Simple, Standard and Advanced. Simple has the fewest tabs and Menu items.\n"
                    + "Press # for Menu (Standard and Advanced also show a small # Menu tip at the top).\n"
                    + "Menu > Updates & About > Key guide shows what the keys do.\n"
                    + "\n"
                    + "Soft keys\n"
                    + "The labels at the very bottom name the two soft keys: left is Menu and right is Back. "
                    + "On Current the right key says Exit, and on Menu the left key says Close.\n"
                    + "It shows automatically on keypad phones. To change it, open Menu and look under Softkey bar: Automatic, On or Off. "
                    + "With it Off, the keys work the same.\n"
                    + "\n"
                    + "Current\n"
                    + "Current conditions for your place. OK opens a full plain-language summary.\n"
                    + "Open the Daily tab for the multi-day forecast.\n"
                    + "\n"
                    + "Daily\n"
                    + "Multi-day outlook (length depends on forecast source).\n"
                    + "↑ ↓ select a day. OK opens a plain-language summary.\n"
                    + "\n"
                    + "Place\n"
                    + "Use my location, or type a ZIP / city — matches appear as you type.\n"
                    + "Press * to switch ZIP ↔ City.\n"
                    + "Clear recent locations with the button above Recent.\n"
                    + "\n"
                    + "Hourly & Hunt\n"
                    + "↑ ↓ selects a row. OK opens details.\n"
                    + "\n"
                    + "Radar\n"
                    + "D-Pad pans. 1 / 3 zoom. 0 play/pause. 7 / 9 frames. 5 recenter.\n"
                    + "Press 2 (or the tip box) for legend + controls.\n"
                    + "Back or Clear returns to Current. # opens Menu.\n"
                    + "\n"
                    + "Alerts\n"
                    + "In Menu, choose Severe weather alerts On or Off.\n"
                    + "When On, Chinook checks for NWS watches/warnings and unhealthy air quality.\n"
                    + "A red banner on Current means an alert is active — open it, or choose Open Alerts in Menu.\n"
                    + "Alerts are guidance only; always follow official local guidance.\n"
                    + "\n"
                    + "Status bar temperature\n"
                    + "In Menu, turn Status bar temperature On to show the current temperature as a number in the top bar. It updates about every 5, 20, 40 or 60 minutes (your choice) for your saved place, and whenever Chinook loads a forecast.\n"
                    + "\n"
                    + "Daily forecast\n"
                    + "In Menu > Alerts & status bar, turn Daily forecast On and choose a time (7:00 AM to start). Each day Chinook posts today's high and low, the conditions and the chance of precipitation for your saved place; expand it to see any active alerts. Opening the notification shows a summary of the day over whatever is on screen; OK or Back closes it. If there is no signal it uses the saved forecast and says so. It can arrive a few minutes after the set time.\n"
                    + "\n"
                    + "Place / location\n"
                    + "Use my location follows your GPS and refreshes periodically on Current.\n"
                    + "A typed ZIP or city stays put until you use My Location again.\n"
                    + "\n"
                    + "Forecast sources (Menu)\n"
                    + "• National Weather Service — official U.S. forecasts (states & territories).\n"
                    + "• Open-Meteo — global forecasts worldwide (up to 16 days).\n"
                    + "• MET Norway — best for Nordic & Arctic; global coverage via ECMWF elsewhere.\n"
                    + "Outside the U.S., Chinook may suggest Open-Meteo if NWS is selected.\n"
                    + "\n"
                    + "Tips\n"
                    + "Chinook keeps your last place and forecast so Current can open offline, then refreshes when online.\n"
                    + "For My Location, use High accuracy in phone Location settings.\n";
}
