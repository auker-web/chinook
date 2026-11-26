package com.novatool.flipweather.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.AlertFetcher;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.util.Http;

import java.util.ArrayList;
import java.util.List;

/**
 * One selectable row per active alert. OK opens the full text for that alert only.
 */
public class AlertsActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Alerts");
        ((TextView) findViewById(R.id.softKeys)).setText("↑↓ select alert  ·  OK details  ·  Back exits");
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
        addPlain(body, "Loading alerts…", t.dim);
        Http.IO.execute(() -> {
            try {
                List<WeatherAlert> alerts = AlertFetcher.fetch(place);
                runOnUiThread(() -> {
                    if (!isFinishing()) render(alerts, place);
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

    private void render(List<WeatherAlert> alerts, Place place) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();
        final float dens = getResources().getDisplayMetrics().density;

        List<WeatherAlert> list = new ArrayList<>();
        if (alerts != null) {
            for (WeatherAlert a : alerts) {
                if (a != null) list.add(a);
            }
        }
        if (list.isEmpty()) {
            addPlain(body, "No active alerts for this place.", t.dim);
            return;
        }

        TextView intro = new TextView(this);
        String where = place != null && place.label != null ? place.label : "your place";
        intro.setText(list.size() + " active alert" + (list.size() == 1 ? "" : "s")
                + " · " + where
                + "\n↑↓ select one  ·  OK opens that alert");
        intro.setTextColor(t.dim);
        intro.setTextSize(13);
        intro.setFocusable(false);
        intro.setPadding(0, 0, 0, (int) (10 * dens));
        body.addView(intro);

        View first = null;
        for (int i = 0; i < list.size(); i++) {
            final WeatherAlert a = list.get(i);
            final String title = a.event.length() > 0 ? a.event : "Weather Alert";
            final String full = buildFullText(a);

            final LinearLayout row = FocusRows.row(this, () ->
                    DetailDialog.show(this, title, full));

            // Red alert cards — still use white focus ring via decorateFocus + custom paints
            final int alertFill = 0xFF8B2E2E;
            final int alertFocus = 0xFFB33A3A;
            FocusRows.decorateFocus(row, dens, (v, hasFocus) ->
                    FocusRows.applyFocusChrome(v, hasFocus, dens, alertFill, alertFocus));
            FocusRows.applyFocusChrome(row, false, dens, alertFill, alertFocus);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView event = new TextView(this);
            event.setText(title);
            event.setTextColor(0xFFFFFFFF);
            event.setTextSize(17);
            event.setTypeface(Typeface.DEFAULT_BOLD);

            TextView meta = new TextView(this);
            meta.setText(a.severity + "  ·  " + a.source);
            meta.setTextColor(0xFFFFD0D0);
            meta.setTextSize(13);
            meta.setPadding(0, (int) (4 * dens), 0, 0);

            TextView headline = new TextView(this);
            String head = a.headline;
            if (head == null || head.length() == 0) head = title;
            // Keep list rows short — full text is in the OK dialog
            if (head.length() > 120) head = head.substring(0, 117) + "…";
            headline.setText(head);
            headline.setTextColor(0xFFFFFFFF);
            headline.setTextSize(14);
            headline.setPadding(0, (int) (6 * dens), 0, 0);

            TextView tip = new TextView(this);
            tip.setText("OK for full details");
            tip.setTextColor(0xFFFFD0D0);
            tip.setTextSize(12);
            tip.setPadding(0, (int) (6 * dens), 0, 0);

            textCol.addView(event);
            textCol.addView(meta);
            textCol.addView(headline);
            textCol.addView(tip);
            row.addView(textCol);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (8 * dens);
            body.addView(row, lp);

            if (first == null) first = row;
        }

        if (first != null) {
            final View focusTarget = first;
            focusTarget.post(() -> {
                focusTarget.requestFocus();
                FocusRows.applyFocusChrome(focusTarget, focusTarget.hasFocus(), dens,
                        0xFF8B2E2E, 0xFFB33A3A);
            });
        }
    }

    private static String buildFullText(WeatherAlert a) {
        StringBuilder sb = new StringBuilder();
        sb.append(a.event).append('\n');
        sb.append(a.severity).append("  ·  ").append(a.source).append("\n\n");
        if (a.headline.length() > 0) sb.append(a.headline).append("\n\n");
        if (a.description.length() > 0) sb.append(a.description).append('\n');
        if (a.instruction.length() > 0) {
            if (sb.length() > 0) sb.append('\n');
            sb.append("What to do:\n").append(a.instruction);
        }
        return sb.toString().trim();
    }

    private void addPlain(LinearLayout body, String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(15);
        tv.setPadding(0, 12, 0, 12);
        tv.setFocusable(false);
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
