package com.tenebrislabs.hytale.anticheat.util;

public class MovementUtil {
  // Movement constants from Hytale server physics
  private static final double BASE_SPEED = 5.5;
  private static final double SPRINT_FORWARD_MULTIPLIER = 1.65;
  private static final double SPRINT_BACKWARD_MULTIPLIER = 0.65;
  private static final double SPRINT_STRAFE_MULTIPLIER = 0.8;
  private static final double JUMP_FORCE = 11.8;
  private static final double GRAVITY = 9.8;

  public static double calculateExpectedSpeed(boolean isSprinting, boolean isForward, boolean isStrafe) {
    if (!isSprinting) {
      return BASE_SPEED;
    }

    if (isForward) {
      return BASE_SPEED * SPRINT_FORWARD_MULTIPLIER;
    } else if (isStrafe) {
      return BASE_SPEED * SPRINT_STRAFE_MULTIPLIER;
    } else {
      return BASE_SPEED * SPRINT_BACKWARD_MULTIPLIER;
    }
  }

  public static double calculateDistance3D(double x1, double y1, double z1, double x2, double y2, double z2) {
    double dx = x2 - x1;
    double dy = y2 - y1;
    double dz = z2 - z1;
    return Math.sqrt(dx * dx + dy * dy + dz * dz);
  }

  public static double calculateHorizontalDistance(double x1, double z1, double x2, double z2) {
    double dx = x2 - x1;
    double dz = z2 - z1;
    return Math.sqrt(dx * dx + dz * dz);
  }

  public static boolean isValidMovement(double distance, double maxSpeed, double deltaTime) {
    if (deltaTime <= 0) {
      return true; // Avoid division by zero
    }

    double actualSpeed = distance / deltaTime;
    return actualSpeed <= maxSpeed;
  }

  public static double getJumpForce() {
    return JUMP_FORCE;
  }

  public static double getGravity() {
    return GRAVITY;
  }
}
