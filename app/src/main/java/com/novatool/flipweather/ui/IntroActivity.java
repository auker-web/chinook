package com.novatool.flipweather.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * Launcher / onboarding gate.
 * Welcome (first run) → Terms → Theme → Main or Place.
 */
public class IntroActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Returning users: skip splash art, still enforce Terms/Theme once.
        if (Prefs.seenIntro()) {
            OnboardingDialogs.runIfNeeded(this, this::goNext);
            return;
        }
        setContentView(R.layout.activity_intro);
        ThemeColors t = Prefs.getTheme();
        TextView brand = findViewById(R.id.introTitle);
        if (brand != null) brand.setTextColor(t.text);
        TextView sub = findViewById(R.id.introSub);
        if (sub != null) sub.setTextColor(t.dim);
        Button go = findViewById(R.id.btnGo);
        go.setOnClickListener(v -> beginOnboarding());
        go.requestFocus();
    }

    private void beginOnboarding() {
        Prefs.setSeenIntro(true);
        OnboardingDialogs.runIfNeeded(this, this::goNext);
    }

    private void goNext() {
        if (isFinishing()) return;
        if (Prefs.getPlace() == null) {
            startActivity(new Intent(this, LocationActivity.class));
        } else {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    /** Launch gate (splash / first-run dialogs): no softkey bar here; keys behave as before. */
    @Override
    public void onCreateSoftkeys(com.theonionsarewatching.yapchik.SoftkeyConfig softkeys) {
        softkeys.setScreenMode(com.theonionsarewatching.yapchik.SoftkeyMode.OFF);
    }

    @Override protected void onOk() {
        if (!Prefs.seenIntro()) beginOnboarding();
    }
}
