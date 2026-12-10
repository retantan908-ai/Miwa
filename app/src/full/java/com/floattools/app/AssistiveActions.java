package com.floattools.app;

public final class AssistiveActions {
    private AssistiveActions() {}
    public static boolean isEnabled() { return FloatToolsAccessibilityService.isEnabled(); }
    public static boolean globalAction(int action) { return FloatToolsAccessibilityService.globalAction(action); }
    public static boolean startAutoClick(int x, int y, int intervalMs) {
        return FloatToolsAccessibilityService.startAutoClick(x, y, intervalMs);
    }
    public static void stopAutoClicker() { FloatToolsAccessibilityService.stopAutoClicker(); }
}
