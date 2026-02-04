package com.tenebrislabs.hytale.anticheat.checks.combat;

import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import com.tenebrislabs.hytale.anticheat.util.MovementUtil;
import java.util.Optional;

public class ReachCheck extends Check {
  public ReachCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.REACH);
  }

  public Optional<ViolationResult> check(Player attacker, Player target, int attackerPing) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    // Get positions from TransformComponent
    TransformComponent attackerTransform = EntityUtil.getTransformComponent(attacker);
    TransformComponent targetTransform = EntityUtil.getTransformComponent(target);

    Vector3d attackerPos = attackerTransform.getPosition();
    Vector3d targetPos = targetTransform.getPosition();

    // Calculate 3D distance
    double distance = MovementUtil.calculateDistance3D(
        attackerPos.x, attackerPos.y, attackerPos.z,
        targetPos.x, targetPos.y, targetPos.z
    );

    // Get max reach from config
    double maxReach = config.getDouble("max_reach_blocks", 6.0);

    // Apply latency compensation
    if (plugin.getConfig().isLatencyCompensationEnabled()) {
      int bufferPercentage = plugin.getConfig().getBufferPercentage();
      double pingFactor = Math.min(attackerPing / 1000.0, 0.5); // Cap at 500ms
      maxReach += (maxReach * bufferPercentage / 100.0) + (pingFactor * 1.5);
    }

    if (distance > maxReach) {
      PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(attacker));
      data.incrementConsecutiveReachViolations();

      int required = config.getInt("consecutive_violations_required", 2);
      if (data.getConsecutiveReachViolations() >= required) {
        double severity = config.getDouble("severity_per_violation", 2.0);
        String details = String.format("Reach: %.2f/%.2f blocks (ping: %dms)",
            distance, maxReach, attackerPing);

        log(attacker.getDisplayName() + " - " + details);

        data.resetConsecutiveReachViolations();
        return Optional.of(ViolationResult.of(severity, details));
      }
    } else {
      PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(attacker));
      data.resetConsecutiveReachViolations();
    }

    return Optional.empty();
  }
}
