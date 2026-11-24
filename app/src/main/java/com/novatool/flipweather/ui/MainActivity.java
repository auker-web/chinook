package com.novatool.flipweather.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.AlertNotifier;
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
        if (soft != null) soft.setText("↑↓ select day  ·  OK details  ·  ←→ tabs  ·  5 refresh");
        load(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Prefs.getPlace() != null) {
            TabBar.bind(this, TabBar.Tab.HOME);
            load(false);
        }
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.HOME;
    }

    private void load(boolean force) {
        final Place place = Prefs.getPlace();
        if (place == null) return;
        LinearLayout current = findViewById(R.id.currentBody);
        LinearLayout forecast = findViewById(R.id.forecastBody);
        current.removeAllViews();
        forecast.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        add(current, place.label, t.text, 20, true, 0);
        add(current, "Loading…", t.dim, 15, false, 0);
        Http.IO.execute(() -> {
            try {
                ForecastBundle b = WeatherRepository.get(place, force);
                if (Prefs.alertsEnabled()) AlertNotifier.notifyNew(MainActivity.this, b.alerts);
                runOnUiThread(() -> render(b, place));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    current.removeAllViews();
                    forecast.removeAllViews();
                    add(current, place.label, t.text, 20, true, 0);
                    add(current, "Error: " + Http.niceError(e), t.dim, 15, false, 0);
                });
            }
        });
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

        TextView header = findViewById(R.id.forecastHeader);
        header.setText("10-DAY FORECAST  ↓  (OK for details)");

        for (int i = 0; i < b.days.size(); i++) {
            final DayForecast d = b.days.get(i);
            String precip = d.precipChance + "%";
            if (d.precipIn >= 0.05) {
                precip += " " + String.format(java.util.Locale.US, "%.2fin", d.precipIn);
            }
            LinearLayout row = FocusRows.row(this, () ->
                    DetailDialog.show(this, d.label, ForecastDetail.forDay(d, place)));
            fillDayRow(row, d.label,
                    "H " + Format.temp(d.highF, c) + "  L " + Format.temp(d.lowF, c)
                            + "  ·  " + d.summary
                            + "\nRain " + precip + "  ·  Wind " + Math.round(d.windMph) + " mph",
                    WeatherIcons.glyph(d.weatherCode), t);
            forecast.addView(row);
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

    private void fillDayRow(LinearLayout row, String title, String detail, String emoji, ThemeColors t) {
        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(t.text);
        t1.setTextSize(15);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        TextView t2 = new TextView(this);
        t2.setText(detail);
        t2.setTextColor(t.dim);
        t2.setTextSize(14);
        textCol.addView(t1);
        textCol.addView(t2);
        TextView icon = new TextView(this);
        icon.setText(emoji);
        icon.setTextSize(WeatherIcons.largeSize());
        icon.setGravity(Gravity.CENTER);
        icon.setPadding(10, 0, 0, 0);
        row.addView(textCol);
        row.addView(icon);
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
