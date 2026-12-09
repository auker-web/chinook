package com.novatool.flipweather.ui;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.RefreshPlan;
import com.novatool.flipweather.data.StatusTemp;
import com.novatool.flipweather.data.WeatherProvider;
import com.novatool.flipweather.data.WeatherProviders;
import com.novatool.flipweather.model.ThemeColors;
import com.theonionsarewatching.yapchik.SoftkeyMode;
import com.theonionsarewatching.yapchik.Yapchik;

public class SettingsActivity extends BaseFlipActivity {
    private TextView helpRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Menu");
        ((TextView) findViewById(R.id.softKeys)).setText("OK selects  ·  CLR / Back exits");
        TabBar.bind(this, TabBar.Tab.NONE);
        render(-1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        MenuButton.bind(this);
    }

    @Override
    protected void onSoftLeft() {
        finish();
    }

    /** On Menu the left soft key closes Menu. */
    @Override
    protected String softLeftLabel() { return "Close"; }

    /** Rebuild after a selection and keep the highlight on the row that was just chosen. */
    private void render() {
        LinearLayout body = findViewById(R.id.body);
        View f = getCurrentFocus();
        render(f == null ? -1 : body.indexOfChild(f));
    }

    /** @param restoreIndex body child to re-focus, or -1 to focus Help (first open) */
    private void render(int restoreIndex) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();

        // Help first — focused when Menu opens
        helpRow = row(body, "Help\nHow to use Chinook, alerts, and forecast sources", t);
        helpRow.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));

        addHeader(body, "Forecast source", t);
        for (final WeatherProvider p : WeatherProviders.all()) {
            boolean on = p.id().equals(Prefs.providerId());
            TextView row = row(body, (on ? "● " : "○ ") + p.displayName() + "\n" + p.detail(), t);
            row.setOnClickListener(v -> {
                Prefs.setProviderId(p.id());
                render();
            });
        }

        addHeader(body, "Temperature units", t);
        TextView fRow = row(body, (Prefs.celsius() ? "○ " : "● ") + "Fahrenheit (°F)", t);
        fRow.setOnClickListener(v -> {
            Prefs.setCelsius(false);
            StatusTemp.repostFromCache(this);
            render();
        });
        TextView cRow = row(body, (Prefs.celsius() ? "● " : "○ ") + "Celsius (°C)", t);
        cRow.setOnClickListener(v -> {
            Prefs.setCelsius(true);
            StatusTemp.repostFromCache(this);
            render();
        });

        addHeader(body, "Severe weather alerts", t);
        TextView alertsOn = row(body,
                (Prefs.alertsEnabled() ? "● " : "○ ") + "On\nNWS watches/warnings and unhealthy air quality", t);
        alertsOn.setOnClickListener(v -> {
            Prefs.setAlertsEnabled(true);
            AlertNotifier.schedule(this);
            render();
        });
        TextView alertsOff = row(body,
                (Prefs.alertsEnabled() ? "○ " : "● ") + "Off\nNo alert notifications or Home banner", t);
        alertsOff.setOnClickListener(v -> {
            Prefs.setAlertsEnabled(false);
            AlertNotifier.cancel(this);
            render();
        });
        TextView alertsScreen = row(body, "Open Alerts\nWatches, warnings, and air quality", t);
        alertsScreen.setOnClickListener(v -> startActivity(new Intent(this, AlertsActivity.class)));

        // Status bar temperature: the number in the top bar (ongoing silent notification).
        addHeader(body, "Status bar temperature", t);
        boolean tempOn = Prefs.statusTempEnabled();
        TextView tempOnRow = row(body,
                (tempOn ? "● " : "○ ") + "On\nShows the temperature in the top bar", t);
        tempOnRow.setOnClickListener(v -> {
            Prefs.setStatusTempEnabled(true);
            StatusTemp.settingChanged(this);
            render();
        });
        TextView tempOffRow = row(body,
                (tempOn ? "○ " : "● ") + "Off\nNo temperature in the top bar", t);
        tempOffRow.setOnClickListener(v -> {
            Prefs.setStatusTempEnabled(false);
            StatusTemp.settingChanged(this);
            render();
        });
        TextView tempEvery = row(body, "Update every " + Prefs.statusTempIntervalMin()
                + " min\nOK changes it: 5, 20, 40 or 60 min", t);
        tempEvery.setOnClickListener(v -> {
            int next = RefreshPlan.nextInterval(Prefs.statusTempIntervalMin());
            Prefs.setStatusTempIntervalMin(next);
            if (Prefs.statusTempEnabled()) StatusTemp.settingChanged(this);
            render();
            if (next == 5) {
                AppDialog.showText(this, "Every 5 minutes",
                        "Checking every 5 minutes uses more battery and data. "
                        + "When the phone is idle, Android may delay checks, so updates can come "
                        + "less often than every 5 minutes.");
            }
        });

        addHeader(body, "Appearance", t);
        for (final ThemeColors th : ThemeColors.all()) {
            boolean on = th.id.equals(Prefs.themeId());
            TextView row = row(body, (on ? "● " : "○ ") + th.label, t);
            row.setOnClickListener(v -> {
                Prefs.setThemeId(th.id);
                ThemeApplier.apply(this);
                MenuButton.bind(this);
                TabBar.bind(this, TabBar.Tab.NONE);
                render();
            });
        }

        // Softkey bar (yapchik): labels the two soft keys at the bottom of every screen.
        addHeader(body, "Softkey bar", t);
        SoftkeyMode mode = Yapchik.INSTANCE.getMode();
        softkeyModeRow(body, t, mode, SoftkeyMode.AUTO, "Automatic\nShown on keypad phones");
        softkeyModeRow(body, t, mode, SoftkeyMode.ON, "On\nAlways show Menu / Back labels");
        softkeyModeRow(body, t, mode, SoftkeyMode.OFF, "Off\nNo bar; keys work the same");

        addHeader(body, "About", t);
        String ver = versionName();
        TextView about = row(body, "About Chinook\nVersion " + ver, t);
        about.setOnClickListener(v -> OnboardingDialogs.showAbout(this));
        TextView updates = row(body, "Check for updates", t);
        updates.setOnClickListener(v -> UpdateCheckDialog.show(this));
        TextView terms = row(body, "License & Terms", t);
        terms.setOnClickListener(v -> OnboardingDialogs.showTermsReadonly(this));

        boolean[] focusable = new boolean[body.getChildCount()];
        for (int i = 0; i < focusable.length; i++) focusable[i] = body.getChildAt(i).isFocusable();
        int idx = FocusRestore.pick(restoreIndex, focusable);
        final View target = idx >= 0 ? body.getChildAt(idx) : helpRow;
        target.post(() -> {
            target.requestFocus();
            FocusRows.ensureVisible(target);
        });
    }

    private void softkeyModeRow(LinearLayout body, ThemeColors t, SoftkeyMode current,
                                final SoftkeyMode value, String text) {
        TextView row = row(body, (current == value ? "● " : "○ ") + text, t);
        row.setOnClickListener(v -> {
            Yapchik.INSTANCE.setMode(value);
            SoftkeyBarStyle.apply(this);
            render();
        });
    }

    private String versionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "1.0.40";
        }
    }

    private void addHeader(LinearLayout body, String text, ThemeColors t) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(t.accent);
        tv.setTextSize(13);
        tv.setPadding(0, 16, 0, 6);
        body.addView(tv);
    }

    private TextView row(LinearLayout body, String text, ThemeColors t) {
        final float dens = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(t.text);
        tv.setTextSize(16);
        tv.setBackground(ThemeApplier.rowBackground(t, false, dens));
        tv.setFocusable(true);
        tv.setClickable(true);
        tv.setOnFocusChangeListener((v, hasFocus) ->
                v.setBackground(ThemeApplier.rowBackground(Prefs.getTheme(), hasFocus, dens)));
        int pad = (int) (10 * dens);
        tv.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 4;
        body.addView(tv, lp);
        return tv;
    }
}
