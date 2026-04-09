package com.ktogel;

import android.content.ComponentName; // Added this import
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ktogel.service.KtogelTileService;
import com.ktogel.service.WakeLockService;

public class MainActivity extends AppCompatActivity {

    private TextView tvStatus;
    private TextView tvInstructions;
    private Button btnAddTile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        tvInstructions = findViewById(R.id.tvInstructions);
        btnAddTile = findViewById(R.id.btnAddTile);

        btnAddTile.setOnClickListener(v -> openQuickSettings());

        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        int state = KtogelTileService.getCurrentState();
        String statusText;
        String statusDetail;

        switch (state) {
            case 1:
                statusText = "Active - 5 Minutes";
                statusDetail = "Screen will stay awake for 5 minutes";
                break;
            case 2:
                statusText = "Active - 10 Minutes";
                statusDetail = "Screen will stay awake for 10 minutes";
                break;
            case 3:
                statusText = "Active - 30 Minutes";
                statusDetail = "Screen will stay awake for 30 minutes";
                break;
            case 4:
                statusText = "Active - 1 Hour";
                statusDetail = "Screen will stay awake for 1 hour";
                break;
            default:
                statusText = "Inactive";
                statusDetail = "Tap the Quick Settings tile to activate";
                break;
        }

        tvStatus.setText("Status: " + statusText);
        tvInstructions.setText(statusDetail);
    }

    private void openQuickSettings() {
        Toast.makeText(this, 
            "Edit your Quick Settings panel and add the Ktogel tile", 
            Toast.LENGTH_LONG).show();
        
        try {
            // Using the direct string to bypass the "symbol not found" error
            Intent intent = new Intent("android.settings.QUICK_SETTINGS_TILE_PREFERENCES");
            
            // This extra helps some devices point directly to your specific tile
            intent.putExtra("android.intent.extra.COMPONENT_NAME", 
                new ComponentName(getPackageName(), KtogelTileService.class.getName()));
            
            startActivity(intent);
        } catch (Exception e) {
            // Fallback: If the specific settings page doesn't exist, open general settings
            try {
                Intent fallbackIntent = new Intent(Settings.ACTION_SETTINGS);
                startActivity(fallbackIntent);
            } catch (Exception e2) {
                Toast.makeText(this, 
                    "Please open Quick Settings manually", 
                    Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void stopWakeLock() {
        Intent intent = new Intent(this, WakeLockService.class);
        intent.setAction(WakeLockService.ACTION_STOP);
        startService(intent);
        KtogelTileService.resetState();
        updateStatus();
    }
}
