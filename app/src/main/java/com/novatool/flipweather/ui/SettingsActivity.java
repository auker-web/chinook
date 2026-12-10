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
import com.novatool.flipweather.data.DailyForecast;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.util.DailyForecastText;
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

    /** On Menu the left soft key closes Menu. */
    /** Left soft key: Close on the top-level Menu, Back inside a submenu. */
    @Override
    protected String softLeftLabel() { return page == Page.TOP ? "Close" : "Back"; }

    /** Rebuild after a selection and keep the highlight on the row that was just chosen. */
    private void render() {
        LinearLayout body = findViewById(R.id.body);
        View f = getCurrentFocus();
        render(f == null ? -1 : body.indexOfChild(f));
    }

    private enum Page { TOP, DISPLAY, ALERTS, ABOUT }

    private Page page = Page.TOP;
    private int topIndex = -1;

    /** Back / Clear: from a submenu back to the top-level Menu, from the top-level Menu out. */
    @Override
    protected void onFlipBack() {
        if (page != Page.TOP) {
            page = Page.TOP;
            render(topIndex);
            return;
        }
        super.onFlipBack();
    }

    @Override
    protected void onSoftLeft() {
        if (page != Page.TOP) {
            page = Page.TOP;
            render(topIndex);
            return;
        }
        finish();
    }

    private void open(Page p, int fromIndex) {
        topIndex = fromIndex;
        page = p;
        render(-1);
    }

    private void title() {
        String t;
        switch (page) {
            case DISPLAY: t = "Display / Themes"; break;
            case ALERTS: t = "Alerts & status bar"; break;
            case ABOUT: t = "Updates & About"; break;
            default: t = "Menu"; break;
        }
        ((TextView) findViewById(R.id.title)).setText(t);
        ((TextView) findViewById(R.id.softKeys)).setText(page == Page.TOP
                ? "OK selects  ·  CLR / Back exits" : "OK selects  ·  CLR / Back returns to Menu");
    }

    private int indexOf(View v) {
        return ((LinearLayout) findViewById(R.id.body)).indexOfChild(v);
    }

    /** @param restoreIndex body child to re-focus, or -1 for the first row of the page */
    private void render(int restoreIndex) {
        title();
        if (page == Page.TOP) renderTop(restoreIndex);
        else if (page == Page.DISPLAY) renderDisplay(restoreIndex);
        else if (page == Page.ALERTS) renderAlerts(restoreIndex);
        else renderAbout(restoreIndex);
    }

    private void renderTop(int restoreIndex) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();

        // Short top-level Menu; every setting is inside one of the submenus, in every layout.
        Place place = Prefs.getPlace();
        TextView placeRow = row(body, "Place\n" + (place != null ? place.label : "No place set")
                + "\nOK changes your place", t);
        placeRow.setOnClickListener(v -> startActivity(new Intent(this, LocationActivity.class)));

        TextView display = row(body, "Display / Themes\nLayout: " + Prefs.layout().label
                + "  ·  Units, color theme, softkey bar", t);
        display.setOnClickListener(v -> open(Page.DISPLAY, indexOf(v)));

        final boolean alertsOn = Prefs.alertsEnabled();
        TextView alerts = row(body, "Alerts & status bar\nSevere weather alerts: " + (alertsOn ? "On" : "Off"), t);
        alerts.setOnClickListener(v -> open(Page.ALERTS, indexOf(v)));

        TextView about = row(body, "Updates & About\nVersion " + versionName(), t);
        about.setOnClickListener(v -> open(Page.ABOUT, indexOf(v)));

        helpRow = row(body, "Help\nHow to use Chinook", t);
        helpRow.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));

        focus(body, restoreIndex, placeRow);
    }

    private void renderDisplay(int restoreIndex) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();

        TextView layoutRow = row(body, "Layout: " + Prefs.layout().label + "\nOK to choose another layout", t);
        layoutRow.setOnClickListener(v -> LayoutPicker.show(this, Prefs.layout(), true, picked -> {
            Prefs.setLayout(picked);
            Prefs.setLayoutChosen(true);
            TabBar.bind(this, TabBar.Tab.NONE);
            render(0);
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

        final SoftkeyMode cur = Prefs.softkeyMode();
        SoftkeyMode[] modes = SoftkeyMode.values();
        final SoftkeyMode nextMode = modes[(cur.ordinal() + 1) % modes.length];
        TextView softRow = row(body, "Softkey bar: " + softkeyName(cur) + "\n" + softkeyHint(cur)
                + "\nOK changes to " + softkeyName(nextMode), t);
        softRow.setOnClickListener(v -> {
            Prefs.setSoftkeyMode(nextMode);
            syncSoftkeyBar();
            render();
        });

        final java.util.List<WeatherProvider> providers = new java.util.ArrayList<>();
        for (WeatherProvider p : WeatherProviders.all()) providers.add(p);
        int pi = 0;
        for (int i = 0; i < providers.size(); i++) if (providers.get(i).id().equals(Prefs.providerId())) pi = i;
        WeatherProvider curP = providers.get(pi);
        final WeatherProvider nextP = providers.get((pi + 1) % providers.size());
        TextView srcRow = row(body, "Forecast source: " + curP.displayName() + "\n" + curP.detail()
                + "\nOK changes to " + nextP.displayName(), t);
        srcRow.setOnClickListener(v -> {
            Prefs.setProviderId(nextP.id());
            render();
        });

        focus(body, restoreIndex, layoutRow);
    }

    private void renderAlerts(int restoreIndex) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();

        final boolean alertsOn = Prefs.alertsEnabled();
        TextView alertsRow = row(body, "Severe weather alerts: " + (alertsOn ? "On" : "Off")
                + "\n" + (alertsOn ? "OK turns them off" : "OK turns them on"), t);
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

        TextView alertsScreen = row(body, "Open Alerts\nWatches, warnings, and air quality", t);
        alertsScreen.setOnClickListener(v -> startActivity(new Intent(this, AlertsActivity.class)));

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

        final boolean dailyOn = Prefs.dailyForecastEnabled();
        TextView dailyRow = row(body, "Daily forecast: " + (dailyOn ? "On" : "Off")
                + "\n" + (dailyOn ? "OK turns it off" : "OK sends today's forecast each morning"), t);
        dailyRow.setOnClickListener(v -> {
            boolean on = !Prefs.dailyForecastEnabled();
            Prefs.setDailyForecastEnabled(on);
            if (on) DailyForecast.schedule(this);
            else DailyForecast.cancel(this);
            render();
        });
        TextView dailyTime = row(body, "Daily forecast time: "
                + DailyForecastText.timeLabel(Prefs.dailyForecastMinute()) + "\nOK to choose a time", t);
        dailyTime.setOnClickListener(v -> DailyTimePicker.show(this, Prefs.dailyForecastMinute(), minute -> {
            Prefs.setDailyForecastMinute(minute);
            DailyForecast.schedule(this);
            render();
        }));

        focus(body, restoreIndex, alertsRow);
    }

    private void renderAbout(int restoreIndex) {
        LinearLayout body = findViewById(R.id.body);
        body.removeAllViews();
        ThemeColors t = Prefs.getTheme();

        TextView about = row(body, "About Chinook\nVersion " + versionName(), t);
        about.setOnClickListener(v -> OnboardingDialogs.showAbout(this));
        TextView updates = row(body, "Check for updates", t);
        updates.setOnClickListener(v -> UpdateCheckDialog.show(this));
        TextView terms = row(body, "License & Terms", t);
        terms.setOnClickListener(v -> OnboardingDialogs.showTermsReadonly(this));

        focus(body, restoreIndex, about);
    }

    private void focus(LinearLayout body, int restoreIndex, View fallback) {
        boolean[] focusable = new boolean[body.getChildCount()];
        for (int i = 0; i < focusable.length; i++) focusable[i] = body.getChildAt(i).isFocusable();
        int idx = FocusRestore.pick(restoreIndex, focusable);
        final View target = idx >= 0 ? body.getChildAt(idx) : fallback;
        target.post(() -> {
            target.requestFocus();
            FocusRows.ensureVisible(target);
        });
    }

    static String softkeyName(SoftkeyMode m) {
        switch (m) {
            case ON: return "On";
            case OFF: return "Off";
            default: return "Automatic";
        }
    }

    private static String softkeyHint(SoftkeyMode m) {
        switch (m) {
            case ON: return "Always shows Menu / Back";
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
