package com.tenebrislabs.hytale.anticheat.checks;

import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.config.CheckConfig;
import java.util.Optional;

public abstract class Check {
  protected final HytaleAntiCheatPlugin plugin;
  protected final String name;
  protected final CheckType checkType;
  protected final CheckConfig config;

  public Check(HytaleAntiCheatPlugin plugin, CheckType checkType) {
    this.plugin = plugin;
    this.checkType = checkType;
    this.name = checkType.getDisplayName();
    this.config = plugin.getConfig().getCheckConfig(checkType);
  }

  public boolean isEnabled() {
    return config.isEnabled();
  }

  public CheckType getCheckType() {
    return checkType;
  }

  public String getName() {
    return name;
  }

  public CheckConfig getConfig() {
    return config;
  }

  public double getThreshold(String key, double defaultValue) {
    return config.getDouble(key, defaultValue);
  }

  public int getThreshold(String key, int defaultValue) {
    return config.getInt(key, defaultValue);
  }

  protected void log(String message) {
    if (plugin.getConfig().isVerboseLogging()) {
      plugin.getLogger().at(java.util.logging.Level.INFO).log("[" + name + "] " + message);
    }
  }
}
