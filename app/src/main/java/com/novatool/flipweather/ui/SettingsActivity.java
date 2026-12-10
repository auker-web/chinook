package com.novatool.flipweather.ui;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.BuildConfig;
import com.novatool.flipweather.R;
import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.RefreshPlan;
import com.novatool.flipweather.data.StatusTemp;
import com.novatool.flipweather.data.WeatherProvider;
import com.novatool.flipweather.data.WeatherProviders;
import com.novatool.flipweather.model.Place;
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
        final LayoutMode mode = Prefs.layout();

        // Menu has four groups: Place, Display, Alerts & status bar, Updates & About.
        // Simple shows the essentials; Standard adds Alerts / status bar items; Advanced adds
        // the expert items (forecast source, softkey bar).

        // Help first — focused when Menu opens
        helpRow = row(body, "Help\nHow to use Chinook", t);
        helpRow.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));

        addHeader(body, "Place", t);
        Place place = Prefs.getPlace();
        TextView placeRow = row(body, "Change place\n" + (place != null ? place.label : "No place set"), t);
        placeRow.setOnClickListener(v -> startActivity(new Intent(this, LocationActivity.class)));

        addHeader(body, "Display", t);
        // Keep this row at index LAYOUT_ROW: the focus returns here after the layout changes.
        TextView layoutRow = row(body, "Layout: " + mode.label + "\nOK chooses Simple, Standard or Advanced", t);
        layoutRow.setOnClickListener(v -> LayoutPicker.show(this, Prefs.layout(), true, "OK", picked -> {
            Prefs.setLayout(picked);
            Prefs.setLayoutChosen(true);
            TabBar.bind(this, TabBar.Tab.NONE);
            render(LAYOUT_ROW);
        }));

        boolean c = Prefs.celsius();
        TextView unitsRow = row(body, "Temperature units: " + (c ? "Celsius (°C)" : "Fahrenheit (°F)")
                + "\nOK switches to " + (c ? "Fahrenheit (°F)" : "Celsius (°C)"), t);
        unitsRow.setOnClickListener(v -> {
            Prefs.setCelsius(!Prefs.celsius());
            StatusTemp.repostFromCache(this);
            render();
        });

        ThemeColors[] themes = ThemeColors.all();
        int ti = 0;
        for (int i = 0; i < themes.length; i++) if (themes[i].id.equals(Prefs.themeId())) ti = i;
        final ThemeColors nextTheme = themes[(ti + 1) % themes.length];
        TextView themeRow = row(body, "Color theme: " + themes[ti].label + "\nOK changes to " + nextTheme.label, t);
        themeRow.setOnClickListener(v -> {
            Prefs.setThemeId(nextTheme.id);
            ThemeApplier.apply(this);
            MenuButton.bind(this);
            TabBar.bind(this, TabBar.Tab.NONE);
            render();
        });

        if (mode.atLeastStandard()) {
            // Labels the two soft keys at the bottom of every screen.
            final SoftkeyMode cur = Prefs.softkeyMode();
            SoftkeyMode[] modes = SoftkeyMode.values();
            final SoftkeyMode nextMode = modes[(cur.ordinal() + 1) % modes.length];
            TextView softRow = row(body, "Softkey bar: " + softkeyName(cur) + "\n" + softkeyHint(cur)
                    + "  ·  OK changes to " + softkeyName(nextMode), t);
            softRow.setOnClickListener(v -> {
                Prefs.setSoftkeyMode(nextMode);
                syncSoftkeyBar();
                render();
            });
        }

        if (mode.isAdvanced()) {
            addHeader(body, "Forecast source", t);
            final java.util.List<WeatherProvider> providers = new java.util.ArrayList<>();
            for (WeatherProvider p : WeatherProviders.all()) providers.add(p);
            int pi = 0;
            for (int i = 0; i < providers.size(); i++) if (providers.get(i).id().equals(Prefs.providerId())) pi = i;
            WeatherProvider curP = providers.get(pi);
            final WeatherProvider nextP = providers.get((pi + 1) % providers.size());
            TextView srcRow = row(body, curP.displayName() + "\n" + curP.detail()
                    + "\nOK changes to " + nextP.displayName(), t);
            srcRow.setOnClickListener(v -> {
                Prefs.setProviderId(nextP.id());
                render();
            });
        }

        addHeader(body, mode.atLeastStandard() ? "Alerts & status bar" : "Alerts", t);
        final boolean alertsOn = Prefs.alertsEnabled();
        TextView alertsRow = row(body, "Severe weather alerts: " + (alertsOn ? "On" : "Off")
                + "\n" + (alertsOn ? "OK turns them off" : "OK turns them on: NWS watches, warnings and air quality"), t);
        alertsRow.setOnClickListener(v -> {
            if (Prefs.alertsEnabled()) {
                Prefs.setAlertsEnabled(false);
                AlertNotifier.cancel(this);
            } else {
                Prefs.setAlertsEnabled(true);
                AlertNotifier.schedule(this);
            }
            render();
        });

        if (mode.atLeastStandard()) {
            TextView alertsScreen = row(body, "Open Alerts\nWatches, warnings, and air quality", t);
            alertsScreen.setOnClickListener(v -> startActivity(new Intent(this, AlertsActivity.class)));

            // Status bar temperature: the number in the top bar (ongoing silent notification).
            final boolean tempOn = Prefs.statusTempEnabled();
            TextView tempRow = row(body, "Status bar temperature: " + (tempOn ? "On" : "Off")
                    + "\n" + (tempOn ? "OK turns it off" : "OK shows the temperature in the top bar"), t);
            tempRow.setOnClickListener(v -> {
                Prefs.setStatusTempEnabled(!Prefs.statusTempEnabled());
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
        }

        addHeader(body, "Updates & About", t);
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

    /** Body child index of the Layout row (Help, Place header, Change place, Display header, Layout). */
    private static final int LAYOUT_ROW = 4;

    static String softkeyName(SoftkeyMode m) {
        switch (m) {
            case ON: return "On";
            case OFF: return "Off";
            default: return "Automatic";
        }
    }

    private static String softkeyHint(SoftkeyMode m) {
        switch (m) {
            case ON: return "Always shows Menu / Back labels";
            case OFF: return "No bar; keys work the same";
            default: return "Shown on keypad phones";
        }
    }

    private String versionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return BuildConfig.VERSION_NAME;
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
