package com.novatool.flipweather.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
        load(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Prefs.getPlace() != null) load(false);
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

        add(current, place.label, t.text, 18, true, 2);
        add(current, "TODAY · " + b.providerName, t.accent, 12, true, 2);
        add(current, WeatherIcons.glyph(b.current.weatherCode) + "  "
                + Format.temp(b.current.tempF, c) + u + "  " + b.current.summary, t.text, 22, true, 4);
        add(current, "Feels " + Format.temp(b.current.feelsF, c) + u
                + "  ·  Hum " + b.current.humidity + "%"
                + "\nWind " + b.current.windDir + " " + Math.round(b.current.windMph)
                + " mph (gust " + Math.round(b.current.gustMph) + ")"
                + "\nH " + Format.temp(b.current.highF, c) + "  L " + Format.temp(b.current.lowF, c)
                + "  ·  Sun " + b.current.sunrise + "–" + b.current.sunset, t.dim, 14, false, 2);

        TextView header = findViewById(R.id.forecastHeader);
        header.setText("10-DAY FORECAST  ↓");

        for (int i = 0; i < b.days.size(); i++) {
            DayForecast d = b.days.get(i);
            String precip = d.precipChance + "%";
            if (d.precipIn >= 0.05) {
                precip += " " + String.format(java.util.Locale.US, "%.2fin", d.precipIn);
            }
            add(forecast, WeatherIcons.glyph(d.weatherCode) + "  " + d.label
                            + "\nH " + Format.temp(d.highF, c) + "  L " + Format.temp(d.lowF, c)
                            + "  ·  " + d.summary
                            + "\nRain " + precip + "  ·  Wind " + Math.round(d.windMph) + " mph",
                    t.text, 15, false, 10);
            if (i < b.days.size() - 1) {
                View rule = new View(this);
                rule.setBackgroundColor(0xFF2A4568);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                lp.topMargin = 2;
                lp.bottomMargin = 2;
                forecast.addView(rule, lp);
            }
        }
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
        if (Keys.isPound(keyCode)) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        ScrollView scroll = findViewById(R.id.forecastScroll);
        if (scroll != null) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                scroll.smoothScrollBy(0, Math.max(48, scroll.getHeight() / 3));
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                scroll.smoothScrollBy(0, -Math.max(48, scroll.getHeight() / 3));
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onFlipBack() { moveTaskToBack(true); }
}
