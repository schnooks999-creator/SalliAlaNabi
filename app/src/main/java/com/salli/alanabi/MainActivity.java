package com.salli.alanabi;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = new TextView(this);
        title.setText("صل على النبي ﷺ");
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);

        status = new TextView(this);
        status.setTextSize(17);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 40, 0, 40);

        Button start = new Button(this);
        start.setText("تشغيل التذكير");
        start.setOnClickListener(v -> startReminder());

        Button stop = new Button(this);
        stop.setText("إيقاف التذكير");
        stop.setOnClickListener(v -> stopReminder());

        root.addView(title);
        root.addView(status);
        root.addView(start);
        root.addView(stop);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private boolean hasNotifPermission() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void refresh() {
        SharedPreferences p = getSharedPreferences("prefs", MODE_PRIVATE);
        String s = "";
        s += (hasNotifPermission() ? "✅" : "❌") + " إذن الإشعارات\n";
        s += (Settings.canDrawOverlays(this) ? "✅" : "❌") + " إذن العرض فوق التطبيقات\n";
        s += (p.getBoolean("enabled", false) ? "✅" : "❌") + " التذكير شغال";
        status.setText(s);
    }

    private void startReminder() {
        if (!hasNotifPermission()) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }
        getSharedPreferences("prefs", MODE_PRIVATE)
                .edit().putBoolean("enabled", true).apply();
        startForegroundService(new Intent(this, UnlockService.class));
        refresh();
    }

    private void stopReminder() {
        getSharedPreferences("prefs", MODE_PRIVATE)
                .edit().putBoolean("enabled", false).apply();
        stopService(new Intent(this, UnlockService.class));
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        refresh();
    }
}
