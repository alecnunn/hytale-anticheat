package com.tenebrislabs.hytale.anticheat.config;

import com.google.gson.JsonObject;

public class CheckConfig {
  private boolean enabled;
  private final JsonObject parameters;

  public CheckConfig(boolean enabled, JsonObject parameters) {
    this.enabled = enabled;
    this.parameters = parameters;
  }

  public boolean isEnabled() {
    return enabled;
  }

  /**
   * Sets the enabled state for this check (runtime toggling).
   *
   * @param enabled the new enabled state
   */
  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public double getDouble(String key, double defaultValue) {
    if (parameters == null || !parameters.has(key)) {
      return defaultValue;
    }
    return parameters.get(key).getAsDouble();
  }

  public int getInt(String key, int defaultValue) {
    if (parameters == null || !parameters.has(key)) {
      return defaultValue;
    }
    return parameters.get(key).getAsInt();
  }

  public String getString(String key, String defaultValue) {
    if (parameters == null || !parameters.has(key)) {
      return defaultValue;
    }
    return parameters.get(key).getAsString();
  }

  public boolean getBoolean(String key, boolean defaultValue) {
    if (parameters == null || !parameters.has(key)) {
      return defaultValue;
    }
    return parameters.get(key).getAsBoolean();
  }

  public JsonObject getParameters() {
    return parameters;
  }

  /**
   * Get the check configuration as a JsonObject for serialization.
   */
  public JsonObject getData() {
    JsonObject data = new JsonObject();
    data.addProperty("enabled", enabled);

    // Merge parameters into the data object
    if (parameters != null) {
      for (String key : parameters.keySet()) {
        data.add(key, parameters.get(key));
      }
    }

    return data;
  }
}
