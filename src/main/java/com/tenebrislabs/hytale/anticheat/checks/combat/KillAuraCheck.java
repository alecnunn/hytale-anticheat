package com.tenebrislabs.hytale.anticheat.checks.combat;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import java.util.Optional;

public class KillAuraCheck extends Check {
  public KillAuraCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.KILLAURA);
  }

  public Optional<ViolationResult> checkRotationSpeed(Player player, double rotationDelta) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    double maxRotationSpeed = config.getDouble("max_rotation_speed_degrees", 180.0);

    if (rotationDelta > maxRotationSpeed) {
      double severity = config.getDouble("severity_per_violation", 2.5);
      String details = String.format("KillAura: Rotation speed %.1f°/tick (max: %.1f°)",
          rotationDelta, maxRotationSpeed);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }

  public Optional<ViolationResult> checkAttackRate(Player player) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    long now = System.currentTimeMillis();

    // Calculate attacks per second using last second of data
    long oneSecondAgo = now - 1000;
    long attackCount = data.getClickTimings().stream()
        .filter(timestamp -> timestamp > oneSecondAgo)
        .count();

    double maxAps = config.getDouble("max_attacks_per_second", 10.0);

    if (attackCount > maxAps) {
      double severity = config.getDouble("severity_per_violation", 2.5);
      String details = String.format("KillAura: Attack rate %d APS (max: %.0f)",
          attackCount, maxAps);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }

  public Optional<ViolationResult> checkMultiTarget(Player player, int targetCount, long timeWindow) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    long maxWindowMs = config.getInt("multi_target_window_ms", 100);

    if (targetCount > 1 && timeWindow < maxWindowMs) {
      double severity = config.getDouble("severity_per_violation", 2.5);
      String details = String.format("KillAura: Multi-target (%d targets in %dms)",
          targetCount, timeWindow);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }
}
