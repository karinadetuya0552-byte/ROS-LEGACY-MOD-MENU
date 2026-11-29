package com.roslegacy.modmenu;

import android.app.*;
import android.app.AppOpsManager;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import android.content.pm.ResolveInfo;
import java.util.*;

public class MainActivity extends Activity {

    private String selectedPackage = "";
    private String selectedName = "";
    private TextView status;

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        selectedPackage = getPreferences(0)
            .getString("package", "");
        selectedName = getPreferences(0)
            .getString("name", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(20), dp(30), dp(20), dp(20));
        root.setBackgroundColor(Color.rgb(12,16,23));

        TextView title = new TextView(this);
        title.setText("ROS LEGACY MOD MENU");
        title.setTextSize(23);
        title.setTextColor(Color.rgb(181,255,99));
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("APPLICATION CONNECTOR");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(25));
        root.addView(subtitle);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(15);
        status.setPadding(0, dp(15), 0, dp(20));
        root.addView(status);
        updateStatus();

        Button select = makeButton("SELECT APPLICATION");
        root.addView(select);
        select.setOnClickListener(v -> showApplications());

        Button connect = makeButton("CONNECT SELECTED APPLICATION");
        root.addView(connect);
        connect.setOnClickListener(v -> connectApplication());

        Button launch = makeButton("LAUNCH CHOSEN APPLICATION");
        root.addView(launch);
        launch.setOnClickListener(v -> launchApplication());

        Button clear = makeButton("DISCONNECT");
        root.addView(clear);
        clear.setOnClickListener(v -> {
            selectedPackage = "";
            selectedName = "";
            getPreferences(0).edit().clear().apply();
            updateStatus();
        });

        setContentView(root);
    }

    private Button makeButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.BLACK);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(181,255,99)
            )
        );
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, dp(55));
        lp.bottomMargin = dp(12);
        b.setLayoutParams(lp);
        return b;
    }

    private void updateStatus() {
        if (status == null) return;

        status.setText(selectedPackage.isEmpty()
            ? "No application selected"
            : "Selected: " + selectedName
              + "\nPackage: " + selectedPackage);
    }

    private void showApplications() {
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> apps =
            getPackageManager().queryIntentActivities(query, 0);

        Collections.sort(apps, (a,b) ->
            a.loadLabel(getPackageManager()).toString()
            .compareToIgnoreCase(
                b.loadLabel(getPackageManager()).toString()
            )
        );

        ArrayList<String> names = new ArrayList<>();
        ArrayList<String> packages = new ArrayList<>();

        for (ResolveInfo app : apps) {
            String pkg = app.activityInfo.packageName;

            if (pkg.equals(getPackageName())) continue;
            if (packages.contains(pkg)) continue;

            packages.add(pkg);
            names.add(app.loadLabel(getPackageManager()).toString());
        }

        String[] choices = names.toArray(new String[0]);

        new AlertDialog.Builder(this)
            .setTitle("SELECT APPLICATION")
            .setItems(choices, (dialog, which) -> {
                selectedName = names.get(which);
                selectedPackage = packages.get(which);
                updateStatus();
                Toast.makeText(this,
                    "Selected " + selectedName,
                    Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("CANCEL", null)
            .show();
    }

    private void connectApplication() {
        if (selectedPackage.isEmpty()) {
            showApplications();
            return;
        }

        getPreferences(0).edit()
            .putString("package", selectedPackage)
            .putString("name", selectedName)
            .apply();

        Toast.makeText(this,
            "Application selected: " + selectedName,
            Toast.LENGTH_SHORT).show();
    }

    private void launchApplication() {
        if (selectedPackage.isEmpty()) {
            showApplications();
            return;
        }

        getPreferences(0).edit()
            .putString("package", selectedPackage)
            .putString("name", selectedName)
            .apply();

        Intent launch = getPackageManager()
            .getLaunchIntentForPackage(selectedPackage);

        if (launch == null) {
            Toast.makeText(this,
                "Application launch activity unavailable",
                Toast.LENGTH_LONG).show();
            return;
        }

        if (!hasUsageAccess()) {
            Toast.makeText(this,
                "Allow Usage Access for selected-app visibility",
                Toast.LENGTH_LONG).show();

            startActivityForResult(
                new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), 101);
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(permission, 100);
            return;
        }

        openGame(launch);
    }

    private boolean hasUsageAccess() {
        AppOpsManager appOps =
            (AppOpsManager)getSystemService(APP_OPS_SERVICE);

        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            getPackageName()
        ) == AppOpsManager.MODE_ALLOWED;
    }

    private void openGame(Intent launch) {
        startService(new Intent(this, FloatingMenuService.class));
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
    }

    @Override
    protected void onActivityResult(int requestCode,
            int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 101) {
            if (hasUsageAccess()) {
                launchApplication();
            } else {
                Toast.makeText(this,
                    "Usage Access is required",
                    Toast.LENGTH_LONG).show();
            }

        } else if (requestCode == 100) {
            if (Settings.canDrawOverlays(this)) {
                Intent launch = getPackageManager()
                    .getLaunchIntentForPackage(selectedPackage);
                if (launch != null) openGame(launch);
            } else {
                Toast.makeText(this,
                    "Overlay permission required",
                    Toast.LENGTH_LONG).show();
            }
        }
    }
}
