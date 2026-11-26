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
import com.novatool.flipweather.util.WeatherIcons;

public class MainActivity extends BaseFlipActivity {
    /** One silent GPS attempt per process so tab hops do not re-locate. */
    private static boolean locateAttemptedThisProcess;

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
        if (soft != null) soft.setText("←→ tabs  ·  ↓ 10-day  ·  OK details  ·  # Menu");
        // Paint cached weather immediately, then refresh + silent locate.
        load(true);
        maybeAutoLocate();
        OnboardingDialogs.maybeNwsCoverageTip(this, Prefs.getPlace(), () -> load(true));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Prefs.getPlace() != null) {
            TabBar.bind(this, TabBar.Tab.HOME);
        }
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
                if (Prefs.alertsEnabled()) AlertNotifier.notifyNew(MainActivity.this, b.alerts);
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    render(b, place);
                    hideStatusBanner();
                    TextView soft = findViewById(R.id.softKeys);
                    if (soft != null) soft.setText("←→ tabs  ·  ↓ 10-day  ·  OK details  ·  # Menu");
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    if (cached != null) {
                        showStatusBanner("Showing earlier weather (offline) — " + Http.niceError(e));
                        TextView soft = findViewById(R.id.softKeys);
                        if (soft != null) soft.setText("Offline cache  ·  ←→ tabs  ·  # Menu");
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

    /** Non-blocking: update place to nearest town when permission already granted. */
    private void maybeAutoLocate() {
        if (locateAttemptedThisProcess) return;
        locateAttemptedThisProcess = true;
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return; // do not prompt on every Home open — Place tab owns permission UX
            }
        }
        DeviceLocation.requestFix(this, new DeviceLocation.Callback() {
            @Override public void onFix(double lat, double lon) {
                Prefs.setLocateFailCount(0);
                Http.IO.execute(() -> {
                    Place found = LocationLookup.reverse(lat, lon);
                    if (found == null) return;
                    Place cur = Prefs.getPlace();
                    if (cur != null && roughlySame(cur, found)) return;
                    Prefs.setPlace(found);
                    runOnUiThread(() -> {
                        if (isFinishing()) return;
                        load(true);
                        OnboardingDialogs.maybeNwsCoverageTip(MainActivity.this, found, () -> load(true));
                    });
                });
            }
            @Override public void onError(String message) {
                Prefs.setLocateFailCount(Prefs.locateFailCount() + 1);
                runOnUiThread(() -> {
                    if (!isFinishing()) OnboardingDialogs.maybeLocateReminder(MainActivity.this);
                });
            }
        });
    }

    private static boolean roughlySame(Place a, Place b) {
        if (a == null || b == null) return false;
        double dLat = a.lat - b.lat;
        double dLon = a.lon - b.lon;
        // ~3 km threshold — avoid thrashing the cache for tiny GPS jitter
        return (dLat * dLat + dLon * dLon) < (0.03 * 0.03);
    }

    private void render(ForecastBundle b, Place place) {
        LinearLayout current = findViewById(R.id.currentBody);
        LinearLayout forecast = findViewById(R.id.forecastBody);
        current.removeAllViews();
        forecast.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";

        TextView banner = findViewById(R.id.alertBanner);
        if (Prefs.alertsEnabled() && !b.alerts.isEmpty()) {
            WeatherAlert a = b.alerts.get(0);
            String more = b.alerts.size() > 1 ? "  (+" + (b.alerts.size() - 1) + " more)" : "";
            banner.setText("⚠ " + a.event + more + " — tap for details");
            banner.setVisibility(View.VISIBLE);
        } else {
            banner.setVisibility(View.GONE);
        }

        addHero(current, place.label, WeatherIcons.glyph(b.current.weatherCode), t);
        add(current, "TODAY · " + b.providerName, t.accent, 12, true, 2);
        add(current, Format.temp(b.current.tempF, c) + u + "  " + b.current.summary, t.text, 22, true, 4);
        add(current, "Feels " + Format.temp(b.current.feelsF, c) + u
                + "  ·  Hum " + b.current.humidity + "%"
                + "\nWind " + b.current.windDir + " " + Math.round(b.current.windMph)
                + " mph (gust " + Math.round(b.current.gustMph) + ")"
                + "\nH " + Format.temp(b.current.highF, c) + "  L " + Format.temp(b.current.lowF, c)
                + "  ·  Sun " + b.current.sunrise + "–" + b.current.sunset, t.dim, 14, false, 2);

        // High-contrast cue so the multi-day list is obvious below current conditions
        int dayCount = b.days.size();
        TextView scrollHint = findViewById(R.id.scrollHint);
        if (scrollHint != null) {
            scrollHint.setText("Scroll down for " + dayCount + "-day forecast\nPress ↓");
            scrollHint.setVisibility(View.VISIBLE);
        }

        TextView header = findViewById(R.id.forecastHeader);
        styleForecastHeader(header, t, dayCount);

        for (int i = 0; i < b.days.size(); i++) {
            final DayForecast d = b.days.get(i);
            final LinearLayout row = FocusRows.row(this, () ->
                    DetailDialog.show(this, d.label, ForecastDetail.forDay(d, place)));

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            // Top: day label + big H/L
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView day = new TextView(this);
            day.setText(d.label);
            day.setTextColor(t.accent);
            day.setTextSize(16);
            day.setTypeface(Typeface.DEFAULT_BOLD);
            day.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView temps = new TextView(this);
            temps.setText(Format.temp(d.highF, c) + "° / " + Format.temp(d.lowF, c) + "°");
            temps.setTextColor(t.text);
            temps.setTextSize(20);
            temps.setTypeface(Typeface.DEFAULT_BOLD);
            temps.setPadding(8, 0, 4, 0);

            top.addView(day);
            top.addView(temps);

            TextView cond = new TextView(this);
            cond.setText(d.summary);
            cond.setTextColor(t.text);
            cond.setTextSize(15);
            cond.setPadding(0, 2, 0, 2);

            String precip = "Rain " + d.precipChance + "%";
            if (d.precipIn >= 0.05) {
                precip += " (" + String.format(java.util.Locale.US, "%.2fin", d.precipIn) + ")";
            }
            TextView stats = new TextView(this);
            stats.setText(precip + "   ·   Wind " + Math.round(d.windMph) + " mph");
            stats.setTextColor(t.dim);
            stats.setTextSize(13);

            TextView tip = new TextView(this);
            tip.setText(dayTip(d));
            tip.setTextColor(t.dim);
            tip.setTextSize(12);
            tip.setPadding(0, 4, 0, 0);

            textCol.addView(top);
            textCol.addView(cond);
            textCol.addView(stats);
            textCol.addView(tip);

            TextView icon = new TextView(this);
            icon.setText(WeatherIcons.glyph(d.weatherCode));
            icon.setTextSize(34);
            icon.setGravity(Gravity.CENTER);
            icon.setPadding(10, 0, 0, 0);
            icon.setMinWidth((int) (48 * getResources().getDisplayMetrics().density));

            row.addView(textCol);
            row.addView(icon);
            forecast.addView(row);

            row.setOnFocusChangeListener((v, hasFocus) -> {
                FocusRows.ensureVisible(v);
                tip.setTextColor(hasFocus ? t.accent : t.dim);
                tip.setTypeface(null, hasFocus ? Typeface.BOLD : Typeface.NORMAL);
                cond.setTypeface(null, hasFocus ? Typeface.BOLD : Typeface.NORMAL);
            });

            if (i < b.days.size() - 1) {
                View rule = new View(this);
                rule.setBackgroundColor(0xFF2A4568);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                lp.topMargin = 4;
                lp.bottomMargin = 4;
                forecast.addView(rule, lp);
            }
        }
        // Stay on current weather — do not auto-focus 10-day rows (that scrolls current away).
        ScrollView scroll = findViewById(R.id.forecastScroll);
        if (scroll != null) {
            scroll.post(() -> scroll.scrollTo(0, 0));
        }
    }

    /** Header with a large ↓ cue to scroll into the multi-day list. */
    private void styleForecastHeader(TextView header, ThemeColors t, int dayCount) {
        if (header == null) return;
        String title = dayCount > 0 ? (dayCount + "-DAY FORECAST") : "FORECAST";
        String line = title + "\n▼\nScroll down · OK for details";
        SpannableString ss = new SpannableString(line);
        int arrow = line.indexOf('▼');
        if (arrow >= 0) {
            int px = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 28f,
                    getResources().getDisplayMetrics());
            ss.setSpan(new AbsoluteSizeSpan(px), arrow, arrow + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new ForegroundColorSpan(t.accent), arrow, arrow + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        header.setText(ss);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setLineSpacing(0f, 1.15f);
        header.setTextSize(14);
    }

    /** One-line guidance always visible while browsing days. */
    private static String dayTip(DayForecast d) {
        if (d.weatherCode >= 95) return "Storm risk — plan indoor backup.";
        if (d.weatherCode >= 71 && d.weatherCode <= 86) return "Snow possible — slick surfaces.";
        if (d.precipChance >= 60) return "Wet day likely — pack rain gear.";
        if (d.precipChance >= 30) return "Some chance of precip.";
        if (d.windMph >= 20) return "Breezy day — secure loose items.";
        if (d.highF >= 90) return "Hot afternoon — hydrate early.";
        if (d.lowF <= 32) return "Freeze risk overnight.";
        if (d.weatherCode == 0 || d.weatherCode == 1) return "Clear and open skies.";
        if (d.weatherCode == 2) return "Sun and cloud mix.";
        if (d.weatherCode == 3) return "Cloudy / overcast.";
        if (d.weatherCode == 45 || d.weatherCode == 48) return "Fog may cut visibility.";
        return "Tap OK for the full write-up.";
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
        if (d == 3) { startActivity(new Intent(this, RadarActivity.class)); return true; }
        if (d == 6) { startActivity(new Intent(this, HuntActivity.class)); return true; }
        LinearLayout forecast = findViewById(R.id.forecastBody);
        if (FocusRows.moveFocus(forecast, keyCode)) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onOk() {
        View f = getCurrentFocus();
        if (f != null && f.isClickable()) {
            f.performClick();
            return;
        }
        LinearLayout forecast = findViewById(R.id.forecastBody);
        if (forecast != null && FocusRows.moveFocus(forecast, KeyEvent.KEYCODE_DPAD_DOWN)) {
            View focused = forecast.findFocus();
            if (focused != null && focused.isClickable()) focused.performClick();
        }
    }

    @Override protected void onFlipBack() { moveTaskToBack(true); }
}
