package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/** First-run Terms + theme pickers (Flip-friendly AlertDialogs). */
public final class OnboardingDialogs {
    public interface Done { void onDone(); }

    private OnboardingDialogs() {}

    /** Runs Terms → Theme as needed, then calls done. Safe to call every launch. */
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
        try {
            return aPackageVersion();
        } catch (Exception e) {
            return "1.0.23";
        }
    }

    private static String aPackageVersion() {
        // Filled by Help/Settings callers that have a Context; fallback string is fine.
        return "1.0.23";
    }
}
