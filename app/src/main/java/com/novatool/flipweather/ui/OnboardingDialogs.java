package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.Geo;

/** First-run Terms → theme → alerts; plus coverage / location tips. */
public final class OnboardingDialogs {
    public interface Done { void onDone(); }

    private OnboardingDialogs() {}

    /** Runs Terms → Theme → Alerts as needed, then calls done. Safe every launch. */
    public static void runIfNeeded(Activity a, Done done) {
        if (a == null || a.isFinishing()) return;
        if (!Prefs.acceptedTerms()) {
            showTerms(a, () -> runIfNeeded(a, done));
            return;
        }
        if (!Prefs.chosenTheme()) {
            showTheme(a, () -> runIfNeeded(a, done));
            return;
        }
        if (!Prefs.askedAlertsOptIn()) {
            showAlertsOptIn(a, () -> runIfNeeded(a, done));
            return;
        }
        if (done != null) done.onDone();
    }

    public static void showTerms(Activity a, Done afterAccept) {
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (14 * dens);

        TextView tv = new TextView(a);
        tv.setText(LegalText.TERMS);
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setPadding(pad, pad, pad, pad);
        tv.setLineSpacing(0, 1.12f);

        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(t.bg);
        scroll.addView(tv);

        new AlertDialog.Builder(a)
                .setTitle(LegalText.TERMS_TITLE)
                .setView(scroll)
                .setCancelable(false)
                .setPositiveButton("Accept", (d, w) -> {
                    Prefs.setAcceptedTerms(true);
                    if (afterAccept != null) afterAccept.onDone();
                })
                .setNegativeButton("Exit", (d, w) -> a.finish())
                .show();
    }

    public static void showTheme(Activity a, Done afterPick) {
        ThemeColors current = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (12 * dens);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        box.setBackgroundColor(current.bg);

        TextView hint = new TextView(a);
        hint.setText("Choose a look for Chinook. You can change this later in Menu.");
        hint.setTextColor(current.dim);
        hint.setTextSize(14);
        hint.setPadding(0, 0, 0, pad);
        box.addView(hint);

        final RadioGroup group = new RadioGroup(a);
        group.setOrientation(RadioGroup.VERTICAL);
        ThemeColors[] all = ThemeColors.all();
        String selected = Prefs.themeId();
        for (int i = 0; i < all.length; i++) {
            ThemeColors th = all[i];
            RadioButton rb = new RadioButton(a);
            rb.setId(1000 + i);
            rb.setText(th.label);
            rb.setTextColor(current.text);
            rb.setTextSize(16);
            rb.setTag(th.id);
            rb.setPadding(pad / 2, pad / 2, pad / 2, pad / 2);
            group.addView(rb);
            if (th.id.equals(selected)) rb.setChecked(true);
        }
        if (group.getCheckedRadioButtonId() == -1 && group.getChildCount() > 0) {
            ((RadioButton) group.getChildAt(0)).setChecked(true);
        }
        box.addView(group);

        ScrollView scroll = new ScrollView(a);
        scroll.addView(box);

        new AlertDialog.Builder(a)
                .setTitle("Color theme")
                .setView(scroll)
                .setCancelable(false)
                .setPositiveButton("Continue", (d, w) -> {
                    int id = group.getCheckedRadioButtonId();
                    RadioButton rb = group.findViewById(id);
                    String themeId = rb != null && rb.getTag() != null
                            ? String.valueOf(rb.getTag()) : "navy";
                    Prefs.setThemeId(themeId);
                    ThemeApplier.apply(a);
                    if (afterPick != null) afterPick.onDone();
                })
                .show();
    }

    public static void showAlertsOptIn(Activity a, Done after) {
        new AlertDialog.Builder(a)
                .setTitle("Severe weather alerts")
                .setMessage("Would you like Chinook to notify you about watches, warnings, and unhealthy air quality for your place?\n\n"
                        + "You can change this anytime in Menu.")
                .setCancelable(false)
                .setPositiveButton("Yes, notify me", (d, w) -> {
                    Prefs.setAlertsEnabled(true);
                    Prefs.setAskedAlertsOptIn(true);
                    AlertNotifier.schedule(a);
                    if (after != null) after.onDone();
                })
                .setNegativeButton("Not now", (d, w) -> {
                    Prefs.setAlertsEnabled(false);
                    Prefs.setAskedAlertsOptIn(true);
                    AlertNotifier.cancel(a);
                    if (after != null) after.onDone();
                })
                .show();
    }

    /**
     * If NWS is selected and the place is outside likely U.S. coverage,
     * suggest switching to Open-Meteo (once per place).
     */
    public static void maybeNwsCoverageTip(Activity a, Place place, Done afterSwitch) {
        if (a == null || a.isFinishing() || place == null) return;
        if (!"nws".equals(Prefs.providerId())) return;
        if (Geo.likelyNwsCoverage(place)) return;
        String key = Geo.placeKey(place);
        if (key.equals(Prefs.nwsTipPlaceKey())) return;
        Prefs.setNwsTipPlaceKey(key);

        new AlertDialog.Builder(a)
                .setTitle("Forecast source")
                .setMessage("National Weather Service covers the United States only.\n\n"
                        + "Please choose Open-Meteo for this location.")
                .setCancelable(true)
                .setPositiveButton("Use Open-Meteo", (d, w) -> {
                    Prefs.setProviderId("open_meteo");
                    if (afterSwitch != null) afterSwitch.onDone();
                })
                .setNegativeButton("Keep NWS", null)
                .show();
    }

    /**
     * After repeated silent GPS failures, remind the user about High accuracy / battery / outdoors.
     * At most once per 24 hours until a fix succeeds.
     */
    public static void maybeLocateReminder(Activity a) {
        if (a == null || a.isFinishing()) return;
        int fails = Prefs.locateFailCount();
        if (fails < 2) return;
        long now = System.currentTimeMillis();
        if (now - Prefs.locateReminderAt() < 24L * 60 * 60 * 1000) return;
        Prefs.setLocateReminderAt(now);

        new AlertDialog.Builder(a)
                .setTitle("Having trouble finding you")
                .setMessage("Chinook could not get a GPS fix.\n\n"
                        + "For better results on your Flip phone:\n"
                        + "• Turn Location on in phone Settings\n"
                        + "• Choose High accuracy (GPS + Network)\n"
                        + "• Step outdoors for a clearer signal\n"
                        + "• Keep the phone charged — GPS uses more battery\n\n"
                        + "You can also set a ZIP or city on the Place tab.")
                .setPositiveButton("OK", null)
                .setNeutralButton("Open Place", (d, w) ->
                        a.startActivity(new android.content.Intent(a, LocationActivity.class)))
                .show();
    }

    public static void showAbout(Activity a) {
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (14 * dens);
        TextView tv = new TextView(a);
        tv.setText(LegalText.ABOUT + "\nVersion " + versionLine());
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setPadding(pad, pad, pad, pad);
        tv.setLineSpacing(0, 1.12f);
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(t.bg);
        scroll.addView(tv);
        new AlertDialog.Builder(a)
                .setTitle("About Chinook")
                .setView(scroll)
                .setPositiveButton("OK", null)
                .setNeutralButton("Terms", (d, w) -> showTermsReadonly(a))
                .show();
    }

    public static void showTermsReadonly(Activity a) {
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (14 * dens);
        TextView tv = new TextView(a);
        tv.setText(LegalText.TERMS);
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setPadding(pad, pad, pad, pad);
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(t.bg);
        scroll.addView(tv);
        new AlertDialog.Builder(a)
                .setTitle(LegalText.TERMS_TITLE)
                .setView(scroll)
                .setPositiveButton("OK", null)
                .show();
    }

    private static String versionLine() {
        return "1.0.26";
    }
}
