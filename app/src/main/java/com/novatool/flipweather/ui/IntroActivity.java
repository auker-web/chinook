package com.novatool.flipweather.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;

public class IntroActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Prefs.seenIntro() && Prefs.getPlace() != null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        if (Prefs.seenIntro()) {
            startActivity(new Intent(this, LocationActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_intro);
        Button go = findViewById(R.id.btnGo);
        go.setOnClickListener(v -> continueOn());
    }

    private void continueOn() {
        Prefs.setSeenIntro(true);
        startActivity(new Intent(this, LocationActivity.class));
        finish();
    }

    @Override protected void onOk() { continueOn(); }
}
