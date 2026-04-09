package com.ktogel.service;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.ktogel.R;

public class KtogelTileService extends TileService {

    // Duration options in milliseconds
    private static final long DURATION_5M = 5 * 60 * 1000;      // 5 minutes
    private static final long DURATION_10M = 10 * 60 * 1000;    // 10 minutes
    private static final long DURATION_30M = 30 * 60 * 1000;    // 30 minutes
    private static final long DURATION_1H = 60 * 60 * 1000;     // 1 hour

    // State tracking
    private static final int STATE_OFF = 0;
    private static final int STATE_5M = 1;
    private static final int STATE_10M = 2;
    private static final int STATE_30M = 3;
    private static final int STATE_1H = 4;

    private static int currentState = STATE_OFF;

    @Override
    public void onCreate() {
        super.onCreate();
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();

        // Cycle through states: OFF -> 5M -> 10M -> 30M -> 1H -> OFF
        switch (currentState) {
            case STATE_OFF:
                currentState = STATE_5M;
                startWakeLock(DURATION_5M);
                break;
            case STATE_5M:
                currentState = STATE_10M;
                startWakeLock(DURATION_10M);
                break;
            case STATE_10M:
                currentState = STATE_30M;
                startWakeLock(DURATION_30M);
                break;
            case STATE_30M:
                currentState = STATE_1H;
                startWakeLock(DURATION_1H);
                break;
            case STATE_1H:
                currentState = STATE_OFF;
                stopWakeLock();
                break;
        }

        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) return;

        String label;
        int state;
        Icon icon;

        switch (currentState) {
            case STATE_5M:
                label = "Ktogel - 5m";
                state = Tile.STATE_ACTIVE;
                icon = Icon.createWithResource(this, R.drawable.ic_tile_5m);
                break;
            case STATE_10M:
                label = "Ktogel - 10m";
                state = Tile.STATE_ACTIVE;
                icon = Icon.createWithResource(this, R.drawable.ic_tile_10m);
                break;
            case STATE_30M:
                label = "Ktogel - 30m";
                state = Tile.STATE_ACTIVE;
                icon = Icon.createWithResource(this, R.drawable.ic_tile_30m);
                break;
            case STATE_1H:
                label = "Ktogel - 1h";
                state = Tile.STATE_ACTIVE;
                icon = Icon.createWithResource(this, R.drawable.ic_tile_1h);
                break;
            case STATE_OFF:
            default:
                label = "Ktogel - Off";
                state = Tile.STATE_INACTIVE;
                icon = Icon.createWithResource(this, R.drawable.ic_tile_off);
                break;
        }

        tile.setLabel(label);
        tile.setState(state);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.setSubtitle(getDurationText(currentState));
        }
        tile.setIcon(icon);
        tile.updateTile();
    }

    private String getDurationText(int state) {
        switch (state) {
            case STATE_5M:
                return "5 minutes";
            case STATE_10M:
                return "10 minutes";
            case STATE_30M:
                return "30 minutes";
            case STATE_1H:
                return "1 hour";
            default:
                return "Tap to enable";
        }
    }

    private void startWakeLock(long duration) {
        Intent intent = new Intent(this, WakeLockService.class);
        intent.setAction(WakeLockService.ACTION_START);
        intent.putExtra(WakeLockService.EXTRA_DURATION, duration);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void stopWakeLock() {
        Intent intent = new Intent(this, WakeLockService.class);
        intent.setAction(WakeLockService.ACTION_STOP);
        startService(intent);
    }

    // Called from WakeLockService when timer expires
    public static void resetState() {
        currentState = STATE_OFF;
    }

    public static int getCurrentState() {
        return currentState;
    }
}