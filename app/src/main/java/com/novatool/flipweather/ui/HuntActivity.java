package com.novatool.flipweather.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.WeatherRepository;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.Solunar;

public class HuntActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Hunt / Fish");
        ((TextView) findViewById(R.id.softKeys)).setText("↑↓ scroll  ·  Menu (top right)  ·  Guidance only");
        TabBar.bind(this, TabBar.Tab.HUNT);
        load();
    }

    private void load() {
        Place place = Prefs.getPlace();
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        if (place == null) {
            add(body, "Set a place first.", t.dim, false);
            return;
        }
        add(body, "Loading…", t.dim, false);
        Http.IO.execute(() -> {
            try {
                ForecastBundle b = WeatherRepository.get(place, false);
                runOnUiThread(() -> render(b));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    body.removeAllViews();
                    add(body, "Error: " + Http.niceError(e), t.dim, false);
                });
            }
        });
    }

    private void render(ForecastBundle b) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        add(body, "Same Excellent / Good / Fair / Bad scale for Hunt and Fish.", t.dim, false);
        for (int i = 0; i < b.days.size(); i++) {
            DayForecast d = b.days.get(i);
            // Shared chance → identical label for both activities
            String label = Solunar.rating(d.huntScore);
            String mark = Solunar.mark(d.huntScore);
            add(body, d.label + "  ·  Moon " + d.moon, t.accent, true);
            add(body, "Hunt " + mark + " " + label + "  —  best " + d.bestHunt
                    + "\nFish " + mark + " " + label + "  —  best " + d.bestFish
                    + "\n" + d.summary + "  ·  Wind " + Math.round(d.windMph)
                    + " mph  ·  Rain " + d.precipChance + "%", t.text, false);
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
    }

    private void add(LinearLayout body, String text, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(bold ? 14 : 15);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, bold ? 8 : 2, 0, bold ? 2 : 8);
        body.addView(tv);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        View scrollChild = findViewById(R.id.body);
        if (scrollChild != null && scrollChild.getParent() instanceof ScrollView) {
            ScrollView scroll = (ScrollView) scrollChild.getParent();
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
}
