package com.novatool.flipweather.ui;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.DailyForecast;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * The Daily forecast notification's popup: a dialog-style window over whatever was on screen,
 * showing the day's forecast. It runs in its own task (own taskAffinity), so the main Chinook
 * app is not opened. ↑ ↓ scroll; OK or Back (or Clear) closes it.
 */
public class DailySummaryActivity extends Activity {
    private ScrollView scroll;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AdaptiveDensity.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.init(this);
        ThemeColors t = Prefs.getTheme();
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float dens = dm.density;
        int pad = (int) (12 * dens);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad / 2);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(t.bg);
        bg.setCornerRadius(14 * dens);
        bg.setStroke(Math.max(1, (int) dens), t.bar);
        box.setBackground(bg);

        String title = DailyForecast.summaryTitle(this);
        TextView head = new TextView(this);
        head.setText(title.length() > 0 ? "Daily forecast · " + title : "Daily forecast");
        head.setTextColor(t.accent);
        head.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        head.setTypeface(null, android.graphics.Typeface.BOLD);
        box.addView(head);

        String body = DailyForecast.summaryBody(this);
        TextView tv = new TextView(this);
        tv.setText(body.length() > 0 ? body : "No forecast saved yet. Open Chinook to load one.");
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setLineSpacing(0, 1.12f);
        tv.setPadding(0, pad / 2, 0, pad / 2);

        scroll = new ScrollView(this);
        scroll.addView(tv);
        scroll.setFocusable(true);
        scroll.setFocusableInTouchMode(false);
        box.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        Button ok = new Button(this);
        ok.setText("OK");
        ok.setTextColor(t.text);
        ok.setOnClickListener(v -> finish());
        buttons.addView(ok);
        box.addView(buttons);

        TextView hint = new TextView(this);
        hint.setText("↑↓ scroll  ·  OK or Back closes");
        hint.setTextColor(t.dim);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        hint.setGravity(Gravity.CENTER);
        box.addView(hint);

        setContentView(box);
        Window w = getWindow();
        if (w != null) {
            w.setLayout((int) (dm.widthPixels * 0.94f), (int) (dm.heightPixels * 0.88f));
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        scroll.requestFocus();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (Keys.isOk(keyCode) || Keys.isBack(keyCode) || Keys.isSoftRight(keyCode)
                || Keys.isSoftLeft(keyCode)) {
            if (event == null || event.getRepeatCount() == 0) finish();
            return true;
        }
        if (Keys.isPound(keyCode) || keyCode == KeyEvent.KEYCODE_MENU) return true;
        // ↑ ↓ scroll the summary.
        if (scroll != null && (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || keyCode == KeyEvent.KEYCODE_DPAD_UP)) {
            scroll.smoothScrollBy(0, (keyCode == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1)
                    * Math.max(24, scroll.getHeight() / 3));
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    @Override
    protected void onDestroy() {
        // Leave no trace in Recents; whatever was on screen before stays.
        if (isFinishing()) {
            try { finishAndRemoveTask(); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
