package com.fftool;

import android.graphics.Bitmap;
import android.graphics.Color;

public class TargetDetector {
    // Returns list of {cx, cy, w, h, score} in screen pixel coords.
    // Strategy: scan for enemy name-tag blobs = bright colored clusters
    // in a horizontal band, then cluster vertically to form a box.

    public static class Target {
        public int x, y, w, h;
        public float dist;
        public Target(int x, int y, int w, int h, float d) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.dist = d;
        }
    }

    // Simple blob scan: look for pixels that match "enemy tag" color profile.
    // Tune these thresholds against actual FF screenshots.
    private static boolean isTagPixel(int r, int g, int b) {
        // enemy name tags in FF: bright red or bright white-ish over dark bg
        // red tag
        if (r > 170 && g < 90 && b < 90) return true;
        // white tag (contested)
        if (r > 200 && g > 200 && b > 200) return true;
        return false;
    }

    // enemy HP bar: red fill
    private static boolean isHpPixel(int r, int g, int b) {
        return r > 180 && g < 60 && b < 60;
    }

    public static java.util.List<Target> detect(Bitmap bmp, int fovCx, int fovCy, int fovR) {
        java.util.List<Target> out = new java.util.ArrayList<>();
        int w = bmp.getWidth(), h = bmp.getHeight();
        int scale = Config.captureScale;

        // scan band: middle 60% of screen, around crosshair
        int y0 = Math.max(0, (fovCy - fovR) / scale);
        int y1 = Math.min(h, (fovCy + fovR) / scale);
        int x0 = Math.max(0, (fovCx - fovR) / scale);
        int x1 = Math.min(w, (fovCx + fovR) / scale);

        int[] pixels = new int[(x1 - x0) * (y1 - y0)];
        bmp.getPixels(pixels, 0, x1 - x0, x0, y0, x1 - x0, y1 - y0);

        // horizontal run clustering on tag pixels
        int pw = x1 - x0, ph = y1 - y0;
        boolean[] mask = new boolean[pw * ph];
        for (int y = 0; y < ph; y++) {
            for (int x = 0; x < pw; x++) {
                int c = pixels[y * pw + x];
                int r = Color.red(c), g = Color.green(c), b = Color.blue(c);
                if (isTagPixel(r, g, b) || isHpPixel(r, g, b)) {
                    mask[y * pw + x] = true;
                }
            }
        }

        // simple connected-component blob via flood fill (stack)
        boolean[] visited = new boolean[pw * ph];
        int[] stack = new int[pw * ph];
        for (int y = 0; y < ph; y++) {
            for (int x = 0; x < pw; x++) {
                int idx = y * pw + x;
                if (!mask[idx] || visited[idx]) continue;
                // flood fill
                int sp = 0;
                stack[sp++] = idx;
                visited[idx] = true;
                int minX = x, maxX = x, minY = y, maxY = y, count = 0;
                while (sp > 0) {
                    int cur = stack[--sp];
                    int cx = cur % pw, cy = cur / pw;
                    count++;
                    if (cx < minX) minX = cx;
                    if (cx > maxX) maxX = cx;
                    if (cy < minY) minY = cy;
                    if (cy > maxY) maxY = cy;
                    // neighbors
                    int[][] nb = {{cx+1,cy},{cx-1,cy},{cx,cy+1},{cx,cy-1}};
                    for (int[] n : nb) {
                        int nx = n[0], ny = n[1];
                        if (nx < 0 || nx >= pw || ny < 0 || ny >= ph) continue;
                        int ni = ny * pw + nx;
                        if (mask[ni] && !visited[ni]) {
                            visited[ni] = true;
                            stack[sp++] = ni;
                        }
                    }
                }
                int bw = maxX - minX + 1;
                int bh = maxY - minY + 1;
                if (bw < Config.minClusterPx / scale) continue;
                if (bh < 4) continue;                 // too flat = noise
                if (bh > 400) continue;               // too tall = not a tag

                // convert back to screen coords
                int sx = (minX + x0) * scale;
                int sy = (minY + y0) * scale;
                int sw = bw * scale;
                int sh = bh * scale;

                // distance from crosshair
                float dx = (sx + sw / 2f) - fovCx;
                float dy = (sy + sh / 2f) - fovCy;
                float d = (float) Math.hypot(dx, dy);
                if (d > fovR) continue;

                out.add(new Target(sx, sy, sw, sh, d));
            }
        }
        // sort by distance
        out.sort((a, b) -> Float.compare(a.dist, b.dist));
        return out;
    }
}