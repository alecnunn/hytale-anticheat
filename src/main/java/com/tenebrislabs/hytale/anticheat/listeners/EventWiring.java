package com.tenebrislabs.hytale.anticheat.listeners;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.event.EventRegistry;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerInteractEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerMouseButtonEvent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.tenebrislabs.hytale.anticheat.HytaleAntiCheatPlugin;

/**
 * Handles wiring of Hytale server events to our anticheat listeners.
 */
public class EventWiring {
  private final HytaleAntiCheatPlugin plugin;
  private final MovementListener movementListener;
  private final CombatListener combatListener;
  private final BlockListener blockListener;

  public EventWiring(HytaleAntiCheatPlugin plugin) {
    this.plugin = plugin;
    this.movementListener = plugin.getMovementListener();
    this.combatListener = plugin.getCombatListener();
    this.blockListener = plugin.getBlockListener();
  }

  @SuppressWarnings("deprecation")
  public void registerEvents(EventRegistry eventRegistry) {
    // Combat events
    eventRegistry.register(PlayerMouseButtonEvent.class, this::onPlayerMouseButton);

    // Block interaction events
    // Note: Using deprecated PlayerInteractEvent because ECS events (BreakBlock, PlaceBlock, DamageBlock)
    // don't provide player context directly. This event provides both player and block information.
    // The event has a KeyType of String, so we need to register with a key parameter
    eventRegistry.register(PlayerInteractEvent.class, "anticheat", this::onPlayerInteract);
  }

  private void onPlayerMouseButton(PlayerMouseButtonEvent event) {
    Player player = event.getPlayer();

    // Track click timing for autoclicker detection
    combatListener.onMouseClick(player);

    // Check if attacking an entity
    if (event.getTargetEntity() != null && event.getTargetEntity() instanceof Player) {
      Player target = (Player) event.getTargetEntity();

      // Get actual ping from PlayerRef for latency compensation
      int ping = 0;
      try {
        Ref<EntityStore> ref = player.getReference();
        Store<EntityStore> store = ref.getStore();
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if (playerRef != null) {
          ping = (int) playerRef.getPacketHandler().getPingInfo(PongType.Tick).getPingMetricSet().getLastValue();
        }
      } catch (Exception e) {
        // If ping retrieval fails, use 0 as fallback
        plugin.getLogger().atWarning().log("Failed to get player ping, using 0ms fallback");
      }

      combatListener.onPlayerAttack(player, target, ping);
    }
  }

  @SuppressWarnings("deprecation")
  private void onPlayerInteract(PlayerInteractEvent event) {
    Player player = event.getPlayer();
    InteractionType actionType = event.getActionType();
    Vector3i targetBlock = event.getTargetBlock();

    if (targetBlock == null) {
      // Not a block interaction (entity interaction or empty)
      return;
    }

    // InteractionType doesn't have specific BREAK/PLACE/DAMAGE values
    // Primary = left click (break), Secondary = right click (place/use)
    switch (actionType) {
      case Primary:
        // Primary interaction - likely block breaking
        blockListener.onBlockBreak(player);
        break;

      case Secondary:
        // Secondary interaction - likely block placement or use
        blockListener.onBlockPlace(player, targetBlock);
        break;

      default:
        // Other interaction types
        break;
    }
  }
}
