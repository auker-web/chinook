package com.novatool.flipweather.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.WeatherRepository;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.util.Http;

public class AlertsActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Alerts");
        ((TextView) findViewById(R.id.softKeys)).setText("NWS + unhealthy AQI · Back exits");
        TabBar.bind(this, TabBar.Tab.NONE);
        load();
    }

    @Override
    protected void onThemeChanged() {
        load();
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
                ForecastBundle b = WeatherRepository.get(place, true);
                runOnUiThread(() -> {
                    if (!isFinishing()) render(b);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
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
        if (b == null || b.alerts == null || b.alerts.isEmpty()) {
            add(body, "No active alerts for this place.", t.dim);
            return;
        }
        for (WeatherAlert a : b.alerts) {
            if (a == null) continue;
            add(body, a.event + " · " + a.severity + " · " + a.source
                    + "\n" + a.headline
                    + (a.description.length() > 0 ? "\n\n" + a.description : "")
                    + (a.instruction.length() > 0 ? "\n\nWhat to do:\n" + a.instruction : ""),
                    t.text);
        }
    }

    private void add(LinearLayout body, String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(15);
        tv.setPadding(0, 12, 0, 12);
        body.addView(tv);
    }
}
