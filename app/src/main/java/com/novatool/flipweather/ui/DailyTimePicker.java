package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.DailyForecastText;

/**
 * Time for the Daily forecast: a short list of times, every 30 minutes. D-pad up / down moves
 * the highlight; OK picks the highlighted time and closes the dialog.
 */
final class DailyTimePicker {
    interface Chosen { void onChosen(int minuteOfDay); }

    private DailyTimePicker() {}

    static void show(final Activity a, int current, final Chosen chosen) {
        if (a == null || a.isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (10 * dens);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        TextView hint = new TextView(a);
        hint.setText("Move up / down, then press OK to choose.");
        hint.setTextColor(t.dim);
        hint.setTextSize(14);
        hint.setPadding(0, 0, 0, pad / 2);
        box.addView(hint);

        final AlertDialog[] holder = new AlertDialog[1];
        TextView start = null;
        TextView nearest = null;
        int nearestGap = Integer.MAX_VALUE;
        for (int m = DailyForecastText.FIRST_MINUTE; m <= DailyForecastText.LAST_MINUTE;
                m += DailyForecastText.STEP_MINUTES) {
            final int minute = m;
            TextView row = new TextView(a);
            row.setText(DailyForecastText.timeLabel(m));
            row.setTextColor(t.text);
            row.setTextSize(18);
            row.setPadding(pad, pad, pad, pad);
            row.setBackground(ThemeApplier.rowBackground(t, false, dens));
            row.setFocusable(true);
            row.setClickable(true);
            row.setOnFocusChangeListener((v, has) ->
                    v.setBackground(ThemeApplier.rowBackground(Prefs.getTheme(), has, dens)));
            Runnable pick = () -> {
                if (holder[0] != null) holder[0].dismiss();
                if (chosen != null) chosen.onChosen(minute);
            };
            row.setOnClickListener(v -> pick.run());
            row.setOnKeyListener((v, code, e) -> {
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0
                        && (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                        || code == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                    pick.run();
                    return true;
                }
                return false;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = pad / 2;
            box.addView(row, lp);
            int gap = Math.abs(m - current);
            if (gap < nearestGap) { nearestGap = gap; nearest = row; }
        }
        start = nearest;

        ScrollView scroll = new ScrollView(a);
        scroll.addView(box);

        AlertDialog d = AppDialog.builder(a)
                .setTitle("Daily forecast time")
                .setView(scroll)
                .setCancelable(true)
                .create();
        holder[0] = d;
        AppDialog.showRounded(d, t);
        if (start != null) start.requestFocus();
    }
}
