package com.floattools.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;

public class FloatToolsAccessibilityService extends AccessibilityService {
    private static FloatToolsAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable clickTask;
    private boolean clicking = false;

    @Override protected void onServiceConnected() { super.onServiceConnected(); instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() { stopAutoClick(); }
    @Override public void onDestroy() { stopAutoClick(); if (instance == this) instance = null; super.onDestroy(); }

    public static boolean isEnabled() { return instance != null; }
    public static boolean globalAction(int action) { return instance != null && instance.performGlobalAction(action); }

    public static boolean startAutoClick(int x, int y, int intervalMs) {
        if (instance == null) return false;
        instance.startClicks(x, y, intervalMs);
        return true;
    }

    public static void stopAutoClicker() { if (instance != null) instance.stopAutoClick(); }

    private void startClicks(int x, int y, int intervalMs) {
        stopAutoClick();
        clicking = true;
        int safeInterval = Math.max(120, Math.min(intervalMs, 10000));
        clickTask = new Runnable() {
            @Override public void run() {
                if (!clicking) return;
                Path path = new Path();
                path.moveTo(x, y);
                GestureDescription gesture = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, 55)).build();
                dispatchGesture(gesture, null, null);
                handler.postDelayed(this, safeInterval);
            }
        };
        handler.post(clickTask);
    }

    private void stopAutoClick() {
        clicking = false;
        if (clickTask != null) handler.removeCallbacks(clickTask);
        clickTask = null;
    }
}
