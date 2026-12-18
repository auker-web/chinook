package com.novatool.flipweather.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.Http;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;

public class RadarActivity extends BaseFlipActivity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private RadarMapView map;
    private TextView status;
    private String host;
    private final ArrayList<String> paths = new ArrayList<>();
    private final ArrayList<Long> times = new ArrayList<>();
    private int frame = -1;
    private boolean playing;
    private String banner = "Loading radar…";
    private long loadedAt;
    private android.widget.Toast limitToast;

    private final Runnable playTick = new Runnable() {
        @Override public void run() {
            if (!playing || paths.isEmpty()) return;
            frame = (frame + 1) % paths.size();
            showFrame();
            int next = (frame + 1) % paths.size();
            int next2 = (frame + 2) % paths.size();
            map.prefetchFrame(host, paths.get(next));
            map.prefetchFrame(host, paths.get(next2));
            ui.postDelayed(this, frame == paths.size() - 1 ? 1400 : 850);
        }
    };

    private final Runnable reload = new Runnable() {
        @Override public void run() {
            banner = "Loading radar…";
            updateStatus();
            Http.IO.execute(() -> fetchRadar());
            ui.postDelayed(this, 600000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Prefs.getPlace() == null) {
            startActivity(new Intent(this, LocationActivity.class));
            finish();
            return;
        }
        ThemeColors t = Prefs.getTheme();
        LinearLayout root = new LinearLayout(this);
        root.setId(R.id.root);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bg);
        float dens = getResources().getDisplayMetrics().density;
        int p = Math.max(1, (int) (3 * dens));

        // Status + Press 2 (legend) + Press # (menu)
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setBackgroundColor(LayoutChrome.headerBar(t.accent));
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(p * 2, Math.max(1, (int) (3 * dens)), p, Math.max(1, (int) (3 * dens)));
        status = new TextView(this);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(16);
        status.setSingleLine(true);
        status.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(status);

        TextView legendTip = HintStrip.tipBox(this, "2 Legend", "");
        legendTip.setId(R.id.legendHint);
        legendTip.setTextSize(15);
        legendTip.setMinHeight(0);
        legendTip.setOnClickListener(v -> showLegendDialog());
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tipLp.rightMargin = (int) (6 * dens);
        top.addView(legendTip, tipLp);

        TextView menuTip = HintStrip.tipBox(this, "# Menu", "");
        menuTip.setId(R.id.menuHint);
        menuTip.setTextSize(15);
        menuTip.setMinHeight(0);
        menuTip.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        top.addView(menuTip, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(top, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        FrameLayout frameLayout = new FrameLayout(this);
        map = new RadarMapView(this);
        frameLayout.addView(map, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        TextView credit = new TextView(this);
        credit.setText("© OSM/Esri · RainViewer");
        credit.setTextSize(8);
        credit.setTextColor(0xFF000000);
        credit.setBackgroundColor(0xAAFFFFFF);
        credit.setPadding(p / 2, 0, p / 2, 0);
        frameLayout.addView(credit, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END));
        root.addView(frameLayout, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Compact exit strip — fades away after 3s so the map can use the space
        final TextView exitStrip = HintStrip.bar(this, "Press Back or Clear to exit");
        exitStrip.setTextSize(14);
        root.addView(exitStrip);

        LayoutInflater.from(this).inflate(R.layout.include_tabs, root, true);

        setContentView(root);
        TabBar.bind(this, TabBar.Tab.RADAR);
        MenuButton.bind(this);
        Place place = Prefs.getPlace();
        if (place != null) map.setLocation(place.lat, place.lon);
        updateStatus();
        map.post(map::requestFocus);

        ui.postDelayed(() -> fadeOutExitStrip(exitStrip), 3000);
        maybeShowRadarHelp();
    }

    private void fadeOutExitStrip(TextView strip) {
        if (isFinishing() || strip == null || strip.getVisibility() != View.VISIBLE) return;
        android.view.animation.AlphaAnimation out = new android.view.animation.AlphaAnimation(1f, 0f);
        out.setDuration(500);
        out.setFillAfter(true);
        out.setAnimationListener(new android.view.animation.Animation.AnimationListener() {
            @Override public void onAnimationStart(android.view.animation.Animation animation) {}
            @Override public void onAnimationRepeat(android.view.animation.Animation animation) {}
            @Override public void onAnimationEnd(android.view.animation.Animation animation) {
                strip.setVisibility(View.GONE);
                strip.clearAnimation();
            }
        });
        strip.startAnimation(out);
    }

    /** First open only: show legend + controls. Later opens use Press 2. */
    private void maybeShowRadarHelp() {
        if (Prefs.radarHelpShownCount() >= 1) return;
        Prefs.setRadarHelpShownCount(1);
        ui.post(this::showLegendDialog);
    }

    private void showLegendDialog() {
        if (isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = getResources().getDisplayMetrics().density;
        int pad = (int) (12 * dens);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        TextView controls = new TextView(this);
        controls.setText("Controls\n"
                + "D-Pad pans the map\n"
                + "1 / 3 zoom out / in (Z"
                + RadarZoom.MIN + "-Z" + RadarZoom.MAX + ")\n"
                + "OK also zooms in\n"
                + "0 play or pause loop\n"
                + "7 / 9 step frames\n"
                + "5 recenter on your place\n"
                + "2 opens this legend\n"
                + "Back or Clear returns to Current\n"
                + "# opens Menu");
        controls.setTextColor(t.text);
        controls.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        controls.setLineSpacing(0, 1.12f);
        controls.setPadding(0, 0, 0, pad);
        box.addView(controls);

        TextView legendTitle = new TextView(this);
        legendTitle.setText("Color legend (RainViewer)");
        legendTitle.setTextColor(t.accent);
        legendTitle.setTypeface(Typeface.DEFAULT_BOLD);
        legendTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        legendTitle.setPadding(0, 0, 0, pad / 2);
        box.addView(legendTitle);

        addSwatch(box, dens, 0xFF3399FF, "Light rain");
        addSwatch(box, dens, 0xFF00CC66, "Moderate rain");
        addSwatch(box, dens, 0xFFFFCC00, "Heavy rain");
        addSwatch(box, dens, 0xFFFF3300, "Intense / severe");
        addSwatch(box, dens, 0xFFB8E0FF, "Snow");
        addSwatch(box, dens, 0xFFC8B0FF, "Mix / sleet");

        TextView note = new TextView(this);
        note.setText("\nColors are approximate. Heavier precip reads warmer (yellow → red).");
        note.setTextColor(t.dim);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        box.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        AppDialog.showView(this, "Radar legend", scroll, "OK", null);
    }

    private void addSwatch(LinearLayout box, float dens, int color, String label) {
        ThemeColors t = Prefs.getTheme();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int gap = (int) (8 * dens);
        row.setPadding(0, gap / 2, 0, gap / 2);

        View swatch = new View(this);
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(6 * dens);
        swatch.setBackground(d);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                (int) (28 * dens), (int) (18 * dens));
        swLp.rightMargin = gap;
        row.addView(swatch, swLp);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        row.addView(tv);
        box.addView(row);
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.post(map::requestFocus);
        ui.post(reload);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ui.removeCallbacks(reload);
        playing = false;
        ui.removeCallbacks(playTick);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        map.shutdown();
    }

    private void fetchRadar() {
        try {
            JSONObject root = new JSONObject(Http.getString("https://api.rainviewer.com/public/weather-maps.json"));
            final String h = root.getString("host");
            JSONArray past = root.getJSONObject("radar").getJSONArray("past");
            final ArrayList<String> p = new ArrayList<>();
            final ArrayList<Long> tm = new ArrayList<>();
            for (int i = 0; i < past.length(); i++) {
                p.add(past.getJSONObject(i).getString("path"));
                tm.add(past.getJSONObject(i).getLong("time"));
            }
            ui.post(() -> {
                if (isFinishing() || p.isEmpty()) return;
                host = h;
                paths.clear();
                paths.addAll(p);
                times.clear();
                times.addAll(tm);
                loadedAt = System.currentTimeMillis();
                banner = null;
                frame = paths.size() - 1;
                showFrame();
                for (int i = Math.max(0, frame - 2); i < paths.size(); i++) {
                    map.prefetchFrame(host, paths.get(i));
                }
                map.requestFocus();
            });
        } catch (Exception e) {
            ui.post(() -> {
                banner = "Radar unavailable: " + Http.niceError(e) + " (5=retry)";
                updateStatus();
            });
        }
    }

    private void showFrame() {
        if (frame < 0 || frame >= paths.size()) return;
        map.setFrame(host, paths.get(frame));
        updateStatus();
    }

    private void updateStatus() {
        StringBuilder sb = new StringBuilder("Z").append(map.getZoom())
                .append(RadarZoom.statusTag(map.getZoom())).append(' ');
        if (banner != null) sb.append(banner);
        else if (frame >= 0 && frame < times.size()) {
            sb.append(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(times.get(frame) * 1000)));
            sb.append(" (").append(frame + 1).append('/').append(times.size()).append(')');
            if (playing) sb.append(" ▶");
        }
        status.setText(sb.toString());
    }

    private void stepFrame(int delta) {
        if (paths.isEmpty()) return;
        playing = false;
        ui.removeCallbacks(playTick);
        frame = (paths.size() + ((frame + delta) % paths.size())) % paths.size();
        showFrame();
    }

    @Override protected void onOk() { zoomBy(1); }

    /** Zoom in/out; at the limit nothing changes and a short message says why. */
    private void zoomBy(int delta) {
        String limit = RadarZoom.limitMessage(map.getZoom(), delta);
        if (limit != null) {
            if (limitToast != null) limitToast.cancel();
            limitToast = android.widget.Toast.makeText(this, limit, android.widget.Toast.LENGTH_SHORT);
            limitToast.show();
            return;
        }
        map.nudgeZoom(delta);
        updateStatus();
    }
    @Override protected void onSoftLeft() { startActivity(new Intent(this, SettingsActivity.class)); }
    @Override protected void onSoftRight() { exitToHome(); }
    @Override protected void onFlipBack() { exitToHome(); }

    private void exitToHome() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
        finish();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int digit = Keys.digitOf(keyCode);
        if (digit == 2) { showLegendDialog(); return true; }
        if (digit == 1) { zoomBy(-1); return true; }
        if (digit == 3) { zoomBy(1); return true; }
        if (digit == 5) {
            map.goHome();
            if (paths.isEmpty() || System.currentTimeMillis() - loadedAt > 60000) {
                banner = "Loading radar…";
                updateStatus();
                Http.IO.execute(this::fetchRadar);
            }
            return true;
        }
        if (digit == 0) {
            playing = !playing;
            ui.removeCallbacks(playTick);
            if (playing) ui.post(playTick);
            else updateStatus();
            return true;
        }
        if (digit == 7) { stepFrame(-1); return true; }
        if (digit == 9) { stepFrame(1); return true; }
        if (Keys.isPound(keyCode) || keyCode == KeyEvent.KEYCODE_MENU) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        // D-Pad pans; keypad 8/4/6 still pan (2 is legend)
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) { map.pan(0, -1); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || digit == 8) { map.pan(0, 1); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || digit == 4) { map.pan(-1, 0); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || digit == 6) { map.pan(1, 0); return true; }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return null;
    }

    @Override
    protected SectionNav.Section screenSection() {
        return SectionNav.Section.RADAR;
    }
}
