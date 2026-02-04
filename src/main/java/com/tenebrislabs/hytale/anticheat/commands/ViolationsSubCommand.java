package com.tenebrislabs.hytale.anticheat.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandUtil;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;
import com.tenebrislabs.hytale.anticheat.Permissions;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.violation.ViolationData;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nonnull;

public class ViolationsSubCommand extends CommandBase {
  private final HytaleAntiCheatPlugin plugin;
  private final RequiredArg<PlayerRef> playerArg;

  public ViolationsSubCommand(HytaleAntiCheatPlugin plugin) {
    super("violations", "View violation history for a player");
    this.plugin = plugin;
    this.playerArg = this.withRequiredArg("player", "Target player", ArgTypes.PLAYER_REF);
  }

  @Override
  protected void executeSync(@Nonnull CommandContext context) {
    CommandUtil.requirePermission(context.sender(), Permissions.COMMAND_VIOLATIONS);
    PlayerRef target = playerArg.get(context);
    if (target == null) {
      context.sendMessage(Message.raw("[AntiCheat] Player not found"));
      return;
    }

    UUID targetUuid = target.getUuid();
    Map<CheckType, ViolationData> violations = plugin.getViolationTracker().getAllViolations(targetUuid);
    int totalLevel = plugin.getViolationTracker().getViolationLevel(targetUuid);

    Message message = Message.raw("[AntiCheat] Violations for " + target.getUsername() + ":\n");
    message.insert(Message.raw("Total Violation Level: " + totalLevel + "\n\n"));

    if (violations.isEmpty()) {
      message.insert(Message.raw("No violations recorded"));
    } else {
      for (Map.Entry<CheckType, ViolationData> entry : violations.entrySet()) {
        CheckType checkType = entry.getKey();
        ViolationData data = entry.getValue();

        message.insert(Message.raw(checkType.name() + ": " + data.getCount() + " violations (severity: " + String.format("%.1f", data.getTotalSeverity()) + ")\n"));

        // Show last 3 violation details
        int detailsShown = 0;
        for (String detail : data.getDetails()) {
          if (detailsShown >= 3) break;
          message.insert(Message.raw("  - " + detail + "\n"));
          detailsShown++;
        }

        if (data.getDetails().size() > 3) {
          message.insert(Message.raw("  ... and " + (data.getDetails().size() - 3) + " more\n"));
        }
      }
    }

    context.sendMessage(message);
  }
}
