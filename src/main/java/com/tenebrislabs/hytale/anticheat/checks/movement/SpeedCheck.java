package com.tenebrislabs.hytale.anticheat.checks.movement;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import com.tenebrislabs.hytale.anticheat.util.MovementUtil;
import java.util.Optional;

public class SpeedCheck extends Check {
  public SpeedCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.SPEED);
  }

  public Optional<ViolationResult> check(Player player, double oldX, double oldZ, double newX, double newZ, double deltaTime) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    // Skip check during grace periods
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    long now = System.currentTimeMillis();

    long timeSinceSpawn = now - data.getSpawnTime();
    long timeSinceTeleport = now - data.getLastTeleportTime();

    if (timeSinceSpawn < plugin.getConfig().getSpawnGraceSeconds() * 1000L ||
        timeSinceTeleport < plugin.getConfig().getTeleportGraceSeconds() * 1000L) {
      return Optional.empty();
    }

    // Calculate horizontal distance traveled
    double distance = MovementUtil.calculateHorizontalDistance(oldX, oldZ, newX, newZ);

    if (distance < 0.01 || deltaTime <= 0) {
      return Optional.empty(); // No movement or invalid delta
    }

    // Calculate expected max speed
    // For now, assume sprinting forward (worst case)
    double baseSpeed = MovementUtil.calculateExpectedSpeed(true, true, false);

    // Apply latency compensation
    double maxSpeedMultiplier = config.getDouble("max_speed_multiplier", 1.2);
    double maxSpeed = baseSpeed * maxSpeedMultiplier;

    // Check if movement is valid
    double actualSpeed = distance / deltaTime;

    if (actualSpeed > maxSpeed) {
      data.incrementConsecutiveSpeedViolations();

      int required = config.getInt("consecutive_violations_required", 3);
      if (data.getConsecutiveSpeedViolations() >= required) {
        double severity = config.getDouble("severity_per_violation", 1.5);
        String details = String.format("Speed: %.2f/%.2f (%.1f%% over limit)",
            actualSpeed, maxSpeed, ((actualSpeed - maxSpeed) / maxSpeed) * 100);

        log(player.getDisplayName() + " - " + details);

        // Reset consecutive counter after flagging
        data.resetConsecutiveSpeedViolations();

        return Optional.of(ViolationResult.of(severity, details));
      }
    } else {
      // Reset consecutive violations if movement is normal
      data.resetConsecutiveSpeedViolations();
    }

    return Optional.empty();
  }
}
