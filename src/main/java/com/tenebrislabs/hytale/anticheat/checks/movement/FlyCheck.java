package com.tenebrislabs.hytale.anticheat.checks.movement;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import java.util.Optional;

public class FlyCheck extends Check {
  public FlyCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.FLY);
  }

  public Optional<ViolationResult> check(Player player, double velocityY, boolean isOnGround, double deltaTime) {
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

    // Update air time
    if (!isOnGround) {
      data.incrementAirTime(deltaTime);
    } else {
      data.resetAirTime();
      return Optional.empty();
    }

    double maxAirtime = config.getDouble("max_airtime_seconds", 3.0);
    double hoverTolerance = config.getDouble("hover_tolerance", 0.1);

    // Check for hovering (low vertical velocity while airborne)
    if (data.getAirTime() > maxAirtime && Math.abs(velocityY) < hoverTolerance) {
      double severity = config.getDouble("severity_per_violation", 2.0);
      String details = String.format("Fly: Hovering for %.2fs with velocity %.3f",
          data.getAirTime(), velocityY);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }
}
