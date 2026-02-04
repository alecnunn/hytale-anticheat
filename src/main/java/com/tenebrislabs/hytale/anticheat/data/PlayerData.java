package com.tenebrislabs.hytale.anticheat.data;

import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import java.util.ArrayDeque;
import java.util.Deque;

public class PlayerData {
  private long lastMovementTime;
  private long lastAttackTime;
  private long lastBlockBreakTime;
  private long lastBlockPlaceTime;
  private long lastTeleportTime;
  private long spawnTime;

  private final Deque<Long> clickTimings;
  private final Deque<PositionSample> movementHistory;

  private double airTime;
  private double fallDistance;
  private double maxFallVelocity;
  private int consecutiveSpeedViolations;
  private int consecutiveReachViolations;

  private Vector3d lastPosition;
  private Vector3f lastHeadRotation;
  private boolean wasOnGround;

  public PlayerData() {
    this.clickTimings = new ArrayDeque<>();
    this.movementHistory = new ArrayDeque<>();
    this.lastMovementTime = System.currentTimeMillis();
    this.lastAttackTime = 0;
    this.lastBlockBreakTime = 0;
    this.lastBlockPlaceTime = 0;
    this.lastTeleportTime = 0;
    this.spawnTime = System.currentTimeMillis();
    this.airTime = 0;
    this.fallDistance = 0;
    this.maxFallVelocity = 0;
    this.consecutiveSpeedViolations = 0;
    this.consecutiveReachViolations = 0;
    this.lastPosition = null;
    this.lastHeadRotation = null;
    this.wasOnGround = false;
  }

  public void addClickTiming(long timestamp) {
    clickTimings.add(timestamp);
    if (clickTimings.size() > 50) {
      clickTimings.removeFirst();
    }
  }

  public void addPositionSample(double x, double y, double z, long timestamp) {
    movementHistory.add(new PositionSample(x, y, z, timestamp));
    if (movementHistory.size() > 20) {
      movementHistory.removeFirst();
    }
  }

  public Deque<Long> getClickTimings() {
    return clickTimings;
  }

  public Deque<PositionSample> getMovementHistory() {
    return movementHistory;
  }

  public long getLastMovementTime() {
    return lastMovementTime;
  }

  public void setLastMovementTime(long lastMovementTime) {
    this.lastMovementTime = lastMovementTime;
  }

  public long getLastAttackTime() {
    return lastAttackTime;
  }

  public void setLastAttackTime(long lastAttackTime) {
    this.lastAttackTime = lastAttackTime;
  }

  public long getLastBlockBreakTime() {
    return lastBlockBreakTime;
  }

  public void setLastBlockBreakTime(long lastBlockBreakTime) {
    this.lastBlockBreakTime = lastBlockBreakTime;
  }

  public long getLastBlockPlaceTime() {
    return lastBlockPlaceTime;
  }

  public void setLastBlockPlaceTime(long lastBlockPlaceTime) {
    this.lastBlockPlaceTime = lastBlockPlaceTime;
  }

  public long getLastTeleportTime() {
    return lastTeleportTime;
  }

  public void setLastTeleportTime(long lastTeleportTime) {
    this.lastTeleportTime = lastTeleportTime;
  }

  public long getSpawnTime() {
    return spawnTime;
  }

  public void setSpawnTime(long spawnTime) {
    this.spawnTime = spawnTime;
  }

  public double getAirTime() {
    return airTime;
  }

  public void setAirTime(double airTime) {
    this.airTime = airTime;
  }

  public void incrementAirTime(double deltaTime) {
    this.airTime += deltaTime;
  }

  public void resetAirTime() {
    this.airTime = 0;
  }

  public double getFallDistance() {
    return fallDistance;
  }

  public void setFallDistance(double fallDistance) {
    this.fallDistance = fallDistance;
  }

  public void addFallDistance(double distance) {
    this.fallDistance += distance;
  }

  public void resetFallDistance() {
    this.fallDistance = 0;
    this.maxFallVelocity = 0;
  }

  public double getMaxFallVelocity() {
    return maxFallVelocity;
  }

  public void updateMaxFallVelocity(double velocityY) {
    // Track maximum downward velocity (more negative = faster fall)
    if (velocityY < maxFallVelocity) {
      this.maxFallVelocity = velocityY;
    }
  }

  public int getConsecutiveSpeedViolations() {
    return consecutiveSpeedViolations;
  }

  public void incrementConsecutiveSpeedViolations() {
    this.consecutiveSpeedViolations++;
  }

  public void resetConsecutiveSpeedViolations() {
    this.consecutiveSpeedViolations = 0;
  }

  public int getConsecutiveReachViolations() {
    return consecutiveReachViolations;
  }

  public void incrementConsecutiveReachViolations() {
    this.consecutiveReachViolations++;
  }

  public void resetConsecutiveReachViolations() {
    this.consecutiveReachViolations = 0;
  }

  public Vector3d getLastPosition() {
    return lastPosition;
  }

  public void setLastPosition(double x, double y, double z) {
    if (this.lastPosition == null) {
      this.lastPosition = new Vector3d(x, y, z);
    } else {
      this.lastPosition.assign(x, y, z);
    }
  }

  public boolean isWasOnGround() {
    return wasOnGround;
  }

  public void setWasOnGround(boolean wasOnGround) {
    this.wasOnGround = wasOnGround;
  }

  public Vector3f getLastHeadRotation() {
    return lastHeadRotation;
  }

  public void setLastHeadRotation(float yaw, float pitch, float roll) {
    if (this.lastHeadRotation == null) {
      this.lastHeadRotation = new Vector3f(yaw, pitch, roll);
    } else {
      this.lastHeadRotation.assign(yaw, pitch, roll);
    }
  }

  public static class PositionSample {
    private final double x;
    private final double y;
    private final double z;
    private final long timestamp;

    public PositionSample(double x, double y, double z, long timestamp) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.timestamp = timestamp;
    }

    public double getX() {
      return x;
    }

    public double getY() {
      return y;
    }

    public double getZ() {
      return z;
    }

    public long getTimestamp() {
      return timestamp;
    }
  }
}
