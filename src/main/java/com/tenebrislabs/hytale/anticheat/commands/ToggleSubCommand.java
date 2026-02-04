package com.tenebrislabs.hytale.anticheat.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandUtil;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.Permissions;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import javax.annotation.Nonnull;

public class ToggleSubCommand extends CommandBase {
  private final HytaleAntiCheatPlugin plugin;
  private final RequiredArg<String> checkArg;

  public ToggleSubCommand(HytaleAntiCheatPlugin plugin) {
    super("toggle", "Toggle a specific anticheat check on/off");
    this.plugin = plugin;
    this.checkArg = this.withRequiredArg("check", "Check type to toggle", ArgTypes.STRING);
  }

  @Override
  protected void executeSync(@Nonnull CommandContext context) {
    CommandUtil.requirePermission(context.sender(), Permissions.COMMAND_TOGGLE);
    String checkName = checkArg.get(context);

    try {
      CheckType checkType = CheckType.valueOf(checkName.toUpperCase());
      Check check = plugin.getCheck(checkType);

      if (check == null) {
        context.sendMessage(Message.raw("[AntiCheat] Check not found: " + checkType.name()));
        return;
      }

      // Toggle the check
      boolean currentState = check.isEnabled();
      boolean newState = !currentState;

      // Update the config object
      check.getConfig().setEnabled(newState);

      // Save to config file and reload to apply changes
      try {
        com.tenebrislabs.hytale.anticheat.config.AntiCheatConfig.save(
            plugin.getConfig(),
            plugin.getConfigPath()
        );

        // Reload config to ensure the change is applied to all checks
        plugin.reloadConfig();

        String status = newState ? "enabled" : "disabled";
        context.sendMessage(Message.raw("[AntiCheat] " + checkType.name() + " is now " + status));
        plugin.getLogger().at(java.util.logging.Level.INFO).log(
            "Check %s toggled to %s by %s",
            checkType.name(),
            status,
            context.sender().getDisplayName()
        );

      } catch (Exception e) {
        context.sendMessage(Message.raw("[AntiCheat] Failed to save/reload configuration: " + e.getMessage()));
        plugin.getLogger().atSevere().withCause(e).log("Failed to save/reload config during toggle");
      }

    } catch (IllegalArgumentException e) {
      context.sendMessage(Message.raw("[AntiCheat] Unknown check type: " + checkName));
    }
  }
}
