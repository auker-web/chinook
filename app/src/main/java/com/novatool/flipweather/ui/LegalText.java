package com.novatool.flipweather.ui;

/** Short legal copy for Flip dialogs and About. */
final class LegalText {
    private LegalText() {}

    static final String TERMS_TITLE = "License & Terms";

    static final String SOURCE_URL = "https://github.com/auker-web/chinook";

    /** yapchik softkey library, LGPL-3.0-or-later. */
    static final String YAPCHIK_NOTICE =
            "Chinook includes the yapchik softkey library, version 1.0.2, Copyright © 2026 theOnionsAreWatching, "
                    + "used under the GNU Lesser General Public License, version 3 or (at your option) any later version (LGPL-3.0-or-later). "
                    + "Its source is at https://github.com/theOnionsAreWatching/yapchik and in Chinook's source code. "
                    + "A copy of the LGPL is at https://www.gnu.org/licenses/lgpl-3.0.html. "
                    + "yapchik is written in Kotlin, so a few small parts of the Kotlin standard library (Apache License 2.0, JetBrains) are also included.";

    static final String TERMS =
            "Welcome to Chinook\n"
                    + "\n"
                    + "Chinook is free software for flip phones.\n"
                    + "\n"
                    + "1. License (GPLv3)\n"
                    + "Copyright © RekwaSoftware.\n"
                    + "Chinook is licensed under the GNU General Public License, version 3 or (at your option) any later version (GPL-3.0-or-later). You may use, study, share and change it under that license. A copy is at https://www.gnu.org/licenses/gpl-3.0.html\n"
                    + "\n"
                    + "2. Source code\n"
                    + SOURCE_URL + "\n"
                    + "\n"
                    + "3. No warranty\n"
                    + "This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for details. Chinook is provided “as is.”\n"
                    + "\n"
                    + "4. Weather information\n"
                    + "Forecasts, radar, alerts and maps come from third-party free services (National Weather Service, Open-Meteo, MET Norway, RainViewer, OpenStreetMap, Esri and others), each with its own terms. For example, Open-Meteo’s free tier is for non-commercial use only. Conditions can change quickly. Always use your own judgment for safety, travel, outdoor activity and emergency decisions.\n"
                    + "\n"
                    + "5. Location and network\n"
                    + "If you allow location access, Chinook may use it to suggest a nearby place. Data use is subject to your carrier’s rates and coverage.\n"
                    + "\n"
                    + "6. Third-party code\n"
                    + YAPCHIK_NOTICE + "\n"
                    + "\n"
                    + "7. Continuing\n"
                    + "Press Accept to continue and confirm that you have read this notice.\n";

    static final String ABOUT =
            "Chinook\n"
                    + "Weather for flip phones\n"
                    + "\n"
                    + "Chinook brings current conditions, hourly and multi-day forecasts, radar, hunt and fish timing, and severe weather alerts to keypad phones such as the Kyocera E4830.\n"
                    + "\n"
                    + "Data sources\n"
                    + "• National Weather Service (U.S.)\n"
                    + "• Open-Meteo\n"
                    + "• MET Norway\n"
                    + "• RainViewer (radar)\n"
                    + "• OpenStreetMap / Esri (map tiles)\n"
                    + "These are free third-party services with their own terms (Open-Meteo’s free tier is non-commercial).\n"
                    + "\n"
                    + "Location on the E4830 uses Android LocationManager only (GPS / Network). It does not require Google Play Services.\n"
                    + "\n"
                    + "© RekwaSoftware. Free software under the GNU GPL v3 or later, with NO WARRANTY.\n"
                    + "Source: " + SOURCE_URL + "\n"
                    + "\n"
                    + "Softkey bar: " + YAPCHIK_NOTICE + "\n"
                    + "\n"
                    + "See License & Terms for details.\n";
}
