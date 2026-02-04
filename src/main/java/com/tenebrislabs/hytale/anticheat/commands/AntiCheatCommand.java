package com.tenebrislabs.hytale.anticheat.commands;

import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;

/**
 * Main command for anticheat management.
 * <p>
 * Provides subcommands for viewing status, managing violations, and configuring checks.
 * Can be invoked with {@code /anticheat} or the shorter alias {@code /ac}.
 * </p>
 * <p>
 * Base permission: {@code tenebrislabs.anticheat.command}
 * <br>Each subcommand has its own specific permission requirement.
 * </p>
 */
public class AntiCheatCommand extends AbstractCommandCollection {

  /**
   * Creates a new AntiCheatCommand with all subcommands registered.
   *
   * @param plugin the anticheat plugin instance
   */
  public AntiCheatCommand(HytaleAntiCheatPlugin plugin) {
    super("anticheat", "Anticheat management commands");
    this.requirePermission(com.tenebrislabs.hytale.anticheat.Permissions.COMMAND_BASE);
    this.addAliases("ac"); // Shortcut: /ac

    // Register subcommands
    this.addSubCommand(new StatusSubCommand(plugin));
    this.addSubCommand(new ViolationsSubCommand(plugin));
    this.addSubCommand(new ResetSubCommand(plugin));
    this.addSubCommand(new ToggleSubCommand(plugin));
    this.addSubCommand(new ReloadSubCommand(plugin));
  }
}
