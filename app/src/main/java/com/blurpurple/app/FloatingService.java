package com.blurpurple.app;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class FloatingService extends Service {

    private WindowManager windowManager;
    private View floatingView;
    private View blurView;
    private WindowManager.LayoutParams floatingParams;
    private WindowManager.LayoutParams blurParams;
    private SharedPreferences prefs;

    private int circleDarkness = 80;
    private int blurMode = 0;

    private int lastX = 100;
    private int lastY = 300;
    private boolean isDragging = false;

    private final BroadcastReceiver settingsReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            applySettings();
        }
    };

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        circleDarkness = prefs.getInt("circle_darkness", 80);
        blurMode = prefs.getInt("blur_mode", 0);

        applySettings();

        IntentFilter filter = new IntentFilter("com.blurpurple.SETTINGS_CHANGED");
        registerReceiver(settingsReceiver, filter);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                    "blur_channel", "Blur Purple",
                    android.app.NotificationManager.IMPORTANCE_LOW);
            android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        android.app.Notification notification = new NotificationCompat.Builder(this, "blur_channel")
                .setContentTitle("Blur Purple")
                .setContentText("Floating circle active")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .build();
        startForeground(1001, notification);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(settingsReceiver);
        } catch (Exception ignored) {
        }
        removeBlurOverlay();
        removeFloatingView();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    private void applySettings() {
        circleDarkness = prefs.getInt("circle_darkness", 80);
        blurMode = prefs.getInt("blur_mode", 0);

        boolean blurActive = blurView != null;

        removeBlurOverlay();
        removeFloatingView();

        if (blurActive) {
            createBlurOverlay();
        }
        createFloatingView();
    }

    private void createFloatingView() {
        if (floatingView != null) return;

        windowManager = getSystemService(WindowManager.class);
        floatingView = LayoutInflater.from(this).inflate(R.layout.view_floating_circle, null);
        ImageView circle = floatingView.findViewById(R.id.floating_circle);

        float alpha = circleDarkness / 100f;
        circle.setAlpha(Math.max(0.1f, Math.min(1.0f, alpha)));

        floatingParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT);

        floatingParams.gravity = Gravity.TOP | Gravity.LEFT;
        floatingParams.x = lastX;
        floatingParams.y = lastY;

        floatingView.setOnTouchListener(new View.OnTouchListener() {
            private float initialTouchX, initialTouchY;
            private long touchStartTime;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        touchStartTime = System.currentTimeMillis();
                        isDragging = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - initialTouchX;
                        float dy = event.getRawY() - initialTouchY;
                        if (Math.abs(dx) > 5 || Math.abs(dy) > 5) {
                            isDragging = true;
                            lastX = (int) (floatingParams.x + dx);
                            lastY = (int) (floatingParams.y + dy);
                            floatingParams.x = lastX;
                            floatingParams.y = lastY;
                            windowManager.updateViewLayout(floatingView, floatingParams);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        long touchDuration = System.currentTimeMillis() - touchStartTime;
                        float dX = Math.abs(event.getRawX() - initialTouchX);
                        float dY = Math.abs(event.getRawY() - initialTouchY);
                        if (!isDragging && touchDuration < 300 && dX < 10 && dY < 10) {
                            toggleBlur();
                        }
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(floatingView, floatingParams);
    }

    private void removeFloatingView() {
        if (floatingView != null && windowManager != null) {
            try {
                windowManager.removeView(floatingView);
            } catch (Exception ignored) {
            }
            floatingView = null;
        }
    }

    private void createBlurOverlay() {
        if (blurView != null) return;

        windowManager = getSystemService(WindowManager.class);
        blurView = new FrameLayout(this);

        int bgRes;
        if (blurMode == 1) {
            bgRes = R.drawable.blur_texture;
        } else if (blurMode == 2) {
            bgRes = R.drawable.blur_full;
        } else {
            bgRes = R.drawable.blur_normal;
        }
        blurView.setBackgroundResource(bgRes);

        blurParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);

        blurParams.gravity = Gravity.TOP | Gravity.LEFT;

        windowManager.addView(blurView, blurParams);
    }

    private void removeBlurOverlay() {
        if (blurView != null && windowManager != null) {
            try {
                windowManager.removeView(blurView);
            } catch (Exception ignored) {
            }
            blurView = null;
        }
    }

    private void toggleBlur() {
        if (blurView != null) {
            removeBlurOverlay();
        } else {
            createBlurOverlay();
        }
    }
}
