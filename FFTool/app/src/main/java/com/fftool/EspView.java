package com.fftool;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.util.List;

public class EspView extends View {
    private Paint pCross, pFov, pBox, pTxt;
    private Handler h = new Handler(Looper.getMainLooper());
    private boolean running = false;
    private List<TargetDetector.Target> lastTargets;

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!running) return;
            invalidate();
            h.postDelayed(this, 16);
        }
    };

    public EspView(Context c) {
        super(c);
        pCross = new Paint(Paint.ANTI_ALIAS_FLAG);
        pCross.setColor(Color.parseColor("#FF00FF40"));
        pCross.setStrokeWidth(2f);
        pCross.setStyle(Paint.Style.STROKE);

        pFov = new Paint(Paint.ANTI_ALIAS_FLAG);
        pFov.setColor(Color.parseColor("#6600FF40"));
        pFov.setStrokeWidth(2f);
        pFov.setStyle(Paint.Style.STROKE);

        pBox = new Paint(Paint.ANTI_ALIAS_FLAG);
        pBox.setColor(Color.parseColor("#FFFF2040"));
        pBox.setStrokeWidth(2.5f);
        pBox.setStyle(Paint.Style.STROKE);

        pTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pTxt.setColor(Color.parseColor("#FFFF2040"));
        pTxt.setTextSize(22);
    }

    public void start() { running = true; h.post(loop); }
    public void stop()  { running = false; }

    public void setTargets(List<TargetDetector.Target> ts) { this.lastTargets = ts; }

    @Override
    protected void onDraw(Canvas cv) {
        int w = getWidth(), hgt = getHeight();
        int cx = w / 2, cy = hgt / 2;

        // FOV circle + crosshair always drawn (visual reference)
        cv.drawCircle(cx, cy, Config.fovRadius, pFov);
        cv.drawLine(cx - 20, cy, cx + 20, cy, pCross);
        cv.drawLine(cx, cy - 20, cx, cy + 20, pCross);

        if (!Config.espEnabled || lastTargets == null) return;

        for (TargetDetector.Target t : lastTargets) {
            cv.drawRect(t.x, t.y, t.x + t.w, t.y + t.h, pBox);
            cv.drawText(String.format("%.0f", t.dist),
                    t.x, t.y - 6, pTxt);
        }
    }
}