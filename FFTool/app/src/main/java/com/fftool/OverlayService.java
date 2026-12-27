package com.fftool;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class OverlayService extends Service {
    private static OverlayService instance;
    private WindowManager wm;
    private EspView esp;
    private FrameLayout menu;
    private ScreenCapture capture = new ScreenCapture();
    private boolean menuVisible = true;
    private boolean captureStarted = false;

    public static OverlayService get() {
        return instance;
    }

    public static ScreenCapture getCapture() {
        return instance == null ? null : instance.capture;
    }

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        // foreground notification
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification n;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    "ff", "FFTool", NotificationManager.IMPORTANCE_LOW);
            if (nm != null) nm.createNotificationChannel(ch);
            n = new Notification.Builder(this, "ff")
                    .setContentTitle("FFTool running")
                    .setContentText("Aim / ESP active")
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .build();
        } else {
            n = new Notification.Builder(this)
                    .setContentTitle("FFTool running")
                    .setContentText("Aim / ESP active")
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .build();
        }
        startForeground(1, n);

        esp = new EspView(this);
        WindowManager.LayoutParams espLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        espLp.gravity = Gravity.TOP | Gravity.START;
        wm.addView(esp, espLp);
        esp.start();

        menu = buildMenu();
        WindowManager.LayoutParams mLp = new WindowManager.LayoutParams(
                520, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        mLp.gravity = Gravity.TOP | Gravity.START;
        mLp.x = 30; mLp.y = 220;
        wm.addView(menu, mLp);
    }

    public void startCapture(Intent data) {
        if (captureStarted) return;
        captureStarted = capture.start(this, data);
    }

    private FrameLayout buildMenu() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xCC101010);
        root.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("FFTool");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(18);
        root.addView(title);

        Switch aim = new Switch(this);
        aim.setText("Aim Assist");
        aim.setTextColor(0xFFFFFFFF);
        aim.setChecked(Config.aimEnabled);
        aim.setOnCheckedChangeListener((v, on) -> Config.aimEnabled = on);
        root.addView(aim);

        Switch espSw = new Switch(this);
        espSw.setText("ESP");
        espSw.setTextColor(0xFFFFFFFF);
        espSw.setChecked(Config.espEnabled);
        espSw.setOnCheckedChangeListener((v, on) -> Config.espEnabled = on);
        root.addView(espSw);

        TextView fovLbl = new TextView(this);
        fovLbl.setText("FOV: " + Config.fovRadius);
        fovLbl.setTextColor(0xFFFFFFFF);
        root.addView(fovLbl);
        SeekBar fovSb = new SeekBar(this);
        fovSb.setMax(500);
        fovSb.setProgress(Config.fovRadius);
        fovSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                Config.fovRadius = p;
                fovLbl.setText("FOV: " + p);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(fovSb);

        TextView aimLbl = new TextView(this);
        aimLbl.setText("Aim Strength: " + Config.aimStrength);
        aimLbl.setTextColor(0xFFFFFFFF);
        root.addView(aimLbl);
        SeekBar aimSb = new SeekBar(this);
        aimSb.setMax(100);
        aimSb.setProgress(Config.aimStrength);
        aimSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                Config.aimStrength = Math.max(4, p);
                aimLbl.setText("Aim Strength: " + Config.aimStrength);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(aimSb);

        FrameLayout wrap = new FrameLayout(this);
        wrap.addView(root);
        return wrap;
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onDestroy() {
        super.onDestroy();
        instance = null;
        capture.stop();
        if (esp != null) {
            try { esp.stop(); } catch (Exception ignored) {}
            try { wm.removeView(esp); } catch (Exception ignored) {}
        }
        if (menu != null) {
            try { wm.removeView(menu); } catch (Exception ignored) {}
        }
    }
}
