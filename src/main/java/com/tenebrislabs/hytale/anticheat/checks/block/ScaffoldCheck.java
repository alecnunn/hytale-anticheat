package com.tenebrislabs.hytale.anticheat.checks.block;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import java.util.Optional;

public class ScaffoldCheck extends Check {
  public ScaffoldCheck(HytaleAntiCheatPlugin plugin) {
    super(plugin, CheckType.SCAFFOLD);
  }

  public Optional<ViolationResult> checkPlacementRate(Player player) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    long now = System.currentTimeMillis();
    long timeSinceLastPlace = now - data.getLastBlockPlaceTime();

    if (timeSinceLastPlace == 0) {
      return Optional.empty(); // First placement
    }

    double maxPlacementRate = config.getDouble("max_placement_rate", 10.0);
    double minIntervalMs = 1000.0 / maxPlacementRate;

    if (timeSinceLastPlace < minIntervalMs) {
      double severity = config.getDouble("severity_per_violation", 2.0);
      String details = String.format("Scaffold: Placing blocks too fast (%.0fms interval, min: %.0fms)",
          (double) timeSinceLastPlace, minIntervalMs);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    return Optional.empty();
  }

  public Optional<ViolationResult> checkRotation(Player player, double rotationDelta, double blockX,
                                                   double blockY, double blockZ, double playerX,
                                                   double playerY, double playerZ) {
    if (!isEnabled()) {
      return Optional.empty();
    }

    // Check for rotation snap (instant large rotation)
    double snapThreshold = config.getDouble("rotation_snap_threshold", 160.0);

    if (rotationDelta > snapThreshold) {
      double severity = config.getDouble("severity_per_violation", 2.0);
      String details = String.format("Scaffold: Rotation snap (%.1f° in one tick)",
          rotationDelta);

      log(player.getDisplayName() + " - " + details);

      return Optional.of(ViolationResult.of(severity, details));
    }

    // Check if player is looking at the block they placed
    // Calculate the angle between player look direction and block direction
    double dx = blockX - playerX;
    double dy = blockY - playerY;
    double dz = blockZ - playerZ;

    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
    if (distance < 0.1) {
      return Optional.empty(); // Too close to check
    }

    // Get player's actual look direction from head rotation
    try {
      Ref<EntityStore> ref = player.getReference();
      Store<EntityStore> store = ref.getStore();
      HeadRotation headRotation = store.getComponent(ref, HeadRotation.getComponentType());

      if (headRotation != null) {
        // Get the direction vector the player is looking
        Vector3d lookDirection = headRotation.getDirection();

        // Normalize the block direction vector
        Vector3d blockDirection = new Vector3d(dx / distance, dy / distance, dz / distance);

        // Calculate dot product to get angle between vectors
        // dot = |a| * |b| * cos(angle), since both are normalized: dot = cos(angle)
        double dotProduct = lookDirection.getX() * blockDirection.getX() +
                           lookDirection.getY() * blockDirection.getY() +
                           lookDirection.getZ() * blockDirection.getZ();

        // Convert to angle in degrees
        double angleInDegrees = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dotProduct))));

        // Check if angle is too large (not looking at block)
        double maxAngle = config.getDouble("max_look_angle", 90.0);
        if (angleInDegrees > maxAngle) {
          double severity = config.getDouble("severity_per_violation", 1.5);
          String details = String.format("Scaffold: Placing block without looking (angle: %.1f°, max: %.1f°)",
              angleInDegrees, maxAngle);

          log(player.getDisplayName() + " - " + details);

          return Optional.of(ViolationResult.of(severity, details));
        }
      }
    } catch (Exception e) {
      plugin.getLogger().atWarning().log("Failed to check look direction for scaffold: %s", e.getMessage());
    }

    return Optional.empty();
  }
}
