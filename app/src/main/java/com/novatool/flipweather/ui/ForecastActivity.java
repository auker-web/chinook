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
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.ForecastDetail;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.RecordTemps;
import com.novatool.flipweather.util.WeatherIcons;

/** Dedicated multi-day forecast tab (easier to find than scrolling under Home). */
public class ForecastActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Daily");
        findViewById(R.id.softKeys).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.softKeys)).setText("←→ tabs  ·  ↑↓ select  ·  OK details  ·  # Menu");
        TabBar.bind(this, TabBar.Tab.DAYS);
        load();
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.DAYS;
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
            add(body, "Set a place first (Menu > Place).", t.dim);
            return;
        }
        ForecastBundle cached = WeatherRepository.peekCached(place);
        if (cached != null) {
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
                    if (cached != null) {
                        TextView soft = findViewById(R.id.softKeys);
                        if (soft != null) soft.setText("Showing earlier forecast (offline)  ·  # Menu");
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
        if (b == null || b.days == null || b.days.isEmpty()) {
            add(body, "No multi-day forecast for this place.", t.dim);
            return;
        }
        boolean c = Prefs.celsius();

        TextView intro = new TextView(this);
        intro.setText(b.days.size() + "-day forecast · " + place.label + "\n↑↓ select · OK full details");
        intro.setTextColor(t.dim);
        intro.setTextSize(13);
        intro.setPadding(0, 0, 0, 10);
        body.addView(intro);

        for (int i = 0; i < b.days.size(); i++) {
            final DayForecast d = b.days.get(i);
            final int dayIndex = i;
            final LinearLayout row = FocusRows.row(this, () -> openDayDetails(d, place, dayIndex, b.hours));

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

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
            body.addView(row);

            FocusRows.decorateFocus(row, getResources().getDisplayMetrics().density, (v, hasFocus) -> {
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
                body.addView(rule, lp);
            }
        }
        View first = body.getChildAt(1); // after intro
        if (first != null) first.post(first::requestFocus);
    }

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
        return "Press OK for the full write-up.";
    }

    private void openDayDetails(DayForecast d, Place place, int dayIndex,
                                java.util.List<com.novatool.flipweather.model.HourForecast> hours) {
        final TextView soft = findViewById(R.id.softKeys);
        final CharSequence softPrev = soft != null ? soft.getText() : null;
        if (soft != null) soft.setText("Loading record temps…");
        Http.IO.execute(() -> {
            RecordTemps.Result rec = RecordTemps.forDay(place, dayIndex);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (soft != null && softPrev != null) soft.setText(softPrev);
                DetailDialog.show(this, d.label,
                        ForecastDetail.forDay(d, place, dayIndex, rec, hours));
            });
        });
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
