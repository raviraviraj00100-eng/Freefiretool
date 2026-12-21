package com.fftool;

public class Config {
    public static volatile boolean aimEnabled = false;
    public static volatile boolean espEnabled = false;
    public static volatile boolean autoFire   = false;

    public static volatile int fovRadius = 260;       // px, circle centered on screen
    public static volatile int aimStrength = 35;      // px swipe per tick
    public static volatile int aimTickMs   = 16;      // loop interval
    public static volatile float aimScale  = 0.35f;   // 0..1, lerp factor
    public static volatile int headBiasY   = -18;     // px, aim above center of box
    public static volatile int minClusterPx = 40;     // min blob size to count
    public static volatile int captureScale = 2;      // 1=full res, 2=half res (speed)

    // screen coords, updated by ScreenCapture
    public static volatile int screenW = 1080;
    public static volatile int screenH = 2340;
    public static volatile boolean capturing = false;
}