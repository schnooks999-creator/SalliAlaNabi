package com.salli.alanabi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

import java.util.Locale;

public class UnlockService extends Service {

    private static final String CHANNEL = "salli_channel";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private TextView overlay;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private long lastRun = 0;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())) {
                onUnlocked();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "تذكير الصلاة على النبي", NotificationManager.IMPORTANCE_LOW));

        Notification n = new Notification.Builder(this, CHANNEL)
                .setContentTitle("صل على النبي ﷺ")
                .setContentText("التذكير شغال")
                .setSmallIcon(android.R.drawable.star_on)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("ar"));
                ttsReady = (r != TextToSpeech.LANG_MISSING_DATA
                        && r != TextToSpeech.LANG_NOT_SUPPORTED);
            }
        });

        IntentFilter filter = new IntentFilter(Intent.ACTION_USER_PRESENT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, filter);
        }
    }

    private void onUnlocked() {
        long now = System.currentTimeMillis();
        if (now - lastRun < 5000) return;
        lastRun = now;
        showOverlay();
        playSound();
    }

    private void showOverlay() {
        if (!Settings.canDrawOverlays(this)) return;
        try {
            removeOverlay();
            overlay = new TextView(this);
            overlay.setText("صل على النبي ﷺ");
            overlay.setTextSize(34);
            overlay.setTextColor(Color.WHITE);
            overlay.setBackgroundColor(0xCC000000);
            overlay.setGravity(Gravity.CENTER);
            overlay.setPadding(64, 40, 64, 40);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.CENTER;
            wm.addView(overlay, lp);
            handler.postDelayed(this::removeOverlay, 3500);
        } catch (Exception ignored) {
        }
    }

    private void removeOverlay() {
        if (overlay != null) {
            try {
                wm.removeView(overlay);
            } catch (Exception ignored) {
            }
            overlay = null;
        }
    }

    private void playSound() {
        int res = getResources().getIdentifier("salli", "raw", getPackageName());
        if (res != 0) {
            MediaPlayer mp = MediaPlayer.create(this, res);
            if (mp != null) {
                mp.setOnCompletionListener(MediaPlayer::release);
                mp.start();
                return;
            }
        }
        if (ttsReady) {
            tts.speak("صل على النبي", TextToSpeech.QUEUE_FLUSH, null, "salli");
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        try {
            unregisterReceiver(receiver);
        } catch (Exception ignored) {
        }
        handler.removeCallbacksAndMessages(null);
        removeOverlay();
        if (tts != null) {
            tts.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
