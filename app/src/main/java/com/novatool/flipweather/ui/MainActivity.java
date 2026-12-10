package com.novatool.flipweather.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.AlertFetcher;
import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.DeviceLocation;
import com.novatool.flipweather.data.ForecastCache;
import com.novatool.flipweather.data.LocationLookup;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.WeatherRepository;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.util.ForecastDetail;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.RecordTemps;
import com.novatool.flipweather.util.WeatherIcons;

public class MainActivity extends BaseFlipActivity {
    /** Avoid overlapping GPS requests; time throttle lives in Prefs.lastGpsLocateAt. */
    /** When the silent locate started (0 = none). Expires, so it can never stay stuck. */
    private static long locateStartedAt;
    private static boolean locateInFlight() {
        return locateStartedAt != 0 && System.currentTimeMillis() - locateStartedAt < 90_000L;
    }
    /** Re-check GPS at most this often when place follows device location. */
    private static final long LOCATE_MIN_INTERVAL_MS = 15 * 60 * 1000L;
    private LayoutMode renderedLayout;
    private ForecastBundle lastBundle;
    private Place lastPlace;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Prefs.getPlace() == null) {
            startActivity(new Intent(this, LocationActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        ((TextView) findViewById(R.id.title)).setText("Chinook");
        TabBar.bind(this, TabBar.Tab.HOME);
        findViewById(R.id.alertBanner).setOnClickListener(v ->
                startActivity(new Intent(this, AlertsActivity.class)));
        TextView soft = findViewById(R.id.softKeys);
        if (soft != null) soft.setText("OK details  ·  ↑↓ alerts  ·  ←→ tabs  ·  # Menu");
        // Paint cached weather immediately, then refresh + silent locate.
        load(true);
        maybeAutoLocate();
        OnboardingDialogs.maybeNwsCoverageTip(this, Prefs.getPlace(), () -> load(true));
    }

    @Override
    protected void onResume() {
        super.onResume();
        front = this;
        Place now = Prefs.getPlace();
        if (now != null && lastPlace != null && !roughlySame(now, lastPlace)) load(true);
        // Layout changed in Menu while Home stayed open: draw Home for the new layout.
        if (lastBundle != null && lastPlace != null && renderedLayout != Prefs.layout()) {
            render(lastBundle, lastPlace);
        }
        if (Prefs.getPlace() != null) {
            TabBar.bind(this, TabBar.Tab.HOME);
            maybeAutoLocate();
        }
    }

    @Override
    protected void onPause() {
        if (front == this) front = null;
        super.onPause();
    }

    @Override
    protected void onThemeChanged() {
        if (Prefs.getPlace() != null) load(false);
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.HOME;
    }

    /**
     * Show disk/memory cache right away (offline-friendly), then fetch fresh data.
     * force=true always hits the network after the paint.
     */
    private void load(boolean force) {
        final Place place = Prefs.getPlace();
        if (place == null) return;
        LinearLayout current = findViewById(R.id.currentBody);
        LinearLayout forecast = findViewById(R.id.forecastBody);
        if (current == null || forecast == null) return;

        ForecastBundle cached = WeatherRepository.peekCached(place);
        if (cached != null) {
            render(cached, place);
            showStatusBanner(staleBannerText(true));
            TextView soft = findViewById(R.id.softKeys);
            if (soft != null) soft.setText("Updating…  ·  ←→ tabs  ·  # Menu");
        } else {
            hideStatusBanner();
            current.removeAllViews();
            forecast.removeAllViews();
            ThemeColors t = Prefs.getTheme();
            add(current, place.label, t.text, 20, true, 0);
            add(current, "Loading…", t.dim, 15, false, 0);
        }

        Http.IO.execute(() -> {
            try {
                ForecastBundle b = WeatherRepository.get(place, force);
                if (Prefs.alertsEnabled()) {
                    AlertNotifier.notifyNew(MainActivity.this, AlertFetcher.enabledOnly(b.alerts));
                }
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    render(b, place);
                    hideStatusBanner();
                    TextView soft = findViewById(R.id.softKeys);
                    if (soft != null) soft.setText("OK details  ·  ↑↓ alerts  ·  ←→ tabs  ·  # Menu");
                });
                // Warm today's record high/low so OK details is snappy
                RecordTemps.prefetch(place, 0);
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    if (cached != null) {
                        showStatusBanner("Showing earlier weather (offline) — " + Http.niceError(e));
                        TextView soft = findViewById(R.id.softKeys);
                        if (soft != null) soft.setText("OK details  ·  Offline  ·  # Menu");
                        return;
                    }
                    hideStatusBanner();
                    current.removeAllViews();
                    forecast.removeAllViews();
                    ThemeColors t = Prefs.getTheme();
                    add(current, place.label, t.text, 20, true, 0);
                    add(current, "Error: " + Http.niceError(e), t.dim, 15, false, 0);
                });
            }
        });
    }

    private static String staleBannerText(boolean updating) {
        long age = ForecastCache.ageMs();
        String ageLabel;
        if (age < 60_000L) ageLabel = "a moment ago";
        else if (age < 3_600_000L) ageLabel = (age / 60_000L) + " min ago";
        else if (age < 86_400_000L) ageLabel = (age / 3_600_000L) + " hr ago";
        else ageLabel = "earlier";
        if (updating) {
            return "Showing weather from " + ageLabel + " — updating…";
        }
        return "Showing weather from " + ageLabel;
    }

    private void showStatusBanner(String text) {
        TextView banner = findViewById(R.id.statusBanner);
        if (banner == null) return;
        banner.setText(text);
        banner.setVisibility(View.VISIBLE);
    }

    private void hideStatusBanner() {
        TextView banner = findViewById(R.id.statusBanner);
        if (banner != null) banner.setVisibility(View.GONE);
    }

    /**
     * Non-blocking: refresh place from GPS when the user is following device location
     * (Use my location). Typed ZIP/city places stay sticky until they use My Location again.
     */
    private void maybeAutoLocate() {
        if (!Prefs.placeFollowsGps()) return;
        if (locateInFlight()) return;
        long ago = System.currentTimeMillis() - Prefs.lastGpsLocateAt();
        if (Prefs.lastGpsLocateAt() > 0 && ago < LOCATE_MIN_INTERVAL_MS) return;
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return; // do not prompt on every Home open — Place tab owns permission UX
            }
        }
        locateStartedAt = System.currentTimeMillis();
        DeviceLocation.requestFix(this, new DeviceLocation.Callback() {
            @Override public void onFix(double lat, double lon) {
                Prefs.setLocateFailCount(0);
                applyAutoFix(lat, lon, true);
            }
            @Override public void onRefined(double lat, double lon) {
                applyAutoFix(lat, lon, false);
            }
            @Override public void onError(String message) {
                locateStartedAt = 0;
                // Throttle retries the same as a successful fix so we do not hammer GPS.
                Prefs.setLastGpsLocateAt(System.currentTimeMillis());
                Prefs.setLocateFailCount(Prefs.locateFailCount() + 1);
                runOnUiThread(() -> {
                    if (!isFinishing()) OnboardingDialogs.maybeLocateReminder(MainActivity.this);
                });
            }
        });
    }

    /** Looks up the place name for a fix and reloads Home if the place really changed. */
    private void applyAutoFix(double lat, double lon, boolean first) {
        Http.IO.execute(() -> {
            try {
                Place found = LocationLookup.reverse(lat, lon);
                if (found == null) return;
                Place cur = Prefs.getPlace();
                // Still mark locate time even if we did not move far enough to reload.
                if (cur != null && roughlySame(cur, found)) {
                    Prefs.setLastGpsLocateAt(System.currentTimeMillis());
                    return;
                }
                Prefs.setPlace(found, true);
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    load(true);
                    if (first) OnboardingDialogs.maybeNwsCoverageTip(MainActivity.this, found, () -> load(true));
                });
            } finally {
                if (first) locateStartedAt = 0;
            }
        });
    }

    /** The Home screen currently in front, if any (for late GPS upgrades). */
    private static MainActivity front;

    /** Called when a better GPS fix replaced the saved place after Home was already showing. */
    static void placeRefined() {
        MainActivity m = front;
        if (m != null && !m.isFinishing()) m.load(true);
    }

    private static boolean roughlySame(Place a, Place b) {
        if (a == null || b == null) return false;
        double dLat = a.lat - b.lat;
        double dLon = a.lon - b.lon;
        // ~3 km threshold — avoid thrashing the cache for tiny GPS jitter
        return (dLat * dLat + dLon * dLon) < (0.03 * 0.03);
    }

    private void render(ForecastBundle b, Place place) {
        lastBundle = b;
        lastPlace = place;
        renderedLayout = Prefs.layout();
        LinearLayout current = findViewById(R.id.currentBody);
        LinearLayout forecast = findViewById(R.id.forecastBody);
        if (current == null) return;
        current.removeAllViews();
        if (forecast != null) forecast.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        if (b == null || b.current == null) {
            add(current, place != null ? place.label : "Chinook", t.text, 20, true, 0);
            add(current, "No current conditions available.", t.dim, 15, false, 0);
            return;
        }
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";

        final float dens = getResources().getDisplayMetrics().density;
        final int panel = t.panel;
        final int focusFill = t.focus;
        final int alertFill = 0xFFE85D5D;
        final int alertFocus = 0xFFFF6B6B;

        TextView banner = findViewById(R.id.alertBanner);
        if (banner != null) {
            java.util.List<WeatherAlert> shown = AlertFetcher.enabledOnly(b.alerts);
            if (!shown.isEmpty()) {
                WeatherAlert a = shown.get(0);
                String more = shown.size() > 1 ? "  (+" + (shown.size() - 1) + " more)" : "";
                banner.setText("⚠ " + a.event + more + "\nOK for alert details");
                banner.setVisibility(View.VISIBLE);
                FocusRows.bindSelectable(banner, dens, alertFill, alertFocus, () ->
                        startActivity(new Intent(this, AlertsActivity.class)));
            } else {
                banner.setVisibility(View.GONE);
                banner.setFocusable(false);
                banner.setOnClickListener(null);
                banner.setOnFocusChangeListener(null);
            }
        }

        addHero(current, place.label, WeatherIcons.glyph(b.current.weatherCode), t);
        // Simple keeps Home short: no source line, no humidity, no sunrise / sunset (OK shows them all).
        final boolean simple = Prefs.layout() == LayoutMode.SIMPLE;
        if (!simple) add(current, "TODAY · " + b.providerName, t.accent, 12, true, 2);
        add(current, Format.temp(b.current.tempF, c) + u + "  " + b.current.summary, t.text, 22, true, 4);
        String rise = b.current.sunrise;
        String set = b.current.sunset;
        if (!com.novatool.flipweather.util.SunTimes.usable(rise)
                || !com.novatool.flipweather.util.SunTimes.usable(set)) {
            String[] sun = com.novatool.flipweather.util.SunTimes.forDay(place.lat, place.lon, 0,
                    com.novatool.flipweather.util.PlaceZone.resolve(b.zoneId, place.lat, place.lon));
            if (!com.novatool.flipweather.util.SunTimes.usable(rise)) rise = sun[0];
            if (!com.novatool.flipweather.util.SunTimes.usable(set)) set = sun[1];
        }
        add(current, "Feels " + Format.temp(b.current.feelsF, c) + u
                + (simple ? "" : "  ·  Hum " + b.current.humidity + "%")
                + "\nWind " + b.current.windDir + " " + Math.round(b.current.windMph)
                + " mph (gust " + Math.round(b.current.gustMph) + ")"
                + "\nH " + Format.temp(b.current.highF, c) + "  L " + Format.temp(b.current.lowF, c)
                + (simple ? "" : "\nSunrise " + rise + "  ·  Sunset " + set), t.dim, 14, false, 2);
        add(current, "OK for full details", t.accent, 12, true, 6);

        // Current conditions box — always re-paint ring after focus lands
        FocusRows.bindSelectable(current, dens, panel, focusFill, this::openCurrentDetails);
        FocusRows.takeFocus(current, dens, panel, focusFill);

        // Point users to the dedicated Days tab (easier than scrolling under current)
        int dayCount = b.days.size();
        TextView scrollHint = findViewById(R.id.scrollHint);
        if (scrollHint != null) {
            scrollHint.setText("→ Daily tab for " + dayCount + "-day forecast\nPress → or open Daily");
            scrollHint.setVisibility(View.VISIBLE);
            scrollHint.setFocusable(false);
            scrollHint.setOnClickListener(v ->
                    startActivity(new Intent(this, ForecastActivity.class)));
        }
        TextView header = findViewById(R.id.forecastHeader);
        if (header != null) header.setVisibility(View.GONE);
        if (forecast != null) forecast.removeAllViews();
    }

    private void openCurrentDetails() {
        if (lastBundle == null || lastBundle.current == null) return;
        final Place place = lastPlace;
        final ForecastBundle bundle = lastBundle;
        final TextView soft = findViewById(R.id.softKeys);
        final CharSequence softPrev = soft != null ? soft.getText() : null;
        if (soft != null) soft.setText("Loading record temps…");
        Http.IO.execute(() -> {
            RecordTemps.Result rec = RecordTemps.forDay(place, 0);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (soft != null && softPrev != null) soft.setText(softPrev);
                DetailDialog.show(this, "Current conditions",
                        ForecastDetail.forCurrent(bundle.current, place, bundle.providerName, rec, bundle.hours));
            });
        });
    }

    private void addHero(LinearLayout body, String place, String emoji, ThemeColors t) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView left = new TextView(this);
        left.setText(place);
        left.setTextColor(t.text);
        left.setTextSize(18);
        left.setTypeface(Typeface.DEFAULT_BOLD);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView right = new TextView(this);
        right.setText(emoji);
        right.setTextSize(36);
        right.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        right.setPadding(8, 0, 0, 0);
        row.addView(left);
        row.addView(right);
        body.addView(row);
    }

    private TextView add(LinearLayout body, String text, int color, float size, boolean bold, int padV) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(size);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, padV, 0, padV);
        body.addView(tv);
        return tv;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int d = Keys.digitOf(keyCode);
        if (d == 5) { load(true); return true; }
        if (d == 3 && Prefs.layout().canOpen(SectionNav.Section.RADAR)) {
            Intent i = new Intent(this, RadarActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            return true;
        }
        if (d == 6 && Prefs.layout().canOpen(SectionNav.Section.HUNT)) {
            Intent i = new Intent(this, HuntActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            return true;
        }
        // Explicit ↑↓ between alert banner and current box (ScrollView can confuse focusSearch)
        View banner = findViewById(R.id.alertBanner);
        View current = findViewById(R.id.currentBody);
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP
                && current != null && current.hasFocus()
                && banner != null && banner.getVisibility() == View.VISIBLE && banner.isFocusable()) {
            banner.requestFocus();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                && banner != null && banner.hasFocus()
                && current != null && current.isFocusable()) {
            current.requestFocus();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onOk() {
        View f = getCurrentFocus();
        if (f != null && f.getId() == R.id.alertBanner) {
            startActivity(new Intent(this, AlertsActivity.class));
            return;
        }
        if (f != null && f.getId() == R.id.currentBody) {
            openCurrentDetails();
            return;
        }
        if (f != null && f.isClickable()) {
            f.performClick();
            return;
        }
        openCurrentDetails();
    }

    @Override protected void onFlipBack() { moveTaskToBack(true); }

    /** Right soft key on Home closes Chinook (finish), so say so. */
    @Override protected String softRightLabel() { return "Exit"; }
}
