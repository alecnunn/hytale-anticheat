package com.tenebrislabs.hytale.anticheat.checks.movement;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import java.util.Optional;

public class NoFallCheck extends Check {
  public NoFallCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.NOFALL);
  }

  public Optional<ViolationResult> check(Player player, double oldY, double newY, double velocityY, boolean wasOnGround, boolean isOnGround) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));

    // Track fall distance and maximum velocity while airborne
    if (!isOnGround) {
      if (newY < oldY) {
        double fallDelta = oldY - newY;
        data.addFallDistance(fallDelta);
      }
      // Track the maximum downward velocity during the fall
      data.updateMaxFallVelocity(velocityY);
    }

    // Check when player lands
    if (!wasOnGround && isOnGround) {
      double minFallDistance = config.getDouble("min_fall_distance", 10.0); // Increased to 10.0 to avoid false positives
      double accumulatedFallDistance = data.getFallDistance();
      double maxVelocity = data.getMaxFallVelocity();

      // Only check falls that are significant enough to cause damage
      if (accumulatedFallDistance > minFallDistance) {
        // Calculate expected minimum velocity based on fall distance
        // Using simplified physics: v = sqrt(2 * g * h)
        // Gravity in Hytale is ~40 m/s², so for a fall of h blocks:
        // Expected velocity should be around -sqrt(2 * 40 * h) = -sqrt(80 * h)
        // For a 6 block fall: -sqrt(480) ≈ -21.9 m/s
        // For a 10 block fall: -sqrt(800) ≈ -28.3 m/s
        // We'll use a lenient threshold: expected velocity should be at least 60% of theoretical

        // Calculate expected velocity with terminal velocity cap
        // Hytale appears to have terminal velocity around -25 to -30 m/s
        double theoreticalVelocity = -Math.sqrt(80.0 * accumulatedFallDistance);
        double expectedVelocity = Math.max(theoreticalVelocity, -30.0); // Cap at terminal velocity
        double minExpectedVelocity = expectedVelocity * 0.5; // 50% threshold (more lenient)

        // Flag if max velocity was suspiciously low
        if (maxVelocity > minExpectedVelocity) {
          double severity = config.getDouble("severity_per_violation", 1.5);
          String details = String.format("NoFall: Fell %.2f blocks but max velocity was %.2f (expected < %.2f)",
              accumulatedFallDistance, maxVelocity, minExpectedVelocity);

          log(player.getDisplayName() + " - " + details);

          data.resetFallDistance();
          return Optional.of(ViolationResult.of(severity, details));
        }
      }

      data.resetFallDistance();
    }

    // Reset fall distance if on ground
    if (isOnGround) {
      data.resetFallDistance();
    }

    return Optional.empty();
  }
}
