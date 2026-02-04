package com.tenebrislabs.hytale.anticheat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

public class AntiCheatConfig {
  private boolean enabled;
  private boolean verboseLogging;
  private String alertPermissions;

  private JsonObject violationDecay;
  private JsonObject gracePeriods;
  private JsonObject latencyCompensation;
  private JsonObject enforcement;

  private final Map<CheckType, CheckConfig> checks;

  public AntiCheatConfig() {
    this.checks = new EnumMap<>(CheckType.class);
  }

  public static AntiCheatConfig load(Path configPath) throws IOException {
    Gson gson = new Gson();

    try (FileReader reader = new FileReader(configPath.toFile())) {
      JsonObject root = gson.fromJson(reader, JsonObject.class);

      AntiCheatConfig config = new AntiCheatConfig();
      config.enabled = root.has("enabled") && root.get("enabled").getAsBoolean();
      config.verboseLogging = root.has("verbose_logging") && root.get("verbose_logging").getAsBoolean();
      config.alertPermissions = root.has("alert_permissions") ? root.get("alert_permissions").getAsString() : "anticheat.alerts";

      config.violationDecay = root.has("violation_decay") ? root.getAsJsonObject("violation_decay") : new JsonObject();
      config.gracePeriods = root.has("grace_periods") ? root.getAsJsonObject("grace_periods") : new JsonObject();
      config.latencyCompensation = root.has("latency_compensation") ? root.getAsJsonObject("latency_compensation") : new JsonObject();
      config.enforcement = root.has("enforcement") ? root.getAsJsonObject("enforcement") : new JsonObject();

      if (root.has("checks")) {
        JsonObject checksObj = root.getAsJsonObject("checks");

        for (CheckType checkType : CheckType.values()) {
          if (checksObj.has(checkType.name())) {
            JsonObject checkData = checksObj.getAsJsonObject(checkType.name());
            boolean checkEnabled = checkData.has("enabled") && checkData.get("enabled").getAsBoolean();
            config.checks.put(checkType, new CheckConfig(checkEnabled, checkData));
          } else {
            // Default to disabled if not in config
            config.checks.put(checkType, new CheckConfig(false, new JsonObject()));
          }
        }
      }

      return config;
    }
  }

  public boolean isEnabled() {
    return enabled;
  }

  public boolean isVerboseLogging() {
    return verboseLogging;
  }

  public String getAlertPermissions() {
    return alertPermissions;
  }

  public CheckConfig getCheckConfig(CheckType checkType) {
    return checks.getOrDefault(checkType, new CheckConfig(false, new JsonObject()));
  }

  public int getWarningThreshold() {
    if (enforcement.has("warning_threshold")) {
      return enforcement.get("warning_threshold").getAsInt();
    }
    return 5;
  }

  public int getAlertThreshold() {
    if (enforcement.has("alert_threshold")) {
      return enforcement.get("alert_threshold").getAsInt();
    }
    return 15;
  }

  public String getWarningMessage() {
    if (enforcement.has("warning_message")) {
      return enforcement.get("warning_message").getAsString();
    }
    return "[AntiCheat] Warning: Suspicious behavior detected. Please play fairly.";
  }

  public String getAlertFormat() {
    if (enforcement.has("alert_format")) {
      return enforcement.get("alert_format").getAsString();
    }
    return "[AntiCheat] ALERT: {player} flagged for {check} ({violations} violations)";
  }

  public boolean isViolationDecayEnabled() {
    return violationDecay.has("enabled") && violationDecay.get("enabled").getAsBoolean();
  }

  public int getDecayIntervalMinutes() {
    if (violationDecay.has("interval_minutes")) {
      return violationDecay.get("interval_minutes").getAsInt();
    }
    return 5;
  }

  public int getDecayPercentage() {
    if (violationDecay.has("decay_percentage")) {
      return violationDecay.get("decay_percentage").getAsInt();
    }
    return 50;
  }

  public int getSpawnGraceSeconds() {
    if (gracePeriods.has("spawn_seconds")) {
      return gracePeriods.get("spawn_seconds").getAsInt();
    }
    return 3;
  }

  public int getTeleportGraceSeconds() {
    if (gracePeriods.has("teleport_seconds")) {
      return gracePeriods.get("teleport_seconds").getAsInt();
    }
    return 10;
  }

  public boolean isLatencyCompensationEnabled() {
    return latencyCompensation.has("enabled") && latencyCompensation.get("enabled").getAsBoolean();
  }

  public int getMaxPingMs() {
    if (latencyCompensation.has("max_ping_ms")) {
      return latencyCompensation.get("max_ping_ms").getAsInt();
    }
    return 500;
  }

  public int getBufferPercentage() {
    if (latencyCompensation.has("buffer_percentage")) {
      return latencyCompensation.get("buffer_percentage").getAsInt();
    }
    return 20;
  }

  /**
   * Create a default configuration with all checks enabled and moderate settings.
   */
  public static AntiCheatConfig createDefault() {
    AntiCheatConfig config = new AntiCheatConfig();
    config.enabled = true;
    config.verboseLogging = false;
    config.alertPermissions = "anticheat.alerts";

    // Violation decay settings
    config.violationDecay = new JsonObject();
    config.violationDecay.addProperty("enabled", true);
    config.violationDecay.addProperty("interval_minutes", 5);
    config.violationDecay.addProperty("decay_percentage", 50);

    // Grace periods
    config.gracePeriods = new JsonObject();
    config.gracePeriods.addProperty("spawn_seconds", 3);
    config.gracePeriods.addProperty("teleport_seconds", 10);

    // Latency compensation
    config.latencyCompensation = new JsonObject();
    config.latencyCompensation.addProperty("enabled", true);
    config.latencyCompensation.addProperty("max_ping_ms", 500);
    config.latencyCompensation.addProperty("buffer_percentage", 20);

    // Enforcement settings
    config.enforcement = new JsonObject();
    config.enforcement.addProperty("warning_threshold", 5);
    config.enforcement.addProperty("alert_threshold", 15);
    config.enforcement.addProperty("warning_message", "[AntiCheat] Warning: Suspicious behavior detected. Please play fairly.");
    config.enforcement.addProperty("alert_format", "[AntiCheat] ALERT: {player} flagged for {check} ({violations} violations)");

    // Enable all checks with default settings
    for (CheckType checkType : CheckType.values()) {
      JsonObject checkData = new JsonObject();
      // Disable NoFall and Velocity for now (need more tuning)
      boolean enabled = (checkType != CheckType.NOFALL && checkType != CheckType.VELOCITY);
      checkData.addProperty("enabled", enabled);

      // Add type-specific defaults
      switch (checkType) {
        case SPEED:
          checkData.addProperty("max_speed_multiplier", 1.2);
          checkData.addProperty("consecutive_violations_required", 3);
          checkData.addProperty("severity_per_violation", 2.0);
          break;
        case FLY:
          checkData.addProperty("max_air_ticks", 60);
          checkData.addProperty("severity_per_violation", 3.0);
          break;
        case REACH:
          checkData.addProperty("max_reach_blocks", 6.0);
          checkData.addProperty("consecutive_violations_required", 2);
          checkData.addProperty("severity_per_violation", 2.0);
          break;
        case NUKER:
          checkData.addProperty("max_blocks_per_second", 5);
          checkData.addProperty("severity_per_violation", 2.5);
          break;
        case SCAFFOLD:
          checkData.addProperty("max_placements_per_second", 10);
          checkData.addProperty("severity_per_violation", 2.0);
          break;
        default:
          checkData.addProperty("severity_per_violation", 1.5);
          break;
      }

      config.checks.put(checkType, new CheckConfig(true, checkData));
    }

    return config;
  }

  /**
   * Save configuration to file.
   */
  public static void save(AntiCheatConfig config, Path configPath) throws IOException {
    Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // Ensure parent directory exists
    Path parentDir = configPath.getParent();
    if (parentDir != null && !parentDir.toFile().exists()) {
      parentDir.toFile().mkdirs();
    }

    JsonObject root = new JsonObject();
    root.addProperty("enabled", config.enabled);
    root.addProperty("verbose_logging", config.verboseLogging);
    root.addProperty("alert_permissions", config.alertPermissions);

    root.add("violation_decay", config.violationDecay);
    root.add("grace_periods", config.gracePeriods);
    root.add("latency_compensation", config.latencyCompensation);
    root.add("enforcement", config.enforcement);

    JsonObject checksObj = new JsonObject();
    for (Map.Entry<CheckType, CheckConfig> entry : config.checks.entrySet()) {
      checksObj.add(entry.getKey().name(), entry.getValue().getData());
    }
    root.add("checks", checksObj);

    try (FileWriter writer = new FileWriter(configPath.toFile())) {
      gson.toJson(root, writer);
    }
  }
}
