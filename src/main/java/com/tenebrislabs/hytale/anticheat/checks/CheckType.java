package com.tenebrislabs.hytale.anticheat.checks;

public enum CheckType {
  SPEED("Speed"),
  FLY("Fly"),
  VELOCITY("Velocity"),
  NOFALL("NoFall"),
  KILLAURA("KillAura"),
  REACH("Reach"),
  AUTOCLICKER("AutoClicker"),
  NUKER("Nuker"),
  FASTBREAK("FastBreak"),
  SCAFFOLD("Scaffold");

  private final String displayName;

  CheckType(String displayName) {
    this.displayName = displayName;
  }

  public String getDisplayName() {
    return displayName;
  }

  @Override
  public String toString() {
    return displayName;
  }
}
