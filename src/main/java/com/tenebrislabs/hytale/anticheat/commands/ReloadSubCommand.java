package com.tenebrislabs.hytale.anticheat.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandUtil;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.Permissions;
import com.tenebrislabs.hytale.anticheat.config.AntiCheatConfig;
import java.io.IOException;
import java.nio.file.Path;
import javax.annotation.Nonnull;

public class ReloadSubCommand extends CommandBase {
  private final HytaleAntiCheatPlugin plugin;

  public ReloadSubCommand(HytaleAntiCheatPlugin plugin) {
    super("reload", "Reload configuration from file");
    this.plugin = plugin;
  }

  @Override
  protected void executeSync(@Nonnull CommandContext context) {
    CommandUtil.requirePermission(context.sender(), Permissions.COMMAND_RELOAD);
    try {
      plugin.reloadConfig();
      context.sendMessage(Message.raw("[AntiCheat] Configuration reloaded successfully"));
      context.sendMessage(Message.raw("[AntiCheat] All checks have been updated with new settings"));
    } catch (IOException e) {
      context.sendMessage(Message.raw("[AntiCheat] Failed to reload configuration: " + e.getMessage()));
      plugin.getLogger().atSevere().withCause(e).log("Failed to reload configuration");
    }
  }
}
