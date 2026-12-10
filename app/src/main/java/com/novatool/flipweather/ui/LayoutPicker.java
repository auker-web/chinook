package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * The layout choice: Simple, Standard or Advanced, each with a one-line description.
 * D-pad: up / down moves between the three (the one with focus is the one chosen),
 * the right soft key (or the button) confirms.
 */
final class LayoutPicker {
    interface Chosen { void onChosen(LayoutMode mode); }

    private LayoutPicker() {}

    /**
     * @param preselect the layout that starts chosen and focused
     * @param cancelable true from Menu (Back closes it); false on first start
     */
    static void show(final Activity a, LayoutMode preselect, boolean cancelable, String positive,
                     final Chosen chosen) {
        if (a == null || a.isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (12 * dens);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        TextView hint = new TextView(a);
        hint.setText("Choose how much Chinook shows. You can change this later in Menu.");
        hint.setTextColor(t.dim);
        hint.setTextSize(14);
        hint.setPadding(0, 0, 0, pad);
        box.addView(hint);

        final RadioGroup group = new RadioGroup(a);
        group.setOrientation(RadioGroup.VERTICAL);
        LayoutMode[] all = LayoutMode.values();
        for (int i = 0; i < all.length; i++) {
            LayoutMode m = all[i];
            RadioButton rb = new RadioButton(a);
            rb.setId(2000 + i);
            rb.setTag(m.id);
            SpannableStringBuilder sb = new SpannableStringBuilder(m.label);
            sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            int start = sb.length();
            sb.append("\n").append(m.description);
            sb.setSpan(new RelativeSizeSpan(0.8f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            rb.setText(sb);
            rb.setTextColor(t.text);
            rb.setTextSize(16);
            rb.setPadding(pad / 2, pad / 2, pad / 2, pad / 2);
            rb.setBackground(ThemeApplier.roundRect(t.bar, 10 * dens));
            // The row in focus is the row chosen, so Continue always applies what you see.
            rb.setOnFocusChangeListener((v, has) -> { if (has) ((RadioButton) v).setChecked(true); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = pad / 2;
            group.addView(rb, lp);
            if (m == preselect) rb.setChecked(true);
        }
        box.addView(group);

        ScrollView scroll = new ScrollView(a);
        scroll.addView(box);

        AlertDialog d = AppDialog.builder(a)
                .setTitle("Layout")
                .setView(scroll)
                .setCancelable(cancelable)
                .setPositiveButton(positive, (di, w) -> {
                    RadioButton rb = group.findViewById(group.getCheckedRadioButtonId());
                    LayoutMode m = rb == null ? preselect
                            : LayoutMode.fromPref(String.valueOf(rb.getTag()), preselect);
                    if (chosen != null) chosen.onChosen(m);
                })
                .create();
        AppDialog.showRounded(d, t);
        RadioButton start = group.findViewById(group.getCheckedRadioButtonId());
        if (start != null) start.requestFocus();
    }
}
