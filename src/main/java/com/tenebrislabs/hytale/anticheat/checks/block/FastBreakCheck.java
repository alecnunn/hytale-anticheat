package com.tenebrislabs.hytale.anticheat.checks.block;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import java.util.Optional;

public class FastBreakCheck extends Check {
  public FastBreakCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.FASTBREAK);
  }

  public Optional<ViolationResult> check(Player player, double expectedBreakTime, double actualBreakTime) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    if (expectedBreakTime <= 0 || actualBreakTime <= 0) {
      return Optional.empty();
    }

    double tolerancePercentage = config.getDouble("tolerance_percentage", 10.0) / 100.0;
    double minBreakTime = expectedBreakTime * (1.0 - tolerancePercentage);

    if (actualBreakTime < minBreakTime) {
      double severity = config.getDouble("severity_per_violation", 1.5);
      String details = String.format("FastBreak: Broke block in %.2fs (expected: %.2fs, min: %.2fs)",
          actualBreakTime, expectedBreakTime, minBreakTime);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }
}
