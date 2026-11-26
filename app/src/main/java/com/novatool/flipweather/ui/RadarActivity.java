package com.novatool.flipweather.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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

    private final Runnable playTick = new Runnable() {
        @Override public void run() {
            if (!playing || paths.isEmpty()) return;
            frame = (frame + 1) % paths.size();
            showFrame();
            // Prefetch the next couple of frames so play stays on the basemap
            int next = (frame + 1) % paths.size();
            int next2 = (frame + 2) % paths.size();
            map.prefetchFrame(host, paths.get(next));
            map.prefetchFrame(host, paths.get(next2));
            // Slightly slower cadence — tiles need time; hold-last avoids flash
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
        ThemeColors t = Prefs.getTheme();
        LinearLayout root = new LinearLayout(this);
        root.setId(com.novatool.flipweather.R.id.root);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bg);
        float dens = getResources().getDisplayMetrics().density;
        int p = Math.max(1, (int) (3 * dens));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setBackgroundColor(t.bar);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(p * 2, p, p, p);
        status = new TextView(this);
        status.setTextColor(t.text);
        status.setTextSize(13);
        status.setSingleLine(true);
        status.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(status);
        // Obvious exit for Flip users who don't know Clear — does not change pan/zoom keys.
        android.widget.Button exitBtn = new android.widget.Button(this);
        exitBtn.setText("Exit");
        exitBtn.setTextColor(0xFFFFFFFF);
        exitBtn.setTextSize(14);
        exitBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        exitBtn.setBackgroundColor(0xFF1E4A73);
        exitBtn.setMinWidth((int) (56 * dens));
        exitBtn.setPadding(p * 2, p, p * 2, p);
        exitBtn.setOnClickListener(v -> exitToHome());
        top.addView(exitBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView menuTip = HintStrip.tipBox(this, "Press #", "for Menu");
        top.addView(menuTip, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        android.widget.Button menuBtn = new android.widget.Button(this);
        menuBtn.setId(R.id.btnTitleMenu);
        menuBtn.setText("Menu");
        menuBtn.setTextColor(t.accent);
        menuBtn.setTextSize(13);
        menuBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        menuBtn.setBackgroundColor(0x00000000);
        menuBtn.setMinWidth((int) (56 * dens));
        menuBtn.setPadding(p * 2, p, p * 2, p);
        top.addView(menuBtn, new LinearLayout.LayoutParams(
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

        // High-contrast exit strip — older Flip users often miss Clear otherwise
        root.addView(HintStrip.bar(this, "Press Back or Clear to exit"));

        TextView soft = new TextView(this);
        soft.setId(R.id.softKeys);
        soft.setBackgroundColor(t.bar);
        soft.setTextColor(t.dim);
        soft.setTextSize(12);
        soft.setGravity(Gravity.CENTER);
        soft.setPadding(p, p * 2, p, p * 2);
        soft.setText("D-Pad pans  ·  1/3 zoom  ·  0 play");
        root.addView(soft, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LayoutInflater.from(this).inflate(R.layout.include_tabs, root, true);

        setContentView(root);
        TabBar.bind(this, TabBar.Tab.RADAR);
        Place place = Prefs.getPlace();
        if (place != null) map.setLocation(place.lat, place.lon);
        updateStatus();
        map.post(map::requestFocus);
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
                // Warm nearby frames for smooth play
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
        StringBuilder sb = new StringBuilder("Z").append(map.getZoom()).append(' ');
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

    @Override protected void onOk() { map.nudgeZoom(1); updateStatus(); }
    @Override protected void onSoftLeft() { startActivity(new Intent(this, SettingsActivity.class)); }
    @Override protected void onSoftRight() { exitToHome(); }
    @Override protected void onFlipBack() { exitToHome(); }

    /** Leave radar for Home — clearer than finish() back-stack for Flip users. */
    private void exitToHome() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
        finish();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int digit = Keys.digitOf(keyCode);
        if (digit == 1) { map.nudgeZoom(-1); updateStatus(); return true; }
        if (digit == 3) { map.nudgeZoom(1); updateStatus(); return true; }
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
        // D-Pad pans; Clear / Back / Exit → Home. Optional keypad pan: 2/8/4/6
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP || digit == 2) { map.pan(0, -1); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || digit == 8) { map.pan(0, 1); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || digit == 4) { map.pan(-1, 0); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || digit == 6) { map.pan(1, 0); return true; }
        return super.onKeyDown(keyCode, event);
    }

    /** No SectionNav on Radar — D-Pad is for pan; Exit / Clear leave. */
    @Override
    protected SectionNav.Section dpadSection() {
        return null;
    }
}
