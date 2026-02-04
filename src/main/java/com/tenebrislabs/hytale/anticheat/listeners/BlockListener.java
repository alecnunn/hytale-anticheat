package com.tenebrislabs.hytale.anticheat.listeners;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.checks.block.*;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.AlertUtil;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import com.tenebrislabs.hytale.anticheat.util.MessageUtil;
import com.tenebrislabs.hytale.anticheat.violation.ViolationAction;
import java.util.Optional;

public class BlockListener {
  private final HytaleAntiCheatPlugin plugin;
  private final NukerCheck nukerCheck;
  private final FastBreakCheck fastBreakCheck;
  private final ScaffoldCheck scaffoldCheck;

  public BlockListener(HytaleAntiCheatPlugin plugin) {
    this.plugin = plugin;
    this.nukerCheck = (NukerCheck) plugin.getCheck(CheckType.NUKER);
    this.fastBreakCheck = (FastBreakCheck) plugin.getCheck(CheckType.FASTBREAK);
    this.scaffoldCheck = (ScaffoldCheck) plugin.getCheck(CheckType.SCAFFOLD);
  }

  /**
   * Called when a player breaks a block (simplified version without timing info).
   * @param player The player who broke the block
   */
  public void onBlockBreak(Player player) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    long currentTime = System.currentTimeMillis();

    // Calculate time since last break for rate check
    long timeSinceLastBreak = currentTime - data.getLastBlockBreakTime();
    data.setLastBlockBreakTime(currentTime);

    // Nuker check (rapid block breaking)
    if (nukerCheck.isEnabled()) {
      Optional<ViolationResult> nukerResult = nukerCheck.check(player);
      nukerResult.ifPresent(result -> handleViolation(player, CheckType.NUKER, result));
    }
  }

  /**
   * Called when a player places a block.
   * @param player The player who placed the block
   * @param targetBlock The block position where placement occurred
   */
  public void onBlockPlace(Player player, Vector3i targetBlock) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    data.setLastBlockPlaceTime(System.currentTimeMillis());

    // Get player position for rotation check
    TransformComponent transform = EntityUtil.getTransformComponent(player);
    double playerX = transform.getPosition().x;
    double playerY = transform.getPosition().y;
    double playerZ = transform.getPosition().z;

    // Scaffold placement rate check
    if (scaffoldCheck.isEnabled()) {
      Optional<ViolationResult> rateResult = scaffoldCheck.checkPlacementRate(player);
      rateResult.ifPresent(result -> handleViolation(player, CheckType.SCAFFOLD, result));

      // Calculate rotation delta from player head rotation
      double rotationDelta = 0;
      try {
        Ref<EntityStore> ref = player.getReference();
        Store<EntityStore> store = ref.getStore();
        HeadRotation headRotation = store.getComponent(ref, HeadRotation.getComponentType());

        if (headRotation != null) {
          Vector3f currentRotation = headRotation.getRotation();
          Vector3f lastRotation = data.getLastHeadRotation();

          if (lastRotation != null) {
            // Calculate angular difference (yaw and pitch)
            float yawDelta = Math.abs(currentRotation.getYaw() - lastRotation.getYaw());
            float pitchDelta = Math.abs(currentRotation.getPitch() - lastRotation.getPitch());
            rotationDelta = Math.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
          }

          // Store current rotation for next check
          data.setLastHeadRotation(currentRotation.getYaw(), currentRotation.getPitch(), currentRotation.getRoll());
        }
      } catch (Exception e) {
        plugin.getLogger().atWarning().log("Failed to get head rotation for scaffold check");
      }

      Optional<ViolationResult> rotationResult = scaffoldCheck.checkRotation(player, rotationDelta,
          targetBlock.x, targetBlock.y, targetBlock.z, playerX, playerY, playerZ);
      rotationResult.ifPresent(result -> handleViolation(player, CheckType.SCAFFOLD, result));
    }
  }

  /**
   * Called when a player damages a block (mining in progress).
   * @param player The player damaging the block
   * @param targetBlock The block being damaged
   */
  public void onBlockDamage(Player player, Vector3i targetBlock) {
    // Track block damage for fastbreak detection
    // This could be used to measure actual break times if we track start/end of damage
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    // Store damage start time for future fastbreak implementation
  }

  public void onBlockBreak(Player player, double expectedBreakTime, double actualBreakTime) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    data.setLastBlockBreakTime(System.currentTimeMillis());

    // Nuker check
    if (nukerCheck.isEnabled()) {
      Optional<ViolationResult> nukerResult = nukerCheck.check(player);
      nukerResult.ifPresent(result -> handleViolation(player, CheckType.NUKER, result));
    }

    // FastBreak check
    if (fastBreakCheck.isEnabled()) {
      Optional<ViolationResult> fastBreakResult = fastBreakCheck.check(player, expectedBreakTime, actualBreakTime);
      fastBreakResult.ifPresent(result -> handleViolation(player, CheckType.FASTBREAK, result));
    }
  }

  public void onBlockBreak(Player player, Vector3i blockPosition, String blockType,
                            double expectedBreakTime, double actualBreakTime) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    data.setLastBlockBreakTime(System.currentTimeMillis());

    // Get player position
    TransformComponent transform = EntityUtil.getTransformComponent(player);
    com.hypixel.hytale.math.vector.Vector3d playerPosition = transform.getPosition();

    // Nuker check
    if (nukerCheck.isEnabled()) {
      Optional<ViolationResult> nukerResult = nukerCheck.check(player);
      nukerResult.ifPresent(result -> handleViolation(player, CheckType.NUKER, result));
    }

    // FastBreak check
    if (fastBreakCheck.isEnabled()) {
      Optional<ViolationResult> fastBreakResult = fastBreakCheck.check(player, expectedBreakTime, actualBreakTime);
      fastBreakResult.ifPresent(result -> handleViolation(player, CheckType.FASTBREAK, result));
    }

  }

  public void onBlockPlace(Player player, double blockX, double blockY, double blockZ,
                            double playerX, double playerY, double playerZ,
                            double rotationDelta) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    data.setLastBlockPlaceTime(System.currentTimeMillis());

    // Scaffold placement rate check
    if (scaffoldCheck.isEnabled()) {
      Optional<ViolationResult> rateResult = scaffoldCheck.checkPlacementRate(player);
      rateResult.ifPresent(result -> handleViolation(player, CheckType.SCAFFOLD, result));

      // Scaffold rotation check
      Optional<ViolationResult> rotationResult = scaffoldCheck.checkRotation(player, rotationDelta,
          blockX, blockY, blockZ, playerX, playerY, playerZ);
      rotationResult.ifPresent(result -> handleViolation(player, CheckType.SCAFFOLD, result));
    }
  }

  private void handleViolation(Player player, CheckType checkType, ViolationResult result) {
    plugin.getViolationTracker().addViolation(EntityUtil.getUuid(player), checkType, result.severity(), result.details());

    int violationLevel = plugin.getViolationTracker().getViolationLevel(EntityUtil.getUuid(player));
    ViolationAction action = plugin.getViolationTracker().shouldTakeAction(EntityUtil.getUuid(player), checkType);

    switch (action) {
      case WARNING:
        sendWarning(player);
        break;
      case ALERT:
        sendAlert(player, checkType, result.details(), violationLevel);
        break;
      default:
        // No action needed
        break;
    }
  }

  private void sendWarning(Player player) {
    String warning = plugin.getConfig().getWarningMessage();
    MessageUtil.sendMessage(player, warning);
    plugin.getLogger().at(java.util.logging.Level.WARNING).log("Warning sent to " + player.getDisplayName());
  }

  private void sendAlert(Player player, CheckType checkType, String details, int violationLevel) {
    String alert = AlertUtil.formatAdminAlert(player.getDisplayName(), checkType, violationLevel);
    String fullAlert = alert + " - " + details;

    // Broadcast to all players with anticheat.alerts permission
    MessageUtil.broadcast(fullAlert, "anticheat.alerts");

    plugin.getLogger().at(java.util.logging.Level.WARNING).log(fullAlert);
  }
}
