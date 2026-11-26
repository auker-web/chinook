package com.novatool.flipweather.ui;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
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
        ((TextView) findViewById(R.id.softKeys)).setText("↑↓ select  ·  OK expands  ·  Back exits");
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
            addPlain(body, "Set a place first.", t.dim);
            return;
        }
        addPlain(body, "Loading…", t.dim);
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
                    addPlain(body, "Error: " + Http.niceError(e), t.dim);
                });
            }
        });
    }

    private void render(ForecastBundle b) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        final float dens = getResources().getDisplayMetrics().density;
        if (b == null || b.alerts == null || b.alerts.isEmpty()) {
            addPlain(body, "No active alerts for this place.", t.dim);
            return;
        }
        View first = null;
        for (WeatherAlert a : b.alerts) {
            if (a == null) continue;
            final String full = a.event + " · " + a.severity + " · " + a.source
                    + "\n" + a.headline
                    + (a.description.length() > 0 ? "\n\n" + a.description : "")
                    + (a.instruction.length() > 0 ? "\n\nWhat to do:\n" + a.instruction : "");
            TextView row = new TextView(this);
            row.setText(a.event + " · " + a.severity + "\n" + a.headline
                    + "\nOK for full details");
            row.setTextColor(0xFFFFFFFF);
            row.setTextSize(15);
            int pad = (int) (12 * dens);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (8 * dens);
            body.addView(row, lp);

            final int alertFill = 0xFFE85D5D;
            final int alertFocus = 0xFFFF6B6B;
            FocusRows.bindSelectable(row, dens, alertFill, alertFocus, () ->
                    DetailDialog.show(this, a.event, full));
            if (first == null) first = row;
        }
        if (first != null) {
            FocusRows.takeFocus(first, dens, 0xFFE85D5D, 0xFFFF6B6B);
        }
    }

    private void addPlain(LinearLayout body, String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(15);
        tv.setPadding(0, 12, 0, 12);
        body.addView(tv);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        LinearLayout body = findViewById(R.id.body);
        if (FocusRows.moveFocus(body, keyCode)) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onOk() {
        View f = getCurrentFocus();
        if (f != null && f.isClickable()) {
            f.performClick();
        }
    }
}
