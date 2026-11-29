package com.roslegacy.modmenu;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

public class FloatingMenuService extends Service {

    private WindowManager wm;
    private WindowManager.LayoutParams params, iconParams;
    private LinearLayout panel, body, header;
    private TextView count, floatingIcon;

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

        createFloatingIcon();
        createMenu();
        showMenu();
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private void createFloatingIcon() {
        floatingIcon = text("ROS", 15);
        floatingIcon.setGravity(Gravity.CENTER);
        floatingIcon.setTypeface(null, android.graphics.Typeface.BOLD);
        floatingIcon.setTextColor(Color.WHITE);
        floatingIcon.setBackground(background(DARK, PURPLE, 50));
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

        wm.addView(floatingIcon, iconParams);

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

        Button minus = smallButton("−");
        Button plus = smallButton("+");
        Button close = smallButton("×");

        header.addView(minus);
        header.addView(plus);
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
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(5), dp(3), dp(5), dp(3));

            TextView label = text(feature, 12);
            row.addView(label,
                new LinearLayout.LayoutParams(0, dp(42), 1));

            Switch toggle = new Switch(this);
            toggle.setButtonTintList(ColorStateList.valueOf(PURPLE));
            toggle.setThumbTintList(ColorStateList.valueOf(PURPLE));
            toggle.setTrackTintList(ColorStateList.valueOf(
                Color.rgb(91, 42, 120)));

            toggle.setOnCheckedChangeListener((button, checked) -> {
                active += checked ? 1 : -1;
                count.setText("Active Features count: " + active);
            });

            row.addView(toggle);
            body.addView(row);
        }

        scroll.addView(body);
        panel.addView(scroll,
            new LinearLayout.LayoutParams(-1, dp(330)));

        Button restore = smallButton("RESTORE ORIGINALS");
        restore.setTextColor(PURPLE);
        panel.addView(restore);

        restore.setOnClickListener(v -> {
            for (int i = 0; i < body.getChildCount(); i++) {
                LinearLayout row = (LinearLayout)body.getChildAt(i);
                Switch toggle = (Switch)row.getChildAt(1);
                toggle.setChecked(false);
            }
        });

        TextView developer = text("Dev: @Jack_Tempest", 11);
        developer.setTextColor(PURPLE);
        developer.setGravity(Gravity.CENTER);
        developer.setPadding(0, dp(10), 0, dp(3));
        panel.addView(developer);

        minus.setOnClickListener(v -> resize(-dp(25)));
        plus.setOnClickListener(v -> resize(dp(25)));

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

    private void showMenu() {
        if (panel != null && !menuVisible) {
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

    private void resize(int amount) {
        menuWidth = Math.max(dp(230),
            Math.min(dp(420), menuWidth + amount));

        params.width = menuWidth;

        if (menuVisible) {
            wm.updateViewLayout(panel, params);
        }
    }

    @Override
    public void onDestroy() {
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
