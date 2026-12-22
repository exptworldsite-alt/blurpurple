package com.blurpurple.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {

    private RadioGroup blurModeGroup;
    private SeekBar darknessSeekBar;
    private TextView darknessValueText;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        blurModeGroup = findViewById(R.id.blur_mode_group);
        darknessSeekBar = findViewById(R.id.darkness_seekbar);
        darknessValueText = findViewById(R.id.darkness_value);

        prefs = getSharedPreferences("settings", MODE_PRIVATE);

        int savedMode = prefs.getInt("blur_mode", 0);
        switch (savedMode) {
            case 0:
                blurModeGroup.check(R.id.normal_mode);
                break;
            case 1:
                blurModeGroup.check(R.id.texture_mode);
                break;
            case 2:
                blurModeGroup.check(R.id.full_mode);
                break;
        }

        blurModeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            int mode = 0;
            if (checkedId == R.id.normal_mode) mode = 0;
            else if (checkedId == R.id.texture_mode) mode = 1;
            else if (checkedId == R.id.full_mode) mode = 2;
            prefs.edit().putInt("blur_mode", mode).apply();
            sendBroadcast(new Intent("com.blurpurple.SETTINGS_CHANGED"));
        });

        int savedDarkness = prefs.getInt("circle_darkness", 80);
        darknessSeekBar.setProgress(savedDarkness);
        darknessValueText.setText(savedDarkness + "%");

        darknessSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                darknessValueText.setText(progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                prefs.edit().putInt("circle_darkness", seekBar.getProgress()).apply();
                sendBroadcast(new Intent("com.blurpurple.SETTINGS_CHANGED"));
            }
        });
    }
}
