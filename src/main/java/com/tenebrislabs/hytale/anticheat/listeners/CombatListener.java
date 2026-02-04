package com.tenebrislabs.hytale.anticheat.listeners;

import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.ViolationResult;
import com.tenebrislabs.hytale.anticheat.checks.combat.*;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.util.AlertUtil;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import com.tenebrislabs.hytale.anticheat.util.MessageUtil;
import com.tenebrislabs.hytale.anticheat.violation.ViolationAction;
import java.util.Optional;

public class CombatListener {
  private final HytaleAntiCheatPlugin plugin;
  private final ReachCheck reachCheck;
  private final KillAuraCheck killAuraCheck;
  private final AutoClickerCheck autoClickerCheck;

  public CombatListener(HytaleAntiCheatPlugin plugin) {
    this.plugin = plugin;
    this.reachCheck = (ReachCheck) plugin.getCheck(CheckType.REACH);
    this.killAuraCheck = (KillAuraCheck) plugin.getCheck(CheckType.KILLAURA);
    this.autoClickerCheck = (AutoClickerCheck) plugin.getCheck(CheckType.AUTOCLICKER);
  }

  public void onPlayerAttack(Player attacker, Player target, int attackerPing) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(attacker));
    long now = System.currentTimeMillis();
    data.setLastAttackTime(now);
    data.addClickTiming(now);

    // Reach check
    if (reachCheck.isEnabled()) {
      Optional<ViolationResult> reachResult = reachCheck.check(attacker, target, attackerPing);
      reachResult.ifPresent(result -> handleViolation(attacker, CheckType.REACH, result));
    }

    // KillAura attack rate check
    if (killAuraCheck.isEnabled()) {
      Optional<ViolationResult> killAuraResult = killAuraCheck.checkAttackRate(attacker);
      killAuraResult.ifPresent(result -> handleViolation(attacker, CheckType.KILLAURA, result));
    }

    // AutoClicker check
    if (autoClickerCheck.isEnabled()) {
      Optional<ViolationResult> autoClickerResult = autoClickerCheck.check(attacker);
      autoClickerResult.ifPresent(result -> handleViolation(attacker, CheckType.AUTOCLICKER, result));
    }

  }

  public void onPlayerRotation(Player player, double rotationDelta) {
    if (killAuraCheck.isEnabled()) {
      Optional<ViolationResult> result = killAuraCheck.checkRotationSpeed(player, rotationDelta);
      result.ifPresent(violation -> handleViolation(player, CheckType.KILLAURA, violation));
    }
  }

  public void onMultiTargetAttack(Player player, int targetCount, long timeWindow) {
    if (killAuraCheck.isEnabled()) {
      Optional<ViolationResult> result = killAuraCheck.checkMultiTarget(player, targetCount, timeWindow);
      result.ifPresent(violation -> handleViolation(player, CheckType.KILLAURA, violation));
    }
  }

  public void onMouseClick(Player player) {
    PlayerData data = plugin.getPlayerData(EntityUtil.getUuid(player));
    data.addClickTiming(System.currentTimeMillis());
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
