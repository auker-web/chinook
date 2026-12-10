package com.novatool.flipweather.ui;

import android.os.Bundle;
import android.widget.TextView;

import com.novatool.flipweather.R;

public class HelpActivity extends BaseFlipActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);
        ((TextView) findViewById(R.id.title)).setText("Help");
        ((TextView) findViewById(R.id.helpBody)).setText(HelpText.forLayout(com.novatool.flipweather.data.Prefs.layout()));
        TextView soft = findViewById(R.id.softKeys);
        if (soft != null) soft.setText("Back exits  ·  # Menu");
    }
}
