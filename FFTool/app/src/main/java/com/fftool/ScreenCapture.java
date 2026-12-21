package com.fftool;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.nio.ByteBuffer;

public class ScreenCapture {
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private int w, h;
    private Handler handler;
    private volatile Bitmap lastBitmap;

    public boolean start(Context ctx, Intent data) {
        MediaProjectionManager mgr = (MediaProjectionManager)
                ctx.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        projection = mgr.getMediaProjection(Activity.RESULT_OK, data);
        if (projection == null) return false;

        DisplayMetrics dm = new DisplayMetrics();
        WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(dm);
        w = dm.widthPixels / Config.captureScale;
        h = dm.heightPixels / Config.captureScale;

        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
        handler = new Handler(Looper.getMainLooper());

        display = projection.createVirtualDisplay(
                "ffcap",
                w, h, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, handler);

        reader.setOnImageAvailableListener(ir -> {
            Image img = null;
            try {
                img = ir.acquireLatestImage();
                if (img == null) return;
                Image.Plane[] planes = img.getPlanes();
                ByteBuffer buf = planes[0].getBuffer();
                int pixelStride = planes[0].getPixelStride();
                int rowStride = planes[0].getRowStride();
                int rowPadding = rowStride - pixelStride * w;

                Bitmap bmp = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888);
                bmp.copyPixelsFromBuffer(buf);
                lastBitmap = Bitmap.createBitmap(bmp, 0, 0, w, h);
            } catch (Exception e) {
                // silent — one dropped frame
            } finally {
                if (img != null) img.close();
            }
        }, handler);

        Config.screenW = dm.widthPixels;
        Config.screenH = dm.heightPixels;
        Config.capturing = true;
        return true;
    }

    public Bitmap grab() { return lastBitmap; }

    public void stop() {
        Config.capturing = false;
        if (display != null) { display.release(); display = null; }
        if (reader != null) { reader.close(); reader = null; }
        if (projection != null) { projection.stop(); projection = null; }
    }
}