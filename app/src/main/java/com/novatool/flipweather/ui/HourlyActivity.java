package com.novatool.flipweather.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.WeatherRepository;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.WeatherIcons;

public class HourlyActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Hourly");
        findViewById(R.id.softKeys).setVisibility(android.view.View.VISIBLE);
        ((TextView) findViewById(R.id.softKeys)).setText("←→ Current / Hunt   Back exits");
        TabBar.bind(this, TabBar.Tab.HOURLY);
        load();
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.HOURLY;
    }

    private void load() {
        Place place = Prefs.getPlace();
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        if (place == null) {
            add(body, "Set a place first.", t.dim);
            return;
        }
        add(body, "Loading…", t.dim);
        Http.IO.execute(() -> {
            try {
                ForecastBundle b = WeatherRepository.get(place, false);
                runOnUiThread(() -> render(b));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    body.removeAllViews();
                    add(body, "Error: " + Http.niceError(e), t.dim);
                });
            }
        });
    }

    private void render(ForecastBundle b) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        boolean c = Prefs.celsius();
        for (HourForecast h : b.hours) {
            add(body, h.label + "  " + WeatherIcons.glyph(h.weatherCode) + " "
                    + Format.temp(h.tempF, c) + "°  " + h.summary
                    + "\nRain " + h.precipChance + "%  Wind " + Math.round(h.windMph) + " mph", t.text);
        }
    }

    private void add(LinearLayout body, String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(16);
        tv.setPadding(0, 8, 0, 8);
        body.addView(tv);
    }
}
