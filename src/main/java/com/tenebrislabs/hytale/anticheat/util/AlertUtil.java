package com.tenebrislabs.hytale.anticheat.util;

import com.tenebrislabs.hytale.anticheat.checks.CheckType;

public class AlertUtil {
  public static String formatAlert(String playerName, CheckType checkType, String details, int violationLevel) {
    return String.format("[AntiCheat] %s flagged for %s (VL: %d) - %s",
        playerName, checkType.getDisplayName(), violationLevel, details);
  }

  public static String formatViolationWarning() {
    return "[AntiCheat] Warning: Suspicious behavior detected. Please play legitimately.";
  }

  public static String formatAdminAlert(String playerName, CheckType checkType, int violations) {
    return String.format("[AntiCheat] ALERT: %s flagged for %s (%d violations) - Manual review required",
        playerName, checkType.getDisplayName(), violations);
  }
}
