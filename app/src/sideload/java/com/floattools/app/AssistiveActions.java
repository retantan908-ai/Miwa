package com.floattools.app;

/** No-accessibility implementation for the direct-install build. */
public final class AssistiveActions {
    private AssistiveActions() {}
    public static boolean isEnabled() { return false; }
    public static boolean globalAction(int action) { return false; }
    public static boolean startAutoClick(int x, int y, int intervalMs) { return false; }
    public static void stopAutoClicker() {}
}
