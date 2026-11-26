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
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.Solunar;
import com.novatool.flipweather.util.WeatherIcons;

public class HuntActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Hunt / Fish");
        ((TextView) findViewById(R.id.softKeys)).setText("←→ tabs  ·  ↑↓ select  ·  OK details  ·  # Menu");
        TabBar.bind(this, TabBar.Tab.HUNT);
        load();
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.HUNT;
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
            addPlain(body, "Set a place first.", t.dim);
            return;
        }
        ForecastBundle cached = WeatherRepository.peekCached(place);
        if (cached != null && cached.days != null && !cached.days.isEmpty()) {
            render(cached, place);
        } else {
            addPlain(body, "Loading…", t.dim);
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
                    if (cached != null && cached.days != null && !cached.days.isEmpty()) {
                        TextView soft = findViewById(R.id.softKeys);
                        if (soft != null) soft.setText("Showing earlier data (offline)  ·  # Menu");
                        return;
                    }
                    body.removeAllViews();
                    addPlain(body, "Error: " + Http.niceError(e), t.dim);
                });
            }
        });
    }

    private void render(ForecastBundle b, Place place) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        if (b == null || b.days == null || b.days.isEmpty()) {
            addPlain(body, "No hunt/fish outlook for this place.", t.dim);
            return;
        }
        for (int i = 0; i < b.days.size(); i++) {
            final DayForecast d = b.days.get(i);
            String label = Solunar.rating(d.huntScore);
            String mark = Solunar.mark(d.huntScore);

            LinearLayout row = FocusRows.row(this, () ->
                    DetailDialog.show(this, d.label, ForecastDetail.forHunt(d, place)));

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView day = new TextView(this);
            day.setText(d.label + "  ·  Moon " + d.moon);
            day.setTextColor(t.accent);
            day.setTextSize(14);
            day.setTypeface(Typeface.DEFAULT_BOLD);

            TextView detail = new TextView(this);
            detail.setText("Hunt " + mark + " " + label + "  —  best " + d.bestHunt
                    + "\nFish " + mark + " " + label + "  —  best " + d.bestFish
                    + "\n" + d.summary + "  ·  Wind " + Math.round(d.windMph)
                    + " mph  ·  Rain " + d.precipChance + "%");
            detail.setTextColor(t.text);
            detail.setTextSize(14);

            textCol.addView(day);
            textCol.addView(detail);

            LinearLayout icons = new LinearLayout(this);
            icons.setOrientation(LinearLayout.VERTICAL);
            icons.setGravity(Gravity.CENTER_HORIZONTAL);
            icons.setPadding(8, 0, 0, 0);

            TextView moodTv = new TextView(this);
            moodTv.setText(WeatherIcons.moodEmoji(d.huntScore));
            moodTv.setTextSize(32);
            moodTv.setGravity(Gravity.CENTER);

            TextView wxTv = new TextView(this);
            wxTv.setText(WeatherIcons.glyph(d.weatherCode));
            wxTv.setTextSize(28);
            wxTv.setGravity(Gravity.CENTER);
            wxTv.setPadding(0, 4, 0, 0);

            icons.addView(moodTv);
            icons.addView(wxTv);

            row.addView(textCol);
            row.addView(icons);
            body.addView(row);

            if (i < b.days.size() - 1) {
                View rule = new View(this);
                rule.setBackgroundColor(0xFF2A4568);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                lp.topMargin = 6;
                lp.bottomMargin = 6;
                body.addView(rule, lp);
            }
        }
        View first = body.getChildAt(0);
        if (first != null) first.post(first::requestFocus);
    }

    private void addPlain(LinearLayout body, String text, int color) {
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
