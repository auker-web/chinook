package com.novatool.flipweather.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.WeatherRepository;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.ForecastDetail;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.WeatherIcons;

public class HourlyActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Hourly");
        findViewById(R.id.softKeys).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.softKeys)).setText("↑↓ select hour  ·  OK details  ·  ←→ tabs");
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
                runOnUiThread(() -> render(b, place));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    body.removeAllViews();
                    add(body, "Error: " + Http.niceError(e), t.dim);
                });
            }
        });
    }

    private void render(ForecastBundle b, Place place) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        boolean c = Prefs.celsius();
        for (int i = 0; i < b.hours.size(); i++) {
            final HourForecast h = b.hours.get(i);
            LinearLayout row = FocusRows.row(this, () ->
                    DetailDialog.show(this, h.label, ForecastDetail.forHour(h, place)));
            TextView tv = new TextView(this);
            tv.setText(h.label + "  " + Format.temp(h.tempF, c) + "°  " + h.summary
                    + "\nRain " + h.precipChance + "%  ·  Wind " + Math.round(h.windMph) + " mph");
            tv.setTextColor(t.text);
            tv.setTextSize(15);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView icon = new TextView(this);
            icon.setText(WeatherIcons.glyph(h.weatherCode));
            icon.setTextSize(WeatherIcons.largeSize());
            icon.setPadding(8, 0, 0, 0);
            icon.setGravity(Gravity.CENTER);
            row.addView(tv);
            row.addView(icon);
            body.addView(row);
            if (i < b.hours.size() - 1) {
                View rule = new View(this);
                rule.setBackgroundColor(0xFF2A4568);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                lp.topMargin = 2;
                lp.bottomMargin = 2;
                body.addView(rule, lp);
            }
        }
        View first = body.getChildAt(0);
        if (first != null) first.post(first::requestFocus);
    }

    private void add(LinearLayout body, String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(15);
        tv.setPadding(0, 8, 0, 8);
        body.addView(tv);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            return super.onKeyDown(keyCode, event);
        }
        LinearLayout body = findViewById(R.id.body);
        if (FocusRows.moveFocus(body, keyCode)) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onOk() {
        View f = getCurrentFocus();
        if (f != null && f.isClickable()) f.performClick();
    }
}
