package com.fftool;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class FloatingMenu {

    public interface Listener {
        void onStartCapture();
        void onStop();
    }

    private final Context ctx;
    private final WindowManager wm;
    private final Listener listener;

    private FrameLayout root;        // outer container (draggable handle lives here)
    private LinearLayout panel;      // collapsible body
    private TextView handle;         // drag handle + collapse toggle
    private WindowManager.LayoutParams lp;

    private boolean collapsed = false;
    private boolean added = false;

    // drag state
    private int touchX, touchY;
    private int startX, startY;
    private boolean dragging = false;
    private static final int DRAG_THRESHOLD = 8;

    public FloatingMenu(Context ctx, WindowManager wm, Listener listener) {
        this.ctx = ctx;
        this.wm = wm;
        this.listener = listener;
        build();
    }

    private void build() {
        root = new FrameLayout(ctx);
        root.setBackgroundColor(Color.parseColor("#CC101010"));

        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(20, 12, 20, 20);

        // ---- handle (drag + collapse) ----
        handle = new TextView(ctx);
        handle.setText("FFTool  ≡");
        handle.setTextColor(Color.parseColor("#FF00FF40"));
        handle.setTextSize(16);
        handle.setPadding(8, 8, 8, 8);
        handle.setGravity(Gravity.CENTER_VERTICAL);
        handle.setOnClickListener(v -> toggleCollapse());
        column.addView(handle);

        // ---- collapsible body ----
        panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);

        Switch aim = new Switch(ctx);
        aim.setText("Aim Assist");
        aim.setTextColor(Color.WHITE);
        aim.setChecked(Config.aimEnabled);
        aim.setOnCheckedChangeListener((v, on) -> Config.aimEnabled = on);
        panel.addView(aim);

        Switch esp = new Switch(ctx);
        esp.setText("ESP");
        esp.setTextColor(Color.WHITE);
        esp.setChecked(Config.espEnabled);
        esp.setOnCheckedChangeListener((v, on) -> Config.espEnabled = on);
        panel.addView(esp);

        Switch fire = new Switch(ctx);
        fire.setText("Auto Fire");
        fire.setTextColor(Color.WHITE);
        fire.setChecked(Config.autoFire);
        fire.setOnCheckedChangeListener((v, on) -> Config.autoFire = on);
        panel.addView(fire);

        // ---- FOV seek ----
        TextView fovLbl = new TextView(ctx);
        fovLbl.setText("FOV: " + Config.fovRadius);
        fovLbl.setTextColor(Color.WHITE);
        panel.addView(fovLbl);

        SeekBar fovSb = new SeekBar(ctx);
        fovSb.setMax(500);
        fovSb.setProgress(Config.fovRadius);
        fovSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                Config.fovRadius = p;
                fovLbl.setText("FOV: " + p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(fovSb);

        // ---- aim strength seek ----
        TextView aimLbl = new TextView(ctx);
        aimLbl.setText("Aim Strength: " + Config.aimStrength);
        aimLbl.setTextColor(Color.WHITE);
        panel.addView(aimLbl);

        SeekBar aimSb = new SeekBar(ctx);
        aimSb.setMax(100);
        aimSb.setProgress(Config.aimStrength);
        aimSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                Config.aimStrength = Math.max(4, p);
                aimLbl.setText("Aim Strength: " + Config.aimStrength);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(aimSb);

        // ---- aim tick seek ----
        TextView tickLbl = new TextView(ctx);
        tickLbl.setText("Aim Tick: " + Config.aimTickMs + "ms");
        tickLbl.setTextColor(Color.WHITE);
        panel.addView(tickLbl);

        SeekBar tickSb = new SeekBar(ctx);
        tickSb.setMax(80);
        tickSb.setProgress(Config.aimTickMs);
        tickSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                Config.aimTickMs = Math.max(8, p);
                tickLbl.setText("Aim Tick: " + Config.aimTickMs + "ms");
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(tickSb);

        // ---- head bias seek ----
        TextView biasLbl = new TextView(ctx);
        biasLbl.setText("Head Bias: " + Config.headBiasY);
        biasLbl.setTextColor(Color.WHITE);
        panel.addView(biasLbl);

        SeekBar biasSb = new SeekBar(ctx);
        biasSb.setMax(80);
        biasSb.setProgress(Config.headBiasY + 40); // -40..+40 range
        biasSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                Config.headBiasY = p - 40;
                biasLbl.setText("Head Bias: " + Config.headBiasY);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(biasSb);

        // ---- capture + stop buttons ----
        android.widget.Button capBtn = new android.widget.Button(ctx);
        capBtn.setText("Start Capture");
        capBtn.setOnClickListener(v -> {
            if (listener != null) listener.onStartCapture();
        });
        panel.addView(capBtn);

        android.widget.Button stopBtn = new android.widget.Button(ctx);
        stopBtn.setText("Stop Tool");
        stopBtn.setOnClickListener(v -> {
            if (listener != null) listener.onStop();
        });
        panel.addView(stopBtn);

        column.addView(panel);
        root.addView(column);

        // ---- drag on handle ----
        handle.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    touchX = (int) e.getRawX();
                    touchY = (int) e.getRawY();
                    startX = lp.x;
                    startY = lp.y;
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) e.getRawX() - touchX;
                    int dy = (int) e.getRawY() - touchY;
                    if (!dragging && (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD)) {
                        dragging = true;
                    }
                    if (dragging) {
                        lp.x = startX + dx;
                        lp.y = startY + dy;
                        try { wm.updateViewLayout(root, lp); } catch (Exception ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    // if it wasn't dragged, treat as click → collapse
                    if (!dragging) {
                        toggleCollapse();
                    }
                    return true;
            }
            return false;
        });

        // ---- window params ----
        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 30;
        lp.y = 220;
    }

    private void toggleCollapse() {
        collapsed = !collapsed;
        panel.setVisibility(collapsed ? View.GONE : View.VISIBLE);
        handle.setText(collapsed ? "FFTool  ＋" : "FFTool  ≡");
    }

    public void show() {
        if (added) return;
        try {
            wm.addView(root, lp);
            added = true;
        } catch (Exception e) {
            added = false;
        }
    }

    public void hide() {
        if (!added) return;
        try {
            wm.removeView(root);
        } catch (Exception ignored) {}
        added = false;
    }

    public boolean isAdded() { return added; }

    public void setPosition(int x, int y) {
        lp.x = x;
        lp.y = y;
        if (added) {
            try { wm.updateViewLayout(root, lp); } catch (Exception ignored) {}
        }
    }

    public void setCollapsed(boolean c) {
        if (collapsed != c) toggleCollapse();
    }
}