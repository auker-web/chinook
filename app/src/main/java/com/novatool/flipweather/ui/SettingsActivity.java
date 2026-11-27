package com.novatool.flipweather.ui;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.WeatherProvider;
import com.novatool.flipweather.data.WeatherProviders;
import com.novatool.flipweather.model.ThemeColors;

public class SettingsActivity extends BaseFlipActivity {
    private TextView helpRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        ((TextView) findViewById(R.id.title)).setText("Menu");
        ((TextView) findViewById(R.id.softKeys)).setText("OK selects  ·  CLR / Back exits");
        TabBar.bind(this, TabBar.Tab.NONE);
        render();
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

    private void render() {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();

        // Help first — auto-focused when Menu opens
        helpRow = row(body, "Help\nHow to use Chinook, alerts, and forecast sources", t);
        helpRow.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));
        helpRow.post(helpRow::requestFocus);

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
            render();
        });
        TextView cRow = row(body, (Prefs.celsius() ? "● " : "○ ") + "Celsius (°C)", t);
        cRow.setOnClickListener(v -> {
            Prefs.setCelsius(true);
            render();
        });

        addHeader(body, "Options", t);
        TextView severe = row(body,
                Prefs.severeAlertsEnabled()
                        ? "● Severe weather alerts on\nNWS watches and warnings"
                        : "○ Severe weather alerts off\nNWS watches and warnings", t);
        severe.setOnClickListener(v -> {
            Prefs.setSevereAlertsEnabled(!Prefs.severeAlertsEnabled());
            if (Prefs.alertsEnabled()) AlertNotifier.schedule(this);
            else AlertNotifier.cancel(this);
            render();
        });
        TextView aqi = row(body,
                Prefs.airQualityAlertsEnabled()
                        ? "● Air quality alerts on\nUnhealthy AQI and worse"
                        : "○ Air quality alerts off\nUnhealthy AQI and worse", t);
        aqi.setOnClickListener(v -> {
            Prefs.setAirQualityAlertsEnabled(!Prefs.airQualityAlertsEnabled());
            if (Prefs.alertsEnabled()) AlertNotifier.schedule(this);
            else AlertNotifier.cancel(this);
            render();
        });
        TextView alertsScreen = row(body, "Open Alerts\nWatches, warnings, and air quality", t);
        alertsScreen.setOnClickListener(v -> startActivity(new Intent(this, AlertsActivity.class)));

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

        addHeader(body, "About", t);
        String ver = versionName();
        TextView about = row(body, "About Chinook\nVersion " + ver, t);
        about.setOnClickListener(v -> OnboardingDialogs.showAbout(this));
        TextView terms = row(body, "Terms of Use", t);
        terms.setOnClickListener(v -> OnboardingDialogs.showTermsReadonly(this));
    }

    private String versionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "1.0.36";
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
