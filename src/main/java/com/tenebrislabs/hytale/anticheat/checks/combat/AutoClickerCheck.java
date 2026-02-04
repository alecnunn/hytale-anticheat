package com.tenebrislabs.hytale.anticheat.checks.combat;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public class AutoClickerCheck extends Check {
  public AutoClickerCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.AUTOCLICKER);
  }

  public Optional<ViolationResult> check(Player player) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    Deque<Long> clickTimings = data.getClickTimings();

    int sampleSize = config.getInt("sample_size", 20);
    if (clickTimings.size() < sampleSize) {
      return Optional.empty(); // Not enough data
    }

    // Calculate intervals
    List<Long> intervals = new ArrayList<>();
    Long previousTimestamp = null;

    for (Long timestamp : clickTimings) {
      if (previousTimestamp != null) {
        intervals.add(timestamp - previousTimestamp);
      }
      previousTimestamp = timestamp;
    }

    if (intervals.isEmpty()) {
      return Optional.empty();
    }

    // Calculate variance
    double mean = intervals.stream().mapToLong(Long::longValue).average().orElse(0);
    double variance = intervals.stream()
        .mapToDouble(interval -> Math.pow(interval - mean, 2))
        .average()
        .orElse(0);
    double stdDev = Math.sqrt(variance);

    // Check for suspiciously low variance (too consistent)
    double minVariance = config.getDouble("min_variance_ms", 5.0);

    if (stdDev < minVariance) {
      double severity = config.getDouble("severity_per_violation", 1.5);
      String details = String.format("AutoClicker: Variance %.2fms (min: %.2fms, mean: %.2fms)",
          stdDev, minVariance, mean);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    // Check for rapid-fire clicks (< 5ms between clicks)
    long minInterval = intervals.stream().mapToLong(Long::longValue).min().orElse(Long.MAX_VALUE);
    if (minInterval < 5) {
      double severity = config.getDouble("severity_per_violation", 1.5);
      String details = String.format("AutoClicker: Rapid-fire clicks (%dms interval)",
          minInterval);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    // Check for excessive CPS
    long now = System.currentTimeMillis();
    long oneSecondAgo = now - 1000;
    long cps = clickTimings.stream()
        .filter(timestamp -> timestamp > oneSecondAgo)
        .count();

    double maxCps = config.getDouble("max_cps", 20.0);
    if (cps > maxCps) {
      double severity = config.getDouble("severity_per_violation", 1.5);
      String details = String.format("AutoClicker: Excessive CPS (%d CPS, max: %.0f)",
          cps, maxCps);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }
}
