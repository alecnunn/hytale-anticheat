package com.tenebrislabs.hytale.anticheat.listeners;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.checks.movement.*;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.AlertUtil;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import com.tenebrislabs.hytale.anticheat.util.MessageUtil;
import com.tenebrislabs.hytale.anticheat.violation.ViolationAction;
import java.util.Optional;

public class MovementListener {
  private final HytaleAntiCheatPlugin plugin;
  private final SpeedCheck speedCheck;
  private final FlyCheck flyCheck;
  private final VelocityCheck velocityCheck;
  private final NoFallCheck noFallCheck;

  public MovementListener(HytaleAntiCheatPlugin plugin) {
    this.plugin = plugin;
    this.speedCheck = (SpeedCheck) plugin.getCheck(CheckType.SPEED);
    this.flyCheck = (FlyCheck) plugin.getCheck(CheckType.FLY);
    this.velocityCheck = (VelocityCheck) plugin.getCheck(CheckType.VELOCITY);
    this.noFallCheck = (NoFallCheck) plugin.getCheck(CheckType.NOFALL);
  }

  /**
   * Check player movement. Called every tick by the scheduled task.
   * @param player The player to check
   */
  public void checkMovement(Player player) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));

    // Get current position
    TransformComponent transform = EntityUtil.getTransformComponent(player);
    Vector3d currentPos = transform.getPosition();

    // Get previous position from player data
    Vector3d previousPos = data.getLastPosition();
    if (previousPos == null) {
      // First time tracking this player, just store position
      data.setLastPosition(currentPos.x, currentPos.y, currentPos.z);
      return;
    }

    // Calculate delta time (50ms = 0.05 seconds)
    double deltaTime = 0.05;

    // Check if player has moved
    if (currentPos.x == previousPos.x && currentPos.y == previousPos.y && currentPos.z == previousPos.z) {
      // No movement, skip checks
      return;
    }

    // Get actual velocity from Velocity component
    Ref<EntityStore> ref = player.getReference();
    Store<EntityStore> store = ref.getStore();
    Velocity velocityComponent = store.getComponent(ref, Velocity.getComponentType());

    double velocityX = velocityComponent != null ? velocityComponent.getX() : 0;
    double velocityY = velocityComponent != null ? velocityComponent.getY() : 0;
    double velocityZ = velocityComponent != null ? velocityComponent.getZ() : 0;

    double verticalDistance = Math.abs(currentPos.y - previousPos.y);

    // Improved ground detection:
    // - If not moving vertically much (< 0.1 blocks) = likely on ground
    // - If moving upward = just jumped, not on ground yet
    // - If just started falling = not on ground
    boolean wasOnGround = data.isWasOnGround();
    boolean isOnGround = verticalDistance < 0.1 || (velocityY > -0.5 && velocityY < 0.5 && verticalDistance < 0.2);

    // Call movement check handler with actual velocity components
    onPlayerMove(player,
        previousPos.x, previousPos.y, previousPos.z,
        currentPos.x, currentPos.y, currentPos.z,
        velocityX, velocityY, velocityZ,
        wasOnGround, isOnGround,
        deltaTime);

    // Update stored position and state
    data.setLastPosition(currentPos.x, currentPos.y, currentPos.z);
    data.setWasOnGround(isOnGround);
  }

  public void onPlayerMove(Player player, double oldX, double oldY, double oldZ,
                            double newX, double newY, double newZ,
                            double velocityX, double velocityY, double velocityZ,
                            boolean wasOnGround, boolean isOnGround,
                            double deltaTime) {

    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    data.setLastMovementTime(System.currentTimeMillis());
    data.addPositionSample(newX, newY, newZ, System.currentTimeMillis());

    // Speed check
    if (speedCheck.isEnabled()) {
      Optional<ViolationResult> speedResult = speedCheck.check(player, oldX, oldZ, newX, newZ, deltaTime);
      speedResult.ifPresent(result -> handleViolation(player, CheckType.SPEED, result));
    }

    // Fly check
    if (flyCheck.isEnabled()) {
      Optional<ViolationResult> flyResult = flyCheck.check(player, velocityY, isOnGround, deltaTime);
      flyResult.ifPresent(result -> handleViolation(player, CheckType.FLY, result));
    }

    // NoFall check
    if (noFallCheck.isEnabled()) {
      Optional<ViolationResult> noFallResult = noFallCheck.check(player, oldY, newY, velocityY, wasOnGround, isOnGround);
      noFallResult.ifPresent(result -> handleViolation(player, CheckType.NOFALL, result));
    }
  }

  public void onVelocityUpdate(Player player, double clientVelocityX, double clientVelocityY,
                                 double clientVelocityZ, double serverVelocityX,
                                 double serverVelocityY, double serverVelocityZ) {
    if (velocityCheck.isEnabled()) {
      Optional<ViolationResult> result = velocityCheck.check(player, clientVelocityX, clientVelocityY,
          clientVelocityZ, serverVelocityX, serverVelocityY, serverVelocityZ);
      result.ifPresent(violation -> handleViolation(player, CheckType.VELOCITY, violation));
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
