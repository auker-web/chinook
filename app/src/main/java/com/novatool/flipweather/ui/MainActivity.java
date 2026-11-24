package com.novatool.flipweather.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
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
        findViewById(R.id.btnMenu).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btnPlace).setOnClickListener(v -> startActivity(new Intent(this, LocationActivity.class)));
        findViewById(R.id.btnHourly).setOnClickListener(v -> startActivity(new Intent(this, HourlyActivity.class)));
        findViewById(R.id.btnRadar).setOnClickListener(v -> startActivity(new Intent(this, RadarActivity.class)));
        findViewById(R.id.btnHunt).setOnClickListener(v -> startActivity(new Intent(this, HuntActivity.class)));
        findViewById(R.id.alertBanner).setOnClickListener(v -> startActivity(new Intent(this, AlertsActivity.class)));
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
        final LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        add(body, place.label, t.text, 22, true);
        add(body, "Loading…", t.dim, 16, false);
        Http.IO.execute(() -> {
            try {
                ForecastBundle b = WeatherRepository.get(place, force);
                if (Prefs.alertsEnabled()) AlertNotifier.notifyNew(MainActivity.this, b.alerts);
                runOnUiThread(() -> render(b, place));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    body.removeAllViews();
                    add(body, place.label, t.text, 22, true);
                    add(body, "Error: " + Http.niceError(e), t.dim, 16, false);
                });
            }
        });
    }

    private void render(ForecastBundle b, Place place) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        boolean c = Prefs.celsius();
        String u = c ? "C" : "F";

        TextView banner = findViewById(R.id.alertBanner);
        if (Prefs.alertsEnabled() && !b.alerts.isEmpty()) {
            WeatherAlert a = b.alerts.get(0);
            String more = b.alerts.size() > 1 ? "  (+" + (b.alerts.size() - 1) + " more)" : "";
            banner.setText("⚠ " + a.event + more + " — tap for details");
            banner.setVisibility(View.VISIBLE);
        } else {
            banner.setVisibility(View.GONE);
        }

        add(body, place.label, t.text, 22, true);
        add(body, "TODAY · " + b.providerName, t.accent, 13, true);
        add(body, WeatherIcons.glyph(b.current.weatherCode) + "  "
                + Format.temp(b.current.tempF, c) + u + " " + b.current.summary, t.text, 22, true);
        add(body, "Feels " + Format.temp(b.current.feelsF, c)
                + "\nHumidity " + b.current.humidity + "%"
                + "\nWind " + b.current.windDir + " " + Math.round(b.current.windMph) + " mph, gust "
                + Math.round(b.current.gustMph)
                + "\nToday H " + Format.temp(b.current.highF, c) + " L " + Format.temp(b.current.lowF, c)
                + "\nSun " + b.current.sunrise + " - " + b.current.sunset, t.dim, 16, false);

        add(body, "10-DAY FORECAST", t.accent, 13, true);
        for (DayForecast d : b.days) {
            String precip = d.precipChance + "%";
            if (d.precipIn >= 0.05) {
                precip += " " + String.format(java.util.Locale.US, "%.2fin", d.precipIn);
            }
            add(body, WeatherIcons.glyph(d.weatherCode) + " " + d.label
                    + "\nH " + Format.temp(d.highF, c) + " L " + Format.temp(d.lowF, c)
                    + " " + d.summary + "  " + precip + " wind " + Math.round(d.windMph), t.text, 16, false);
        }
    }

    private void add(LinearLayout body, String text, int color, float size, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(size);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, 8, 0, 4);
        body.addView(tv);
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.CURRENT;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int d = Keys.digitOf(keyCode);
        if (d == 5) { load(true); return true; }
        if (d == 3) { startActivity(new Intent(this, RadarActivity.class)); return true; }
        if (d == 6) { startActivity(new Intent(this, HuntActivity.class)); return true; }
        if (Keys.isPound(keyCode)) { startActivity(new Intent(this, SettingsActivity.class)); return true; }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onFlipBack() { moveTaskToBack(true); }
}
