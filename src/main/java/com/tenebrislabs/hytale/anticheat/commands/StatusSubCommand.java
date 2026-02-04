package com.tenebrislabs.hytale.anticheat.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandUtil;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.Permissions;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import javax.annotation.Nonnull;

public class StatusSubCommand extends CommandBase {
  private final HytaleAntiCheatPlugin plugin;

  public StatusSubCommand(HytaleAntiCheatPlugin plugin) {
    super("status", "Show anticheat status and enabled checks");
    this.plugin = plugin;
  }

  @Override
  protected void executeSync(@Nonnull CommandContext context) {
    CommandUtil.requirePermission(context.sender(), Permissions.COMMAND_STATUS);
    Message message = Message.raw("[AntiCheat] Status:\n");
    message.insert(Message.raw("Enabled: " + plugin.getConfig().isEnabled() + "\n"));
    message.insert(Message.raw("Verbose Logging: " + plugin.getConfig().isVerboseLogging() + "\n\n"));

    message.insert(Message.raw("Active Checks:\n"));
    int activeCount = 0;
    int totalCount = 0;

    for (CheckType checkType : CheckType.values()) {
      Check check = plugin.getCheck(checkType);
      if (check != null) {
        totalCount++;
        if (check.isEnabled()) {
          activeCount++;
          message.insert(Message.raw("  [ON]  " + checkType.name() + "\n"));
        } else {
          message.insert(Message.raw("  [OFF] " + checkType.name() + "\n"));
        }
      }
    }

    message.insert(Message.raw("\nTotal: " + activeCount + "/" + totalCount + " checks active"));

    context.sendMessage(message);
  }
}
