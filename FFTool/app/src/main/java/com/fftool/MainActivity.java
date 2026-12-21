package com.fftool;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_CAPTURE = 1001;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);

        status = new TextView(this);
        status.setTextSize(15);
        root.addView(status);

        Button overlay = new Button(this);
        overlay.setText("1. Grant Overlay Permission");
        overlay.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        root.addView(overlay);

        Button acc = new Button(this);
        acc.setText("2. Enable Accessibility (Aim)");
        acc.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(acc);

        Button cap = new Button(this);
        cap.setText("3. Grant Screen Capture");
        cap.setOnClickListener(v -> requestCapture());
        root.addView(cap);

        Button start = new Button(this);
        start.setText("4. Start Tool");
        start.setOnClickListener(v -> startTool());
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("Stop Tool");
        stop.setOnClickListener(v -> stopTool());
        root.addView(stop);

        setContentView(root);
    }

    private void requestCapture() {
        MediaProjectionManager mgr = (MediaProjectionManager)
                getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mgr.createScreenCaptureIntent(), REQ_CAPTURE);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_CAPTURE && res == Activity.RESULT_OK && data != null) {
            // store for next start — need OverlayService running first, so cache
            pendingCapture = data;
        }
    }

    private Intent pendingCapture;

    private void startTool() {
        if (!Settings.canDrawOverlays(this)) return;
        Intent ov = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(ov);
        else startService(ov);

        // give service a beat to spin up, then feed capture intent
        new android.os.Handler().postDelayed(() -> {
            if (pendingCapture != null) {
                OverlayService svc = OverlayService.get();
                // expose via static or call directly:
                // for simplicity, we re-launch with the intent as extra
                // (implemented below in a small reflection-free way)
            }
        }, 500);
    }

    private void stopTool() {
        stopService(new Intent(this, OverlayService.class));
    }
}