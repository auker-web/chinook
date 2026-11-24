package com.novatool.flipweather.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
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
        ((TextView) findViewById(R.id.softKeys)).setText("←→ Hourly / Current   Guidance only");
        TabBar.bind(this, TabBar.Tab.HUNT);
        load();
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.HUNT;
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
        for (DayForecast d : b.days) {
            add(body, d.label + " · Moon " + d.moon
                    + "\nHunt " + Solunar.mark(d.huntScore) + " "
                    + Solunar.rating(d.huntScore) + " — best " + d.bestHunt
                    + "\nFish " + Solunar.mark(d.fishScore) + " "
                    + Solunar.rating(d.fishScore) + " — best " + d.bestFish
                    + "\n" + d.summary + " · Wind " + Math.round(d.windMph)
                    + " mph · Rain " + d.precipChance + "%", t.text);
        }
    }

    private void add(LinearLayout body, String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(16);
        tv.setPadding(0, 10, 0, 10);
        body.addView(tv);
    }
}
