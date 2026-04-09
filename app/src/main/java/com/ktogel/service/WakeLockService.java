package com.ktogel.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.ktogel.MainActivity;
import com.ktogel.R;

public class WakeLockService extends Service {

    public static final String ACTION_START = "com.ktogel.action.START";
    public static final String ACTION_STOP = "com.ktogel.action.STOP";
    public static final String EXTRA_DURATION = "duration";

    private static final String CHANNEL_ID = "ktogel_channel";
    private static final int NOTIFICATION_ID = 1;

    private PowerManager.WakeLock wakeLock;
    private Handler handler;
    private Runnable releaseRunnable;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_START.equals(action)) {
            long duration = intent.getLongExtra(EXTRA_DURATION, 5 * 60 * 1000);
            startWakeLock(duration);
        } else if (ACTION_STOP.equals(action)) {
            stopWakeLock();
            stopSelf();
        }

        return START_STICKY;
    }

    private void startWakeLock(long duration) {
        // Cancel any pending release
        if (releaseRunnable != null) {
            handler.removeCallbacks(releaseRunnable);
        }

        // Release existing wake lock if any
        releaseWakeLock();

        // Acquire new wake lock
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "Ktogel::WakeLock");
        wakeLock.acquire(duration);

        // Start foreground service with notification
        startForeground(NOTIFICATION_ID, buildNotification(duration));

        // Schedule release
        releaseRunnable = () -> {
            stopWakeLock();
            KtogelTileService.resetState();
            // Request tile update
            Intent intent = new Intent(this, KtogelTileService.class);
            startService(intent);
            stopSelf();
        };
        handler.postDelayed(releaseRunnable, duration);
    }

    private void stopWakeLock() {
        if (releaseRunnable != null) {
            handler.removeCallbacks(releaseRunnable);
            releaseRunnable = null;
        }
        releaseWakeLock();
        stopForeground(true);
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            wakeLock = null;
        }
    }

    private Notification buildNotification(long duration) {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        String durationText = formatDuration(duration);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Ktogel Active")
                .setContentText("Screen will stay awake for " + durationText)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private String formatDuration(long millis) {
        long minutes = millis / (60 * 1000);
        if (minutes < 60) {
            return minutes + " minutes";
        } else {
            return "1 hour";
        }
    }

    private void createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Ktogel Service",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Keeps screen awake");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopWakeLock();
    }
}