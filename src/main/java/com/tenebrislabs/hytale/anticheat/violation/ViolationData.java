package com.tenebrislabs.hytale.anticheat.violation;

import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import java.util.ArrayList;
import java.util.List;

public class ViolationData {
  private final CheckType checkType;
  private int count;
  private double totalSeverity;
  private long firstViolation;
  private long lastViolation;
  private final List<String> details;

  public ViolationData(CheckType checkType) {
    this.checkType = checkType;
    this.count = 0;
    this.totalSeverity = 0.0;
    this.firstViolation = 0;
    this.lastViolation = 0;
    this.details = new ArrayList<>();
  }

  public void addViolation(double severity, String detail) {
    long now = System.currentTimeMillis();

    if (count == 0) {
      firstViolation = now;
    }

    count++;
    totalSeverity += severity;
    lastViolation = now;
    details.add(detail);

    // Keep only the last 20 violation details to prevent memory bloat
    if (details.size() > 20) {
      details.remove(0);
    }
  }

  public void decay(double percentage) {
    if (count > 0) {
      count = (int) Math.ceil(count * (1.0 - percentage / 100.0));
      totalSeverity *= (1.0 - percentage / 100.0);

      // If count drops to 0, reset everything
      if (count == 0) {
        reset();
      }
    }
  }

  public void reset() {
    count = 0;
    totalSeverity = 0.0;
    firstViolation = 0;
    lastViolation = 0;
    details.clear();
  }

  public CheckType getCheckType() {
    return checkType;
  }

  public int getCount() {
    return count;
  }

  public double getTotalSeverity() {
    return totalSeverity;
  }

  public long getFirstViolation() {
    return firstViolation;
  }

  public long getLastViolation() {
    return lastViolation;
  }

  public List<String> getDetails() {
    return new ArrayList<>(details);
  }
}
