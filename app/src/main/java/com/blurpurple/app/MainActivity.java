package com.blurpurple.app;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private Button toggleButton;
    private Intent floatingServiceIntent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toggleButton = findViewById(R.id.toggle_button);

        if (!Settings.canDrawOverlays(this)) {
            toggleButton.setText("Turn ON");
        } else {
            toggleButton.setText("Turn OFF");
        }

        toggleButton.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                Toast.makeText(this, "Please grant 'Display over other apps' permission", Toast.LENGTH_LONG).show();
            } else {
                toggleService();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Settings.canDrawOverlays(this)) {
            boolean serviceRunning = isServiceRunning();
            toggleButton.setText(serviceRunning ? "Turn OFF" : "Turn ON");
        } else {
            toggleButton.setText("Turn ON");
        }
    }

    private void toggleService() {
        if (floatingServiceIntent == null) {
            floatingServiceIntent = new Intent(this, FloatingService.class);
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(floatingServiceIntent);
            } else {
                startService(floatingServiceIntent);
            }
            toggleButton.setText("Turn OFF");
        } else {
            stopService(floatingServiceIntent);
            floatingServiceIntent = null;
            toggleButton.setText("Turn ON");
        }
    }

    private boolean isServiceRunning() {
        return floatingServiceIntent != null;
    }

    public void openSettings(View view) {
        startActivity(new Intent(this, SettingsActivity.class));
    }
}
