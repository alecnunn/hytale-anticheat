package com.tenebrislabs.hytale.anticheat.checks.block;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import java.util.Optional;

public class NukerCheck extends Check {
  public NukerCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.NUKER);
  }

  public Optional<ViolationResult> check(Player player) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    long now = System.currentTimeMillis();
    long windowMs = config.getInt("window_seconds", 1) * 1000L;

    // Count blocks broken in the time window
    // This would require tracking break events in PlayerData
    // For now, we check if breaks are happening too frequently

    long timeSinceLastBreak = now - data.getLastBlockBreakTime();
    if (timeSinceLastBreak == 0) {
      return Optional.empty(); // First break
    }

    double maxBlocksPerSecond = config.getDouble("max_blocks_per_second", 5.0);
    double minIntervalMs = 1000.0 / maxBlocksPerSecond;

    if (timeSinceLastBreak < minIntervalMs) {
      double severity = config.getDouble("severity_per_violation", 2.0);
      String details = String.format("Nuker: Breaking blocks too fast (%.0fms interval, min: %.0fms)",
          (double) timeSinceLastBreak, minIntervalMs);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }
}
