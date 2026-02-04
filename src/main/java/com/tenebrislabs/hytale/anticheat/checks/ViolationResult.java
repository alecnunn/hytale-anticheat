package com.tenebrislabs.hytale.anticheat.checks;

public record ViolationResult(double severity, String details, boolean cancelEvent) {

  public static ViolationResult of(double severity, String details) {
    return new ViolationResult(severity, details, false);
  }

  public static ViolationResult withCancel(double severity, String details) {
    return new ViolationResult(severity, details, true);
  }
}
