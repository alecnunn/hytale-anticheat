package com.tenebrislabs.hytale.anticheat.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandUtil;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.Permissions;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import java.util.UUID;
import javax.annotation.Nonnull;

public class ResetSubCommand extends CommandBase {
  private final HytaleAntiCheatPlugin plugin;
  private final RequiredArg<PlayerRef> playerArg;
  private final OptionalArg<String> checkArg;

  public ResetSubCommand(HytaleAntiCheatPlugin plugin) {
    super("reset", "Reset violations for a player");
    this.plugin = plugin;
    this.playerArg = this.withRequiredArg("player", "Target player", ArgTypes.PLAYER_REF);
    this.checkArg = this.withOptionalArg("check", "Specific check type to reset", ArgTypes.STRING);
  }

  @Override
  protected void executeSync(@Nonnull CommandContext context) {
    CommandUtil.requirePermission(context.sender(), Permissions.COMMAND_RESET);
    PlayerRef target = playerArg.get(context);
    if (target == null) {
      context.sendMessage(Message.raw("[AntiCheat] Player not found"));
      return;
    }

    UUID targetUuid = target.getUuid();

    if (checkArg.provided(context)) {
      // Reset specific check
      String checkName = checkArg.get(context);
      try {
        CheckType checkType = CheckType.valueOf(checkName.toUpperCase());
        plugin.getViolationTracker().resetViolations(targetUuid, checkType);
        context.sendMessage(Message.raw("[AntiCheat] Reset " + checkType.name() + " violations for " + target.getUsername()));
      } catch (IllegalArgumentException e) {
        context.sendMessage(Message.raw("[AntiCheat] Unknown check type: " + checkName));
      }
    } else {
      // Reset all violations
      plugin.getViolationTracker().resetViolations(targetUuid);
      context.sendMessage(Message.raw("[AntiCheat] Reset all violations for " + target.getUsername()));
    }
  }
}
