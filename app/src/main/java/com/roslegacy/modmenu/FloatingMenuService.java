package com.roslegacy.modmenu;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.PixelFormat;
import android.view.*;
import android.widget.*;
import android.content.*;
import java.util.*;

public class FloatingMenuService extends Service {

    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout panel, body, header;
    private TextView count;
    private int active = 0;
    private int menuWidth;
    private boolean minimized = false;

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

    @Override
    public void onCreate() {
        super.onCreate();

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        menuWidth = dp(300);
        createMenu();
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private void createMenu() {
        panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(10), dp(8), dp(10), dp(10));
        panel.setBackgroundColor(Color.rgb(19,26,36));

        header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(0);
        header.setPadding(dp(5), dp(5), dp(5), dp(5));
        header.setBackgroundColor(Color.rgb(35,48,61));

        TextView title = text("ROS LEGACY MOD MENU", 13);
        title.setTextColor(Color.rgb(181,255,99));
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1));

        Button minus = smallButton("−");
        Button plus = smallButton("+");
        Button close = smallButton("×");

        header.addView(minus);
        header.addView(plus);
        header.addView(close);

        panel.addView(header);

        count = text("Active Features count: 0", 13);
        count.setPadding(dp(5), dp(12), dp(5), dp(12));
        panel.addView(count);

        body = new LinearLayout(this);
        body.setOrientation(1);

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams =
            new LinearLayout.LayoutParams(-1, dp(330));

        for (String feature : features) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(3), dp(4), dp(3));

            TextView label = text(feature, 12);
            row.addView(label,
                new LinearLayout.LayoutParams(0, dp(39), 1));

            Switch toggle = new Switch(this);
            toggle.setOnCheckedChangeListener((button, checked) -> {
                active += checked ? 1 : -1;
                count.setText("Active Features count: " + active);
            });

            row.addView(toggle);
            body.addView(row);
        }

        scroll.addView(body);
        panel.addView(scroll, scrollParams);

        Button restore = smallButton("RESTORE ORIGINALS");
        panel.addView(restore);
        restore.setOnClickListener(v -> {
            for (int i = 0; i < body.getChildCount(); i++) {
                LinearLayout row =
                    (LinearLayout)body.getChildAt(i);
                Switch toggle = (Switch)row.getChildAt(1);
                toggle.setChecked(false);
            }
        });

        Button minimize = smallButton("MINIMIZE / EXPAND");
        panel.addView(minimize);

        minimize.setOnClickListener(v -> {
            minimized = !minimized;
            count.setVisibility(minimized ? View.GONE : View.VISIBLE);
            body.setVisibility(minimized ? View.GONE : View.VISIBLE);
            restore.setVisibility(minimized ? View.GONE : View.VISIBLE);
            minimize.setText(minimized ? "EXPAND MENU" : "MINIMIZE MENU");
        });

        minus.setOnClickListener(v -> resize(-dp(25)));
        plus.setOnClickListener(v -> resize(dp(25)));
        close.setOnClickListener(v -> stopSelf());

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
        params.x = dp(10);
        params.y = dp(100);

        wm.addView(panel, params);
    }

    private Button smallButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(10);
        b.setMinWidth(dp(35));
        b.setPadding(dp(4), 0, dp(4), 0);
        return b;
    }

    private void resize(int amount) {
        menuWidth = Math.max(dp(230),
            Math.min(dp(420), menuWidth + amount));
        params.width = menuWidth;
        wm.updateViewLayout(panel, params);
    }

    @Override
    public void onDestroy() {
        if (panel != null && panel.isAttachedToWindow()) {
            wm.removeView(panel);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
