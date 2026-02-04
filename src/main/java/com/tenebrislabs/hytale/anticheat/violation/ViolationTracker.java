package com.tenebrislabs.hytale.anticheat.violation;

import com.hypixel.hytale.logger.HytaleLogger;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.config.AntiCheatConfig;
import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Tracks violations for all players and manages violation-related actions.
 * <p>
 * The tracker maintains in-memory violation data and coordinates with
 * {@link ViolationStorage} for persistence. Violations accumulate over time
 * and can trigger warnings or alerts based on configured thresholds.
 * </p>
 */
public class ViolationTracker {
  private final Map<UUID, Map<CheckType, ViolationData>> violations;
  private final Map<UUID, Integer> violationLevels;
  private final ViolationStorage storage;
  private final AntiCheatConfig config;
  private final HytaleLogger logger;

  /**
   * Creates a new ViolationTracker instance.
   *
   * @param storage the violation storage for persistence
   * @param config the anticheat configuration
   * @param logger logger for tracking operations
   */
  public ViolationTracker(@Nonnull ViolationStorage storage, @Nonnull AntiCheatConfig config, @Nonnull HytaleLogger logger) {
    this.violations = new HashMap<>();
    this.violationLevels = new HashMap<>();
    this.storage = storage;
    this.config = config;
    this.logger = logger;
  }

  public void addViolation(UUID playerUuid, CheckType checkType, double severity, String details) {
    violations.computeIfAbsent(playerUuid, k -> {
      Map<CheckType, ViolationData> loaded = storage.load(k);
      if (loaded.isEmpty()) {
        return createNewViolationMap();
      }
      return loaded;
    });

    violationLevels.computeIfAbsent(playerUuid, k -> storage.loadViolationLevel(k));

    Map<CheckType, ViolationData> playerViolations = violations.get(playerUuid);
    ViolationData data = playerViolations.get(checkType);
    data.addViolation(severity, details);

    violationLevels.merge(playerUuid, 1, Integer::sum);

    // Async save (debounced in practice by the storage implementation)
    storage.save(playerUuid, playerViolations, violationLevels.get(playerUuid));
  }

  public ViolationData getViolations(UUID playerUuid, CheckType checkType) {
    violations.computeIfAbsent(playerUuid, k -> {
      Map<CheckType, ViolationData> loaded = storage.load(k);
      if (loaded.isEmpty()) {
        return createNewViolationMap();
      }
      return loaded;
    });

    return violations.get(playerUuid).get(checkType);
  }

  public Map<CheckType, ViolationData> getAllViolations(UUID playerUuid) {
    violations.computeIfAbsent(playerUuid, k -> {
      Map<CheckType, ViolationData> loaded = storage.load(k);
      if (loaded.isEmpty()) {
        return createNewViolationMap();
      }
      return loaded;
    });

    return new HashMap<>(violations.get(playerUuid));
  }

  public int getViolationLevel(UUID playerUuid) {
    return violationLevels.getOrDefault(playerUuid, 0);
  }

  public void resetViolations(UUID playerUuid) {
    violations.computeIfAbsent(playerUuid, k -> createNewViolationMap());
    Map<CheckType, ViolationData> playerViolations = violations.get(playerUuid);

    for (ViolationData data : playerViolations.values()) {
      data.reset();
    }

    violationLevels.put(playerUuid, 0);
    storage.save(playerUuid, playerViolations, 0);
  }

  public void resetViolations(UUID playerUuid, CheckType checkType) {
    violations.computeIfAbsent(playerUuid, k -> createNewViolationMap());
    Map<CheckType, ViolationData> playerViolations = violations.get(playerUuid);

    ViolationData data = playerViolations.get(checkType);
    int oldCount = data.getCount();
    data.reset();

    int currentLevel = violationLevels.getOrDefault(playerUuid, 0);
    violationLevels.put(playerUuid, Math.max(0, currentLevel - oldCount));

    storage.save(playerUuid, playerViolations, violationLevels.get(playerUuid));
  }

  public ViolationAction shouldTakeAction(UUID playerUuid, CheckType checkType) {
    int level = getViolationLevel(playerUuid);

    if (level >= config.getAlertThreshold()) {
      return ViolationAction.ALERT;
    } else if (level >= config.getWarningThreshold()) {
      return ViolationAction.WARNING;
    }

    return ViolationAction.NONE;
  }

  public void decayViolations() {
    if (!config.isViolationDecayEnabled()) {
      return;
    }

    double decayPercentage = config.getDecayPercentage();

    for (Map.Entry<UUID, Map<CheckType, ViolationData>> entry : violations.entrySet()) {
      UUID playerUuid = entry.getKey();
      Map<CheckType, ViolationData> playerViolations = entry.getValue();

      int totalDecayed = 0;
      for (ViolationData data : playerViolations.values()) {
        int beforeCount = data.getCount();
        data.decay(decayPercentage);
        int afterCount = data.getCount();
        totalDecayed += (beforeCount - afterCount);
      }

      if (totalDecayed > 0) {
        int currentLevel = violationLevels.getOrDefault(playerUuid, 0);
        violationLevels.put(playerUuid, Math.max(0, currentLevel - totalDecayed));
        storage.save(playerUuid, playerViolations, violationLevels.get(playerUuid));
      }
    }
  }

  public void saveAll() {
    for (Map.Entry<UUID, Map<CheckType, ViolationData>> entry : violations.entrySet()) {
      UUID playerUuid = entry.getKey();
      int level = violationLevels.getOrDefault(playerUuid, 0);
      storage.save(playerUuid, entry.getValue(), level);
    }
  }

  public void cleanup(UUID playerUuid) {
    // Don't remove from violations map, keep in memory for session
    // Just ensure it's saved
    if (violations.containsKey(playerUuid)) {
      int level = violationLevels.getOrDefault(playerUuid, 0);
      storage.save(playerUuid, violations.get(playerUuid), level);
    }
  }

  private Map<CheckType, ViolationData> createNewViolationMap() {
    Map<CheckType, ViolationData> map = new HashMap<>();
    for (CheckType checkType : CheckType.values()) {
      map.put(checkType, new ViolationData(checkType));
    }
    return map;
  }
}
