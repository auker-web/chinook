package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * The layout choice: Simple, Standard or Advanced, each with a one-line description.
 * D-pad up / down moves the highlight between the three rows. OK (center) picks the
 * highlighted row and closes the dialog at once: there is no separate confirm step.
 */
final class LayoutPicker {
    interface Chosen { void onChosen(LayoutMode mode); }

    private LayoutPicker() {}

    /**
     * @param preselect the layout whose row starts highlighted
     * @param cancelable true from Menu (Back closes it); false on first start
     */
    static void show(final Activity a, LayoutMode preselect, boolean cancelable, final Chosen chosen) {
        if (a == null || a.isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (12 * dens);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        TextView hint = new TextView(a);
        hint.setText("Move up / down, then press OK to choose. You can change this later in Menu.");
        hint.setTextColor(t.dim);
        hint.setTextSize(14);
        hint.setPadding(0, 0, 0, pad);
        box.addView(hint);

        final AlertDialog[] holder = new AlertDialog[1];
        LayoutMode[] all = LayoutMode.values();
        TextView start = null;
        for (LayoutMode m : all) {
            final LayoutMode mode = m;
            TextView row = new TextView(a);
            SpannableStringBuilder sb = new SpannableStringBuilder(m.label);
            sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            int s = sb.length();
            sb.append("\n").append(m.description);
            sb.setSpan(new RelativeSizeSpan(0.8f), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            row.setText(sb);
            row.setTextColor(t.text);
            row.setTextSize(16);
            row.setPadding(pad, pad, pad, pad);
            row.setBackground(ThemeApplier.rowBackground(t, false, dens));
            row.setFocusable(true);
            row.setClickable(true);
            row.setOnFocusChangeListener((v, has) ->
                    v.setBackground(ThemeApplier.rowBackground(Prefs.getTheme(), has, dens)));
            Runnable pick = () -> {
                if (holder[0] != null) holder[0].dismiss();
                if (chosen != null) chosen.onChosen(mode);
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
            if (m == preselect) start = row;
        }

        ScrollView scroll = new ScrollView(a);
        scroll.addView(box);

        AlertDialog d = AppDialog.builder(a)
                .setTitle("Layout")
                .setView(scroll)
                .setCancelable(cancelable)
                .create();
        holder[0] = d;
        AppDialog.showRounded(d, t);
        if (start != null) start.requestFocus();
    }
}
