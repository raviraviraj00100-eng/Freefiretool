package com.fftool;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;

public class AimService extends AccessibilityService {
    private static AimService instance;
    private Handler h;
    private Runnable tick;
    private int cx, cy;

    public static AimService get() { return instance; }

    @Override
    public void onServiceConnected() {
        instance = this;
        h = new Handler(Looper.getMainLooper());
        tick = new Runnable() {
            @Override public void run() {
                cx = Config.screenW / 2;
                cy = Config.screenH / 2;
                if (Config.aimEnabled && Config.capturing) {
                    doAimTick();
                }
                h.postDelayed(this, Config.aimTickMs);
            }
        };
        h.post(tick);
    }

    private void doAimTick() {
        // find targets from last captured frame
        ScreenCapture cap = OverlayService.getCapture();
        if (cap == null) return;
        android.graphics.Bitmap bmp = cap.grab();
        if (bmp == null) return;

        java.util.List<TargetDetector.Target> ts =
                TargetDetector.detect(bmp, cx / Config.captureScale,
                        cy / Config.captureScale, Config.fovRadius / Config.captureScale);
        if (ts.isEmpty()) return;
        TargetDetector.Target t = ts.get(0); // nearest

        // aim point = top of box (head) + bias
        float aimX = t.x + t.w / 2f;
        float aimY = t.y + Config.headBiasY;

        float dx = aimX - cx;
        float dy = aimY - cy;
        float d = (float) Math.hypot(dx, dy);
        if (d < 4) return;

        // lerp toward target, capped by aimStrength
        float stepX = dx * Config.aimScale;
        float stepY = dy * Config.aimScale;
        float stepLen = (float) Math.hypot(stepX, stepY);
        if (stepLen > Config.aimStrength) {
            stepX = stepX / stepLen * Config.aimStrength;
            stepY = stepY / stepLen * Config.aimStrength;
        }

        // inject swipe from crosshair toward target (short drag, no release)
        // For true aim-lock behaviour: use a tiny drag that moves the touch point
        // toward target — the game's touch-look picks this up.
        Path p = new Path();
        p.moveTo(cx, cy);
        p.lineTo(cx + stepX, cy + stepY);

        GestureDescription.StrokeDescription st =
                new GestureDescription.StrokeDescription(p, 0, 12);
        GestureDescription gd = new GestureDescription.Builder()
                .addStroke(st).build();
        dispatchGesture(gd, null, null);
    }

    // Fire a tap (used for auto-fire)
    public void tapAt(float x, float y) {
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription.StrokeDescription st =
                new GestureDescription.StrokeDescription(p, 0, 30);
        GestureDescription gd = new GestureDescription.Builder()
                .addStroke(st).build();
        dispatchGesture(gd, null, null);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
}