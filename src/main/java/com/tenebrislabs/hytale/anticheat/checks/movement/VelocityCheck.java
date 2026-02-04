package com.tenebrislabs.hytale.anticheat.checks.movement;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import java.util.Optional;

public class VelocityCheck extends Check {
  public VelocityCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.VELOCITY);
  }

  public Optional<ViolationResult> check(Player player, double clientVelocityX, double clientVelocityY,
                                          double clientVelocityZ, double serverVelocityX,
                                          double serverVelocityY, double serverVelocityZ) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    // Calculate magnitude difference
    double clientMagnitude = Math.sqrt(clientVelocityX * clientVelocityX +
        clientVelocityY * clientVelocityY +
        clientVelocityZ * clientVelocityZ);

    double serverMagnitude = Math.sqrt(serverVelocityX * serverVelocityX +
        serverVelocityY * serverVelocityY +
        serverVelocityZ * serverVelocityZ);

    if (serverMagnitude < 0.01) {
      return Optional.empty(); // No significant server velocity to check against
    }

    double tolerancePercentage = config.getDouble("tolerance_percentage", 30.0) / 100.0;
    double maxDifference = serverMagnitude * tolerancePercentage;

    double difference = Math.abs(clientMagnitude - serverMagnitude);

    if (difference > maxDifference) {
      double severity = config.getDouble("severity_per_violation", 1.0);
      String details = String.format("Velocity: Client %.3f vs Server %.3f (diff: %.3f)",
          clientMagnitude, serverMagnitude, difference);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }
}
