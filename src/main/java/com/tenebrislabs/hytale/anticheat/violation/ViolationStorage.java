package com.tenebrislabs.hytale.anticheat.violation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.hypixel.hytale.logger.HytaleLogger;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import javax.annotation.Nonnull;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Handles persistence of violation data to JSON files.
 * <p>
 * Violation files are stored in the plugin's data directory under {@code violations/},
 * with each file named by the player's UUID. Files older than the retention period
 * are automatically cleaned up.
 * </p>
 */
public class ViolationStorage {
  private final Path violationsDirectory;
  private final Gson gson;
  private final long retentionPeriodMs;
  private final HytaleLogger logger;

  /**
   * Creates a new ViolationStorage instance.
   *
   * @param dataDirectory the plugin's data directory
   * @param retentionDays number of days to retain violation files
   * @param logger logger for storage operations
   */
  public ViolationStorage(@Nonnull Path dataDirectory, int retentionDays, @Nonnull HytaleLogger logger) {
    this.violationsDirectory = dataDirectory.resolve("violations");
    this.gson = new GsonBuilder().setPrettyPrinting().create();
    this.retentionPeriodMs = retentionDays * 24L * 60L * 60L * 1000L;
    this.logger = logger;

    try {
      Files.createDirectories(violationsDirectory);
      logger.at(Level.INFO).log("Violation storage directory created: %s", violationsDirectory);
    } catch (IOException e) {
      logger.atSevere().withCause(e).log("Failed to create violations directory");
      throw new RuntimeException("Failed to create violations directory", e);
    }
  }

  public CompletableFuture<Void> save(UUID playerUuid, Map<CheckType, ViolationData> violations, int violationLevel) {
    return CompletableFuture.runAsync(() -> {
      File file = violationsDirectory.resolve(playerUuid.toString() + ".json").toFile();

      JsonObject root = new JsonObject();
      root.addProperty("uuid", playerUuid.toString());
      root.addProperty("violationLevel", violationLevel);
      root.addProperty("lastUpdated", System.currentTimeMillis());

      JsonObject violationsObj = new JsonObject();
      for (Map.Entry<CheckType, ViolationData> entry : violations.entrySet()) {
        ViolationData data = entry.getValue();
        if (data.getCount() > 0) {
          JsonObject violationData = new JsonObject();
          violationData.addProperty("count", data.getCount());
          violationData.addProperty("totalSeverity", data.getTotalSeverity());
          violationData.addProperty("firstViolation", data.getFirstViolation());
          violationData.addProperty("lastViolation", data.getLastViolation());

          JsonArray detailsArray = new JsonArray();
          for (String detail : data.getDetails()) {
            detailsArray.add(detail);
          }
          violationData.add("details", detailsArray);

          violationsObj.add(entry.getKey().name(), violationData);
        }
      }
      root.add("violations", violationsObj);

      try (FileWriter writer = new FileWriter(file)) {
        gson.toJson(root, writer);
      } catch (IOException e) {
        logger.atSevere().withCause(e).log("Failed to save violations for player %s", playerUuid);
      }
    });
  }

  public Map<CheckType, ViolationData> load(UUID playerUuid) {
    Map<CheckType, ViolationData> violations = new HashMap<>();
    File file = violationsDirectory.resolve(playerUuid.toString() + ".json").toFile();

    if (!file.exists()) {
      return violations;
    }

    try (FileReader reader = new FileReader(file)) {
      JsonObject root = gson.fromJson(reader, JsonObject.class);

      if (root.has("violations")) {
        JsonObject violationsObj = root.getAsJsonObject("violations");

        for (String checkTypeName : violationsObj.keySet()) {
          try {
            CheckType checkType = CheckType.valueOf(checkTypeName);
            JsonObject violationData = violationsObj.getAsJsonObject(checkTypeName);

            ViolationData data = new ViolationData(checkType);
            // Manually reconstruct the violation data
            if (violationData.has("count")) {
              int count = violationData.get("count").getAsInt();
              double severity = violationData.has("totalSeverity") ? violationData.get("totalSeverity").getAsDouble() : 0.0;

              // Load details array if present
              JsonArray detailsArray = violationData.has("details") ? violationData.getAsJsonArray("details") : new JsonArray();

              for (int i = 0; i < count; i++) {
                String detail = "";
                if (i < detailsArray.size()) {
                  detail = detailsArray.get(i).getAsString();
                }
                data.addViolation(severity / count, detail);
              }
            }

            violations.put(checkType, data);
          } catch (IllegalArgumentException e) {
            // Unknown check type, skip
          }
        }
      }
    } catch (IOException e) {
      logger.atSevere().withCause(e).log("Failed to load violations for player %s", playerUuid);
    }

    return violations;
  }

  public int loadViolationLevel(UUID playerUuid) {
    File file = violationsDirectory.resolve(playerUuid.toString() + ".json").toFile();

    if (!file.exists()) {
      return 0;
    }

    try (FileReader reader = new FileReader(file)) {
      JsonObject root = gson.fromJson(reader, JsonObject.class);
      if (root.has("violationLevel")) {
        return root.get("violationLevel").getAsInt();
      }
    } catch (IOException e) {
      logger.atSevere().withCause(e).log("Failed to load violation level for player %s", playerUuid);
    }

    return 0;
  }

  public void cleanupOldFiles() {
    File[] files = violationsDirectory.toFile().listFiles();
    if (files == null) {
      return;
    }

    long cutoffTime = System.currentTimeMillis() - retentionPeriodMs;

    for (File file : files) {
      if (file.lastModified() < cutoffTime) {
        file.delete();
      }
    }
  }
}
