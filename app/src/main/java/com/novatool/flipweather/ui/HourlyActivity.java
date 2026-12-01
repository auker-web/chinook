package com.novatool.flipweather.ui;

import android.graphics.Typeface;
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
        ((TextView) findViewById(R.id.softKeys)).setText("←→ tabs  ·  ↑↓ select  ·  OK details  ·  # Menu");
        TabBar.bind(this, TabBar.Tab.HOURLY);
        load();
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.HOURLY;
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
        ForecastBundle cached = WeatherRepository.peekCached(place);
        if (cached != null && cached.hours != null && !cached.hours.isEmpty()) {
            render(cached, place);
        } else {
            add(body, "Loading…", t.dim);
        }
        Http.IO.execute(() -> {
            try {
                ForecastBundle b = WeatherRepository.get(place, cached == null);
                runOnUiThread(() -> {
                    if (!isFinishing()) render(b, place);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    if (cached != null && cached.hours != null && !cached.hours.isEmpty()) {
                        TextView soft = findViewById(R.id.softKeys);
                        if (soft != null) soft.setText("Showing earlier hours (offline)  ·  # Menu");
                        return;
                    }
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
        if (b == null || b.hours == null || b.hours.isEmpty()) {
            add(body, "No hourly forecast for this place.", t.dim);
            return;
        }
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";

        for (int i = 0; i < b.hours.size(); i++) {
            final HourForecast h = b.hours.get(i);
            final LinearLayout row = FocusRows.row(this, () ->
                    DetailDialog.show(this, h.label, ForecastDetail.forHour(h, place)));

            // Left column: time + condition + stats
            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            // Top line: time + big temp
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView time = new TextView(this);
            time.setText(h.label);
            time.setTextColor(t.accent);
            time.setTextSize(16);
            time.setTypeface(Typeface.DEFAULT_BOLD);
            time.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView temp = new TextView(this);
            temp.setText(Format.temp(h.tempF, c) + u);
            temp.setTextColor(t.text);
            temp.setTextSize(22);
            temp.setTypeface(Typeface.DEFAULT_BOLD);
            temp.setPadding(8, 0, 4, 0);

            top.addView(time);
            top.addView(temp);

            TextView cond = new TextView(this);
            cond.setText(h.summary);
            cond.setTextColor(t.text);
            cond.setTextSize(15);
            cond.setPadding(0, 2, 0, 2);

            TextView stats = new TextView(this);
            stats.setText("Rain " + h.precipChance + "%   ·   Wind " + Math.round(h.windMph) + " mph");
            stats.setTextColor(t.dim);
            stats.setTextSize(13);

            // Extra tip line — visible on the list so scrolling shows more without opening OK
            TextView tip = new TextView(this);
            tip.setText(hourTip(h));
            tip.setTextColor(t.dim);
            tip.setTextSize(12);
            tip.setPadding(0, 4, 0, 0);
            tip.setTag("tip");

            textCol.addView(top);
            textCol.addView(cond);
            textCol.addView(stats);
            textCol.addView(tip);

            TextView icon = new TextView(this);
            icon.setText(WeatherIcons.glyph(h.weatherCode));
            icon.setTextSize(34);
            icon.setGravity(Gravity.CENTER);
            icon.setPadding(10, 0, 0, 0);
            icon.setMinWidth((int) (48 * getResources().getDisplayMetrics().density));

            row.addView(textCol);
            row.addView(icon);
            body.addView(row);

            FocusRows.decorateFocus(row, getResources().getDisplayMetrics().density, (v, hasFocus) -> {
                tip.setTextColor(hasFocus ? t.accent : t.dim);
                tip.setTypeface(null, hasFocus ? Typeface.BOLD : Typeface.NORMAL);
                cond.setTypeface(null, hasFocus ? Typeface.BOLD : Typeface.NORMAL);
            });

            if (i < b.hours.size() - 1) {
                View rule = new View(this);
                rule.setBackgroundColor(0xFF2A4568);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                lp.topMargin = 4;
                lp.bottomMargin = 4;
                body.addView(rule, lp);
            }
        }
        View first = body.getChildAt(0);
        if (first != null) first.post(first::requestFocus);
    }

    /** One-line guidance always visible while browsing hours. */
    private static String hourTip(HourForecast h) {
        if (h.weatherCode >= 95) return "Storm risk — seek shelter if nearby.";
        if (h.weatherCode >= 71 && h.weatherCode <= 86) return "Snow possible — slick surfaces.";
        if (h.precipChance >= 60) return "Likely wet — bring rain gear.";
        if (h.precipChance >= 30) return "Some chance of precip.";
        if (h.windMph >= 20) return "Windy hour — secure loose items.";
        if (h.weatherCode == 0 || h.weatherCode == 1) return "Clear and open skies.";
        if (h.weatherCode == 2) return "Sun and cloud mix.";
        if (h.weatherCode == 3) return "Cloudy / overcast.";
        if (h.weatherCode == 45 || h.weatherCode == 48) return "Fog may cut visibility.";
        return "Press OK for the full write-up.";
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
