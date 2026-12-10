package com.floattools.app;

/**
 * Sideload build stub. Accessibility is intentionally not declared or
 * registered in this distribution variant.
 */
public final class FloatToolsAccessibilityService {
    private FloatToolsAccessibilityService() {}
    public static boolean isEnabled() { return false; }
    public static boolean globalAction(int action) { return false; }
    public static boolean startAutoClick(int x, int y, int intervalMs) { return false; }
    public static void stopAutoClicker() {}
}
