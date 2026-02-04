package com.tenebrislabs.hytale.anticheat.util;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;

/**
 * Utility for sending messages to players.
 */
public class MessageUtil {
  /**
   * Send a raw text message to a player.
   *
   * @param player The player to send the message to
   * @param text The message text (supports color codes with §)
   */
  public static void sendMessage(Player player, String text) {
    Message message = Message.raw(text);
    player.sendMessage(message);
  }

  /**
   * Send a translated message to a player.
   *
   * @param player The player to send the message to
   * @param translationKey The i18n translation key
   */
  public static void sendTranslation(Player player, String translationKey) {
    Message message = Message.translation(translationKey);
    player.sendMessage(message);
  }

  /**
   * Broadcast a message to all online players with a specific permission.
   *
   * @param message The message to broadcast
   * @param permission The permission required to receive the message
   */
  public static void broadcast(String message, String permission) {
    Universe universe = Universe.get();
    for (World world : universe.getWorlds().values()) {
      for (PlayerRef playerRef : world.getPlayerRefs()) {
        if (PermissionsModule.get().hasPermission(playerRef.getUuid(), permission)) {
          playerRef.sendMessage(Message.raw(message));
        }
      }
    }
  }
}
