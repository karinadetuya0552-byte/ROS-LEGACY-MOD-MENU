package com.roslegacy.modmenu;

import android.app.*;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.app.AppOpsManager;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class FloatingMenuService extends Service {

    private WindowManager wm;
    private WindowManager.LayoutParams params, iconParams;
    private LinearLayout panel, body, header;
    private TextView count;
    private ImageView floatingIcon;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Handler monitorHandler = new Handler(Looper.getMainLooper());

    private String selectedPackage = "";
    private boolean targetVisible = false;
    private boolean firstTargetEntry = true;

    private final Runnable foregroundMonitor = new Runnable() {
        @Override
        public void run() {
            updateTargetVisibility(isSelectedApplicationForeground());
            monitorHandler.postDelayed(this, 1000);
        }
    };

    private int active = 0;
    private int menuWidth;
    private boolean menuVisible = false;

    private final int PURPLE = Color.rgb(190, 70, 255);
    private final int DARK = Color.rgb(13, 10, 24);
    private final int PANEL = Color.rgb(25, 17, 42);

    private final String[] features = {
        "Speed Hack", "Wallhack / ESP", "Fly Hack",
        "Night Brightness", "No Fall Damage",
        "Silent Aim (Magic Bullet) 1000km",
        "Silent 360", "Aimbot", "Aimbot 360",
        "No Recoil", "Fast Shot",
        "Tele Kill (Hand - Compound Bow)",
        "Unli Ammo", "Clear Grass", "Clear Water",
        "Underground", "No Parachute"
    };

    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable background(int color, int stroke, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        bg.setStroke(dp(1), stroke);
        return bg;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        menuWidth = dp(310);

        selectedPackage = getSharedPreferences("MainActivity", MODE_PRIVATE)
            .getString("package", "");

        createFloatingIcon();
        createMenu();
        monitorHandler.post(foregroundMonitor);
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private void createFloatingIcon() {
        floatingIcon = new ImageView(this);
        floatingIcon.setImageResource(R.drawable.ic_launcher);
        floatingIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        floatingIcon.setBackground(background(DARK, PURPLE, 50));
        floatingIcon.setPadding(dp(3), dp(3), dp(3), dp(3));
        floatingIcon.setElevation(dp(12));

        iconParams = new WindowManager.LayoutParams(
            dp(58),
            dp(58),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );

        iconParams.gravity = Gravity.TOP | Gravity.START;
        iconParams.x = dp(12);
        iconParams.y = dp(220);


        floatingIcon.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = iconParams.x;
                        startY = iconParams.y;
                        touchX = event.getRawX();
                        touchY = event.getRawY();
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int)(event.getRawX() - touchX);
                        int dy = (int)(event.getRawY() - touchY);

                        if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) {
                            moved = true;
                        }

                        iconParams.x = startX + dx;
                        iconParams.y = startY + dy;
                        wm.updateViewLayout(floatingIcon, iconParams);
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            showMenu();
                        }
                        return true;
                }
                return true;
            }
        });
    }

    private void createMenu() {
        panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(10), dp(9), dp(10), dp(10));
        panel.setBackground(background(DARK, PURPLE, 16));
        panel.setElevation(dp(14));

        header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(0);
        header.setPadding(dp(7), dp(5), dp(5), dp(5));
        header.setBackground(background(PANEL, PURPLE, 10));

        TextView title = text("ROS LEGACY MOD MENU", 13);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(PURPLE);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(43), 1));

        Button close = smallButton("×");
        header.addView(close);
        panel.addView(header);

        count = text("Active Features count: 0", 13);
        count.setTextColor(PURPLE);
        count.setPadding(dp(5), dp(12), dp(5), dp(12));
        panel.addView(count);

        body = new LinearLayout(this);
        body.setOrientation(1);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);

        for (String feature : features) {
            LinearLayout featureBox = new LinearLayout(this);
            featureBox.setOrientation(1);
            featureBox.setPadding(dp(7), dp(7), dp(7), dp(7));
            featureBox.setBackground(background(PANEL, PURPLE, 9));

            LinearLayout topRow = new LinearLayout(this);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView label = text(feature, 12);
            label.setTypeface(null, android.graphics.Typeface.BOLD);
            topRow.addView(label,
                new LinearLayout.LayoutParams(0, dp(38), 1));

            Switch toggle = new Switch(this);
            toggle.setButtonTintList(ColorStateList.valueOf(PURPLE));
            toggle.setThumbTintList(ColorStateList.valueOf(PURPLE));
            toggle.setTrackTintList(ColorStateList.valueOf(
                Color.rgb(91, 42, 120)));

            topRow.addView(toggle);
            featureBox.addView(topRow);

            String fileName = featureFileName(feature);
            String assetPath = "feature_resources/" + fileName + ".json";

            TextView path = text("Asset path: app/src/main/assets/" +
                assetPath, 9);
            path.setTextColor(Color.LTGRAY);
            featureBox.addView(path);

            TextView status = text("Status: Waiting for selection", 10);
            status.setTextColor(PURPLE);
            featureBox.addView(status);

            ProgressBar progress = new ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
            progress.setMax(100);
            progress.setProgress(0);
            featureBox.addView(progress,
                new LinearLayout.LayoutParams(-1, dp(7)));

            toggle.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    active++;
                    count.setText("Active Features count: " + active);
                    loadFeatureResource(
                        assetPath, fileName, status, progress, toggle);
                } else {
                    active = Math.max(0, active - 1);
                    count.setText("Active Features count: " + active);
                    status.setText("Status: Disabled");
                    progress.setProgress(0);
                }
            });

            LinearLayout.LayoutParams featureParams =
                new LinearLayout.LayoutParams(-1, -2);
            featureParams.bottomMargin = dp(7);
            body.addView(featureBox, featureParams);
        }

        scroll.addView(body);
        panel.addView(scroll,
            new LinearLayout.LayoutParams(-1, dp(330)));

        Button restore = smallButton("RESTORE ORIGINALS");
        restore.setTextColor(PURPLE);
        panel.addView(restore);

        restore.setOnClickListener(v -> {
            for (int i = 0; i < body.getChildCount(); i++) {
                LinearLayout featureBox =
                    (LinearLayout)body.getChildAt(i);
                LinearLayout topRow =
                    (LinearLayout)featureBox.getChildAt(0);
                Switch toggle = (Switch)topRow.getChildAt(1);
                toggle.setChecked(false);
            }
        });

        TextView developer = text("Dev: @Jack_Tempest", 11);
        developer.setTextColor(PURPLE);
        developer.setGravity(Gravity.CENTER);
        developer.setPadding(0, dp(10), 0, dp(3));
        panel.addView(developer);


        // Close only the menu panel. The floating icon remains.
        close.setOnClickListener(v -> hideMenu());

        header.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = params.x;
                        startY = params.y;
                        touchX = event.getRawX();
                        touchY = event.getRawY();
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        params.x = startX +
                            (int)(event.getRawX() - touchX);
                        params.y = startY +
                            (int)(event.getRawY() - touchY);
                        wm.updateViewLayout(panel, params);
                        return true;
                }
                return false;
            }
        });

        params = new WindowManager.LayoutParams(
            menuWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(75);
        params.y = dp(100);
    }

    private Button smallButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(11);
        b.setTextColor(PURPLE);
        b.setAllCaps(false);
        b.setMinWidth(dp(36));
        b.setMinHeight(dp(38));
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setBackground(background(PANEL, PURPLE, 9));
        return b;
    }

    private String featureFileName(String feature) {
        return feature.toLowerCase()
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");
    }

    private void loadFeatureResource(
        String assetPath,
        String fileName,
        TextView status,
        ProgressBar progress,
        Switch toggle
    ) {
        status.setText("Status: Searching for resource...");
        progress.setProgress(0);

        new Thread(() -> {
            File outputDir = new File(getFilesDir(), "feature_resources");
            File outputFile = new File(outputDir, fileName + ".json");

            try {
                if (!outputDir.exists() && !outputDir.mkdirs()) {
                    throw new IOException("Could not create resource directory");
                }

                try (InputStream input = getAssets().open(assetPath);
                     FileOutputStream output = new FileOutputStream(outputFile)) {

                    mainHandler.post(() -> {
                        if (toggle.isChecked()) {
                            status.setText("Status: Resource found. Copying...");
                        }
                    });

                    int totalBytes = Math.max(1, input.available());
                    int copiedBytes = 0;
                    byte[] buffer = new byte[4096];
                    int length;

                    while ((length = input.read(buffer)) != -1) {
                        output.write(buffer, 0, length);
                        copiedBytes += length;
                        final int percent = Math.min(100,
                            copiedBytes * 100 / totalBytes);

                        mainHandler.post(() -> {
                            if (toggle.isChecked()) {
                                progress.setProgress(percent);
                            }
                        });
                    }

                    output.flush();
                }

                mainHandler.post(() -> {
                    if (toggle.isChecked()) {
                        progress.setProgress(100);
                        status.setText("Status: Copied to " +
                            outputFile.getAbsolutePath());
                    }
                });

            } catch (FileNotFoundException e) {
                mainHandler.post(() -> {
                    if (toggle.isChecked()) {
                        status.setText("Status: Resource file missing");
                        progress.setProgress(0);
                    }
                });

            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (toggle.isChecked()) {
                        status.setText("Status: Error - " + e.getMessage());
                        progress.setProgress(0);
                    }
                });
            }
        }).start();
    }

    private boolean hasUsageAccess() {
        try {
            AppOpsManager appOps =
                (AppOpsManager)getSystemService(APP_OPS_SERVICE);

            return appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                getPackageName()
            ) == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isSelectedApplicationForeground() {
        if (selectedPackage == null ||
            selectedPackage.isEmpty() ||
            !hasUsageAccess()) {
            return false;
        }

        try {
            UsageStatsManager usage =
                (UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);

            long now = System.currentTimeMillis();

            List<UsageStats> stats = usage.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                now - 15000,
                now
            );

            if (stats == null || stats.isEmpty()) return false;

            UsageStats latest = null;

            for (UsageStats item : stats) {
                if (latest == null ||
                    item.getLastTimeUsed() > latest.getLastTimeUsed()) {
                    latest = item;
                }
            }

            return latest != null
                && selectedPackage.equals(latest.getPackageName())
                && now - latest.getLastTimeUsed() < 10000;

        } catch (Exception e) {
            return false;
        }
    }

    private void updateTargetVisibility(boolean visible) {
        if (visible == targetVisible) return;

        targetVisible = visible;

        if (visible) {
            if (floatingIcon != null &&
                !floatingIcon.isAttachedToWindow()) {
                wm.addView(floatingIcon, iconParams);
            }

            if (firstTargetEntry) {
                firstTargetEntry = false;
                showMenu();
            }

        } else {
            hideMenu();

            if (floatingIcon != null &&
                floatingIcon.isAttachedToWindow()) {
                wm.removeView(floatingIcon);
            }
        }
    }

    private void showMenu() {
        if (targetVisible && panel != null && !menuVisible) {
            wm.addView(panel, params);
            menuVisible = true;
        }
    }

    private void hideMenu() {
        if (panel != null && menuVisible) {
            wm.removeView(panel);
            menuVisible = false;
        }
    }

    @Override
    public void onDestroy() {
        monitorHandler.removeCallbacks(foregroundMonitor);

        if (panel != null && menuVisible) {
            wm.removeView(panel);
            menuVisible = false;
        }

        if (floatingIcon != null && floatingIcon.isAttachedToWindow()) {
            wm.removeView(floatingIcon);
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
