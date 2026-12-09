package com.novatool.flipweather.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.text.method.TextKeyListener;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.DeviceLocation;
import com.novatool.flipweather.data.LocationLookup;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.Http;

import java.util.ArrayList;
import java.util.List;

/**
 * Place picker for Flip / E4830.
 * My Location uses {@link DeviceLocation} → {@code android.location.LocationManager} only
 * (GPS / NETWORK / PASSIVE). No Google Fused Location / Play Services.
 */
public class LocationActivity extends BaseFlipActivity {
    private static final int MODE_ZIP = 0;
    private static final int MODE_CITY = 1;
    private static final int REQ_LOC = 42;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private StarEditText input;
    private TextView status, modeLabel, modeNote, resultsLabel, recentLabel;
    private Button btnGo, btnMyLocation, btnModeToggle, btnModeZip, btnModeCity;
    private LinearLayout results, recent;
    private int mode = MODE_ZIP;
    private boolean busy;
    private int searchGen;
    private final List<Place> liveHits = new ArrayList<>();
    private int multitapDigit = -1;
    private int multitapIndex;
    private long multitapAt;
    private final StarPress starPress = new StarPress();

    private final Runnable searchTask = new Runnable() {
        @Override public void run() {
            if (mode == MODE_ZIP) {
                runZipLiveSearch();
                return;
            }
            final String q = input.getText().toString().trim();
            if (q.length() < 2) {
                clearResults("Type at least 2 letters.");
                return;
            }
            final int gen = ++searchGen;
            status.setText("Searching…");
            Http.IO.execute(() -> {
                try {
                    List<Place> hits = LocationLookup.searchCities(q, 6);
                    ui.post(() -> {
                        if (gen != searchGen || isFinishing() || mode != MODE_CITY) return;
                        showResults(hits);
                    });
                } catch (Exception e) {
                    ui.post(() -> {
                        if (gen != searchGen || isFinishing()) return;
                        clearResults("Search failed: " + Http.niceError(e));
                    });
                }
            });
        }
    };

    private void runZipLiveSearch() {
        final String q = input.getText().toString().replaceAll("\\D", "");
        if (q.length() < 5) {
            clearResults(q.length() == 0 ? "Type a 5-digit ZIP." : "Keep typing… (" + q.length() + "/5)");
            return;
        }
        final int gen = ++searchGen;
        status.setText("Looking up ZIP…");
        Http.IO.execute(() -> {
            try {
                Place place = LocationLookup.lookupZip(q);
                ui.post(() -> {
                    if (gen != searchGen || isFinishing() || mode != MODE_ZIP) return;
                    if (place == null) {
                        clearResults("ZIP not found.");
                        return;
                    }
                    List<Place> one = new ArrayList<>();
                    one.add(place);
                    showResults(one);
                    status.setText("Select the match below.");
                });
            } catch (Exception e) {
                ui.post(() -> {
                    if (gen != searchGen || isFinishing()) return;
                    clearResults("Lookup failed: " + Http.niceError(e));
                });
            }
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location);
        input = findViewById(R.id.input);
        installStarHooks();
        status = findViewById(R.id.status);
        modeLabel = findViewById(R.id.modeLabel);
        modeNote = findViewById(R.id.modeNote);
        resultsLabel = findViewById(R.id.resultsLabel);
        recentLabel = findViewById(R.id.recentLabel);
        btnGo = null; // removed — live search shows results as you type
        btnModeToggle = findViewById(R.id.btnModeToggle);
        btnModeZip = findViewById(R.id.btnModeZip);
        btnModeCity = findViewById(R.id.btnModeCity);
        btnMyLocation = findViewById(R.id.btnMyLocation);
        results = findViewById(R.id.results);
        recent = findViewById(R.id.recent);
        ((TextView) findViewById(R.id.title)).setText("Location");

        updateModeHeader();
        input.setShowSoftInputOnFocus(false);
        applyMode();
        Place existing = Prefs.getPlace();
        if (existing != null && existing.zipOrId.matches("\\d{5}")) {
            input.setText(existing.zipOrId);
            input.setSelection(input.getText().length());
        }
        // Switch never requires highlight — * / this button always toggle (left soft key opens Menu)
        if (btnModeToggle != null) {
            // Hint only: keep it out of D-pad focus, like the title-bar tip box.
            btnModeToggle.setFocusable(false);
            btnModeToggle.setFocusableInTouchMode(false);
            styleStarHint();
            btnModeToggle.setOnClickListener(v -> toggleMode());
        }
        if (btnModeZip != null) {
            btnModeZip.setFocusable(false);
            btnModeZip.setOnClickListener(v -> setMode(MODE_ZIP));
        }
        if (btnModeCity != null) {
            btnModeCity.setFocusable(false);
            btnModeCity.setOnClickListener(v -> setMode(MODE_CITY));
        }
        btnMyLocation.setOnClickListener(v -> startMyLocation());
        btnMyLocation.setFocusable(true);
        btnMyLocation.setFocusableInTouchMode(true);
        btnMyLocation.setClickable(true);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                ui.removeCallbacks(searchTask);
                // ZIP waits for 5 digits; city searches from 2 letters
                int delay = mode == MODE_ZIP ? 200 : 350;
                ui.postDelayed(searchTask, delay);
            }
        });
        fillRecent();
        TabBar.bind(this, TabBar.Tab.LOCATION);
        TextView soft = findViewById(R.id.softKeys);
        soft.setText("←→ tabs  ·  * switches ZIP/City  ·  type to search");
        // Default focus at top: Use my location
        btnMyLocation.post(btnMyLocation::requestFocus);
        // Belt-and-suspenders: EditText must not keep left/right for the caret.
        input.setOnKeyListener((v, keyCode, event) -> {
            if (StarEditText.isStar(event)) {
                starKey(event);
                return true;
            }
            if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) {
                return false;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                SectionNav.handleDpad(this, SectionNav.Section.LOCATION, keyCode);
            }
            return true;
        });
    }

    /** Same look as the title-bar tip box: black background, bold white text. Theme never recolors it. */
    private void styleStarHint() {
        if (btnModeToggle == null) return;
        btnModeToggle.setBackgroundColor(0xFF000000);
        btnModeToggle.setTextColor(0xFFFFFFFF);
        btnModeToggle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    }

    private void updateModeHeader() {
        if (modeLabel != null) {
            modeLabel.setText(mode == MODE_ZIP ? "Or search by ZIP" : "Or search by city");
        }
        if (modeNote != null) {
            modeNote.setText("Results appear as you type.");
        }
    }

    @Override
    protected void onThemeChanged() {
        refreshModeButtons();
        ThemeApplier.apply(this);
        MenuButton.bind(this);
        TabBar.bind(this, TabBar.Tab.LOCATION);
        fillRecent();
        if (!liveHits.isEmpty()) showResults(new ArrayList<>(liveHits));
    }

    @Override
    protected SectionNav.Section dpadSection() {
        return SectionNav.Section.LOCATION;
    }

    private static boolean isStarPress(KeyEvent event) {
        if (event == null) return false;
        int code = event.getKeyCode();
        if (Keys.isStar(code) || Keys.isStarEvent(event)) return true;
        int ch = event.getUnicodeChar();
        if (ch == '*' || ch == '×' || ch == 0x2217) return true;
        char label = event.getDisplayLabel();
        return label == '*' || label == '×';
    }

    private void toggleMode() {
        setMode(mode == MODE_ZIP ? MODE_CITY : MODE_ZIP);
    }

    /**
     * One physical "*" = one toggle, whichever path delivered it: Activity.dispatchKeyEvent, the
     * field's onKeyPreIme / key listener, a key the IME sends back, or "*" text from the IME.
     * The same press seen twice within 400 ms counts once.
     */
    /** @param kind StarPress.DOWN / UP / TEXT */
    private void starPressed(int kind, int repeatCount) {
        if (starPress.onEvent(kind, repeatCount, System.currentTimeMillis())) {
            toggleMode();
        }
        stripStarsFromInput();
    }

    private void starKey(KeyEvent event) {
        int a = event.getAction();
        if (a == KeyEvent.ACTION_DOWN) starPressed(StarPress.DOWN, event.getRepeatCount());
        else if (a == KeyEvent.ACTION_UP) starPressed(StarPress.UP, 0);
    }

    private final StarText.StarFilter starFilter = new StarText.StarFilter(() -> {
        // Filter runs inside the text change; toggle after it finishes.
        ui.post(() -> starPressed(StarPress.TEXT, 0));
    });

    private void stripStarsFromInput() {
        if (input == null) return;
        Editable ed = input.getText();
        if (ed == null) return;
        for (int i = ed.length() - 1; i >= 0; i--) {
            if (StarText.isStarChar(ed.charAt(i))) ed.delete(i, i + 1);
        }
    }

    private void installStarHooks() {
        input.setStarListener(new StarEditText.StarListener() {
            @Override
            public boolean onStarKey(KeyEvent event) {
                starKey(event);
                return true;
            }

            @Override
            public void onStarText() {
                ui.post(() -> starPressed(StarPress.TEXT, 0));
            }
        });
    }

    private void setMode(int newMode) {
        if (mode == newMode) {
            refreshModeButtons();
            status.setText(mode == MODE_ZIP ? "Already on ZIP." : "Already on City search.");
            return;
        }
        mode = newMode;
        if (mode == MODE_CITY) {
            // Clear pure ZIP digits so city multitap starts clean
            String t = input.getText().toString();
            if (t.matches("\\d{1,5}")) input.setText("");
        }
        applyMode();
        input.requestFocus();
    }

    private void startMyLocation() {
        if (!Prefs.seenLocationAccuracyTip()) {
            android.app.AlertDialog d = AppDialog.builder(this)
                    .setTitle("Enable High Accuracy")
                    .setMessage("For My Location to work on your Flip phone:\n\n"
                            + "1. Open your phone Settings\n"
                            + "2. Go to Location\n"
                            + "3. Turn Location on\n"
                            + "4. Choose High accuracy (GPS + Network)\n\n"
                            + "Then return here and try Use my location again.")
                    .setPositiveButton("OK", (di, w) -> {
                        Prefs.setSeenLocationAccuracyTip(true);
                        continueMyLocation();
                    })
                    .setCancelable(false)
                    .create();
            AppDialog.showRounded(d, Prefs.getTheme());
            return;
        }
        continueMyLocation();
    }

    private void continueMyLocation() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                }, REQ_LOC);
                status.setText("Allow location permission to continue.");
                return;
            }
        }
        requestLocationFix();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode != REQ_LOC) return;
        boolean ok = false;
        for (int g : grantResults) if (g == PackageManager.PERMISSION_GRANTED) ok = true;
        if (ok) continueMyLocation();
        else status.setText("Location permission denied. Enter a ZIP or city instead.");
    }

    /** Bumped on every press so answers to an older press are ignored. */
    private int fixGeneration;
    private boolean fixDelivered;

    /**
     * E4830 path: LocationManager only via {@link DeviceLocation}. EVERY press cancels whatever
     * was pending and starts a fresh request (nothing older than 2 minutes is used, and the
     * place name is looked up again for the new spot). There is no "already busy" guard that
     * could stay stuck for the whole app run.
     */
    private void requestLocationFix() {
        final int gen = ++fixGeneration;
        fixDelivered = false;
        busy = true;
        final Place before = Prefs.getPlace();
        final String keep = before != null && before.label.length() > 0
                ? "\nStill showing " + before.label + "." : "";
        status.setText("Finding location…");
        ui.postDelayed(() -> {
            if (gen == fixGeneration && busy && !isFinishing()) status.setText(
                    "Still looking. GPS can take up to a minute. A window or outdoors helps.");
        }, 12000);
        DeviceLocation.requestFix(this, new DeviceLocation.Callback() {
            @Override public void onFix(double lat, double lon) {
                if (gen != fixGeneration) return;
                fixDelivered = true;
                status.setText("Resolving place name…");
                // If the name lookup hangs on a weak signal, give up instead of waiting forever.
                ui.postDelayed(() -> {
                    if (gen == fixGeneration && busy && !isFinishing()) {
                        fixGeneration++;
                        busy = false;
                        status.setText("Place lookup timed out. Press Use my location again." + keep);
                    }
                }, 25000);
                Http.IO.execute(() -> {
                    Place place = LocationLookup.reverse(lat, lon);
                    ui.post(() -> {
                        if (isFinishing() || gen != fixGeneration) return;
                        if (place == null) {
                            busy = false;
                            status.setText("Got a fix but no place name. Try again or enter a ZIP." + keep);
                            return;
                        }
                        usePlace(place, true);
                    });
                });
            }
            @Override public void onRefined(double lat, double lon) {
                // A better GPS fix arrived after the quick network one: update the saved place.
                Http.IO.execute(() -> {
                    Place better = LocationLookup.reverse(lat, lon);
                    if (better == null) return;
                    ui.post(() -> {
                        Prefs.setPlace(better, true);
                        MainActivity.placeRefined();
                    });
                });
            }
            @Override public void onError(String message) {
                if (gen != fixGeneration) return;
                busy = false;
                status.setText(message + keep);
            }
        });
    }

    @Override
    protected void onPause() {
        // Leaving this screen without a result: stop listening so nothing lingers.
        // (after a fix was delivered we keep listening so GPS can still upgrade the place)
        if (isFinishing() && !fixDelivered) DeviceLocation.cancelPending();
        super.onPause();
    }

    private void applyMode() {
        ui.removeCallbacks(searchTask);
        liveHits.clear();
        results.removeAllViews();
        resultsLabel.setVisibility(View.GONE);
        multitapDigit = -1;
        if (mode == MODE_ZIP) {
            input.setHint("5-digit ZIP");
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
            input.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(5), starFilter });
            String t = input.getText().toString().replaceAll("\\D", "");
            if (t.length() > 5) t = t.substring(0, 5);
            input.setText(t);
            input.setSelection(input.getText().length());
            if (btnModeToggle != null) btnModeToggle.setText("Press * for City");
            status.setText("Type a 5-digit ZIP.");
            if (t.length() == 5) ui.postDelayed(searchTask, 100);
        } else {
            input.setHint("City name");
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setKeyListener(TextKeyListener.getInstance(false, TextKeyListener.Capitalize.WORDS));
            input.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(40), starFilter });
            input.setRawInputType(InputType.TYPE_CLASS_TEXT);
            if (btnModeToggle != null) btnModeToggle.setText("Press * for ZIP");
            status.setText("Type a city name.");
            if (input.getText().length() >= 2) ui.postDelayed(searchTask, 100);
        }
        refreshModeButtons();
        updateModeHeader();
        ThemeApplier.apply(this);
        styleStarHint();
        MenuButton.bind(this);
        TabBar.bind(this, TabBar.Tab.LOCATION);
    }

    private void refreshModeButtons() {
        ThemeColors t = Prefs.getTheme();
        if (btnModeZip != null) {
            boolean on = mode == MODE_ZIP;
            btnModeZip.setText("ZIP");
            btnModeZip.setBackgroundResource(on ? R.drawable.tab_pill_on : R.drawable.tab_pill_off);
            btnModeZip.setTextColor(on ? 0xFFFFFFFF : t.dim);
            btnModeZip.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        if (btnModeCity != null) {
            boolean on = mode == MODE_CITY;
            btnModeCity.setText("City");
            btnModeCity.setBackgroundResource(on ? R.drawable.tab_pill_on : R.drawable.tab_pill_off);
            btnModeCity.setTextColor(on ? 0xFFFFFFFF : t.dim);
            btnModeCity.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
    }

    private boolean handleCityMultitap(int digit, boolean down) {
        if (!down || mode != MODE_CITY || digit < 0) return false;
        if (!input.hasFocus()) input.requestFocus();
        long now = System.currentTimeMillis();
        String chars = Keys.MULTITAP[digit];
        Editable t = input.getText();
        if (digit == multitapDigit && now - multitapAt < 900 && t.length() > 0) {
            multitapIndex = (multitapIndex + 1) % chars.length();
            t.replace(t.length() - 1, t.length(), String.valueOf(chars.charAt(multitapIndex)));
        } else {
            multitapDigit = digit;
            multitapIndex = 0;
            if (t.length() >= 40) return true;
            t.append(chars.charAt(0));
        }
        multitapAt = now;
        input.setSelection(t.length());
        return true;
    }

    private void clearResults(String message) {
        liveHits.clear();
        results.removeAllViews();
        resultsLabel.setVisibility(View.GONE);
        status.setText(message == null ? "" : message);
    }

    private void showResults(List<Place> hits) {
        liveHits.clear();
        results.removeAllViews();
        if (hits == null || hits.isEmpty()) {
            resultsLabel.setVisibility(View.GONE);
            status.setText("No matches. Keep typing or check spelling.");
            return;
        }
        liveHits.addAll(hits);
        resultsLabel.setVisibility(View.VISIBLE);
        resultsLabel.setText("Matches — select one");
        ThemeColors theme = Prefs.getTheme();
        final float dens = getResources().getDisplayMetrics().density;
        int pad = (int) (10 * dens);
        for (final Place place : hits) {
            TextView row = new TextView(this);
            row.setText(place.label);
            row.setTextSize(18);
            row.setTextColor(theme.text);
            row.setBackground(ThemeApplier.rowBackground(theme, false, dens));
            row.setFocusable(true);
            row.setClickable(true);
            row.setOnFocusChangeListener((v, hasFocus) ->
                    v.setBackground(ThemeApplier.rowBackground(Prefs.getTheme(), hasFocus, dens)));
            row.setMinHeight((int) (48 * dens));
            row.setPadding(pad, pad, pad, pad);
            row.setOnClickListener(v -> usePlace(place));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = 4;
            results.addView(row, lp);
        }
        status.setText(hits.size() + " match" + (hits.size() == 1 ? "" : "es") + ". OK selects focused row.");
        ThemeApplier.apply(this);
    }

    private void fillRecent() {
        recent.removeAllViews();
        Button clearBtn = findViewById(R.id.btnClearRecent);
        String raw = Prefs.getRecentRaw();
        if (raw == null || raw.trim().length() == 0) {
            recentLabel.setVisibility(View.GONE);
            if (clearBtn != null) clearBtn.setVisibility(View.GONE);
            return;
        }
        recentLabel.setVisibility(View.VISIBLE);
        if (clearBtn != null) {
            clearBtn.setVisibility(View.VISIBLE);
            clearBtn.setFocusable(true);
            clearBtn.setFocusableInTouchMode(true);
            clearBtn.setOnClickListener(v -> {
                Prefs.clearRecent();
                fillRecent();
                status.setText("Recent locations cleared.");
            });
        }
        ThemeColors theme = Prefs.getTheme();
        final float dens = getResources().getDisplayMetrics().density;
        int pad = (int) (10 * dens);
        int added = 0;
        for (String line : raw.split("\n")) {
            if (line == null || line.trim().isEmpty()) continue;
            String[] parts = line.split("\\|", -1);
            if (parts.length < 4) continue;
            try {
                final Place place = new Place(parts[0], parts[1],
                        Double.parseDouble(parts[2].trim()), Double.parseDouble(parts[3].trim()));
                TextView row = new TextView(this);
                String title = place.label.length() > 0 ? place.label : place.zipOrId;
                String sub = place.zipOrId.matches("\\d{5}") ? place.zipOrId : "";
                row.setText(sub.length() > 0 ? (title + "\n" + sub) : title);
                row.setTextSize(18);
                row.setTextColor(theme.text);
                row.setBackground(ThemeApplier.rowBackground(theme, false, dens));
                row.setFocusable(true);
                row.setClickable(true);
                row.setOnFocusChangeListener((v, hasFocus) ->
                        v.setBackground(ThemeApplier.rowBackground(Prefs.getTheme(), hasFocus, dens)));
                row.setMinHeight((int) (48 * dens));
                row.setPadding(pad, pad, pad, pad);
                row.setOnClickListener(v -> usePlace(place));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = 4;
                recent.addView(row, lp);
                added++;
            } catch (Exception ignored) {}
        }
        if (added == 0) {
            recentLabel.setVisibility(View.GONE);
            if (clearBtn != null) clearBtn.setVisibility(View.GONE);
        }
    }

    private void usePlace(Place place) {
        usePlace(place, false);
    }

    private void usePlace(Place place, boolean fromGps) {
        busy = false;
        Prefs.setPlace(place, fromGps);
        // NWS coverage tip is shown on Home (MainActivity) so the dialog is not dismissed by finish().
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    /** OK with no focused row: pick the first live match (ZIP or city). */
    private void lookupZipOrFirst() {
        View focused = getCurrentFocus();
        if (focused != null && focused.getParent() == results) {
            focused.performClick();
            return;
        }
        if (!liveHits.isEmpty()) {
            usePlace(liveHits.get(0));
            return;
        }
        if (mode == MODE_ZIP) {
            status.setText("Type a 5-digit ZIP — matches appear below.");
        } else {
            status.setText("Keep typing until matches appear.");
        }
    }

    private void backspace() {
        Editable t = input.getText();
        if (t.length() > 0) {
            t.delete(t.length() - 1, t.length());
            input.setSelection(t.length());
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;

        // Side D-Pad switches tabs (Home / Place / Hourly / Hunt)
        if (down && (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            if (SectionNav.handleDpad(this, SectionNav.Section.LOCATION, code)) return true;
        }

        // * must flip both ways. In City (text) mode some Flip firmwares send
        // '*' as a character with a non-STAR keycode — catch all variants.
        if (isStarPress(event)) {
            // DOWN and UP both count; StarPress makes one physical press toggle once.
            starKey(event);
            return true;
        }
        int digit = Keys.digitOf(code);
        if (digit >= 0) {
            if (mode == MODE_CITY) {
                handleCityMultitap(digit, down);
                return true;
            }
            if (mode == MODE_ZIP) {
                // Always accept ZIP digits even if a button has focus
                if (down) {
                    if (!input.hasFocus()) input.requestFocus();
                    if (input.getText().length() < 5) input.append(String.valueOf(digit));
                    input.setSelection(input.getText().length());
                }
                return true;
            }
        } else {
            multitapDigit = -1;
        }
        if (Keys.isOk(code)) {
            View focused = getCurrentFocus();
            if (focused != null && focused.isClickable() && focused != input
                    && focused != btnModeZip && focused != btnModeCity) {
                if (down) focused.performClick();
                return true;
            }
            if (down) lookupZipOrFirst();
            return true;
        }
        if (Keys.isSoftRight(code)) {
            if (down) finish();
            return true;
        }
        if (Keys.isBack(code)) {
            if (input.hasFocus() && input.getText().length() > 0) {
                if (down && event.getRepeatCount() == 0) backspace();
                if (down && event.getRepeatCount() > 2) input.setText("");
                return true;
            }
            if (down) finish();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onOk() {
        View focused = getCurrentFocus();
        if (focused != null && focused.isClickable() && focused != input) {
            focused.performClick();
            return;
        }
        lookupZipOrFirst();
    }

    @Override protected void onSoftRight() { finish(); }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(searchTask);
        super.onDestroy();
    }
}
