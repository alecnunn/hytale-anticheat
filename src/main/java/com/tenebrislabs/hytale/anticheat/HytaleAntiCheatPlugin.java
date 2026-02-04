package com.tenebrislabs.hytale.anticheat;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.util.Config;
import com.tenebrislabs.hytale.anticheat.checks.Check;
import com.tenebrislabs.hytale.anticheat.checks.CheckType;
import com.tenebrislabs.hytale.anticheat.checks.movement.*;
import com.tenebrislabs.hytale.anticheat.checks.combat.*;
import com.tenebrislabs.hytale.anticheat.checks.block.*;
import com.tenebrislabs.hytale.anticheat.commands.AntiCheatCommand;
import com.tenebrislabs.hytale.anticheat.config.AntiCheatConfig;
import com.tenebrislabs.hytale.anticheat.data.PlayerData;
import com.tenebrislabs.hytale.anticheat.listeners.BlockListener;
import com.tenebrislabs.hytale.anticheat.listeners.CombatListener;
import com.tenebrislabs.hytale.anticheat.listeners.MovementListener;
import com.tenebrislabs.hytale.anticheat.listeners.EventWiring;
import com.tenebrislabs.hytale.anticheat.util.EntityUtil;
import com.tenebrislabs.hytale.anticheat.util.TaskScheduler;
import com.tenebrislabs.hytale.anticheat.violation.ViolationStorage;
import com.tenebrislabs.hytale.anticheat.violation.ViolationTracker;
import com.hypixel.hytale.event.EventRegistry;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import javax.annotation.Nonnull;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import java.util.logging.Level;

/**
 * Main plugin class for Hytale AntiCheat.
 * <p>
 * This plugin provides server-side anticheat detection for common exploits including
 * speed hacks, fly hacks, reach hacks, killaura, and various block-related cheats.
 * </p>
 * <p>
 * The plugin uses a moderate enforcement approach: violations accumulate over time,
 * triggering warnings to the player and alerts to staff, but requiring manual admin
 * review before bans.
 * </p>
 *
 * @see AntiCheatConfig
 * @see ViolationTracker
 * @see Check
 */
public class HytaleAntiCheatPlugin extends JavaPlugin {

  /**
   * Creates a new HytaleAntiCheatPlugin instance.
   *
   * @param init the plugin initialization data provided by the server
   */
  public HytaleAntiCheatPlugin(@Nonnull JavaPluginInit init) {
    super(init);
  }

  private AntiCheatConfig config;
  private Path dataDirectory;
  private ViolationStorage violationStorage;
  private ViolationTracker violationTracker;
  private final Map<CheckType, Check> checks = new HashMap<>();
  private final Map<UUID, PlayerData> playerDataMap = new HashMap<>();

  private MovementListener movementListener;
  private CombatListener combatListener;
  private BlockListener blockListener;
  private EventWiring eventWiring;

  private ScheduledFuture<?> violationDecayTask;
  private ScheduledFuture<?> violationSaveTask;
  private ScheduledFuture<?> movementCheckTask;

  @Override
  protected void setup() {
    var logger = getLogger();
    logger.at(Level.INFO).log("Setting up Hytale AntiCheat Plugin...");

    // Get data directory (use built-in API)
    this.dataDirectory = getDataDirectory();

    // Load configuration
    try {
      Path configPath = dataDirectory.resolve("anticheat-config.json");

      if (!configPath.toFile().exists()) {
        logger.at(Level.WARNING).log("Config file not found, creating default configuration");
        this.config = AntiCheatConfig.createDefault();
        AntiCheatConfig.save(config, configPath);
        logger.at(Level.INFO).log("Default configuration saved");
      } else {
        this.config = AntiCheatConfig.load(configPath);
        logger.at(Level.INFO).log("Configuration loaded successfully");
      }
    } catch (Exception e) {
      logger.atSevere().withCause(e).log("Failed to load configuration, using defaults");
      this.config = AntiCheatConfig.createDefault();
    }

    if (!config.isEnabled()) {
      logger.at(Level.INFO).log("AntiCheat is disabled in configuration. Plugin will not be active.");
      return;
    }

    // Initialize violation storage
    try {
      this.violationStorage = new ViolationStorage(
          dataDirectory,
          30,
          logger.getSubLogger("ViolationStorage")
      );
    } catch (Exception e) {
      logger.atSevere().withCause(e).log("Failed to initialize violation storage");
      return; // Critical failure - cannot proceed
    }

    // Initialize violation tracker
    this.violationTracker = new ViolationTracker(
        violationStorage,
        config,
        logger.getSubLogger("ViolationTracker")
    );

    // Register checks
    try {
      registerChecks();
      logger.at(Level.INFO).log("Registered %d check types", checks.size());
    } catch (Exception e) {
      logger.atSevere().withCause(e).log("Failed to register checks");
      return; // Critical failure
    }

    // Register event listeners
    try {
      registerListeners();
      logger.at(Level.INFO).log("Event listeners registered");
    } catch (Exception e) {
      logger.atSevere().withCause(e).log("Failed to register event listeners");
      return; // Critical failure
    }

    // Register commands
    try {
      registerCommands();
      logger.at(Level.INFO).log("Commands registered");
    } catch (Exception e) {
      logger.atSevere().withCause(e).log("Failed to register commands");
      // Non-critical - continue without commands
    }

    logger.at(Level.INFO).log("Hytale AntiCheat Plugin setup complete");
  }

  @Override
  protected void start() {
    if (config == null || !config.isEnabled()) {
      return;
    }

    var logger = getLogger();

    // Schedule background tasks now that setup is complete
    try {
      scheduleTasks(config);
      logger.at(Level.INFO).log("Background tasks scheduled");
    } catch (Exception e) {
      logger.atSevere().withCause(e).log("Failed to schedule background tasks");
      // Continue anyway - checks can still work without scheduled tasks
    }

    int activeChecks = (int) checks.values().stream().filter(Check::isEnabled).count();
    logger.at(Level.INFO).log("Hytale AntiCheat Plugin started with %d active checks", activeChecks);
  }

  @Override
  protected void shutdown() {
    if (config == null || !config.isEnabled()) {
      return;
    }

    var logger = getLogger();
    logger.at(Level.INFO).log("Shutting down Hytale AntiCheat Plugin...");

    // Cancel scheduled tasks
    if (violationDecayTask != null) {
      violationDecayTask.cancel(false);
    }
    if (violationSaveTask != null) {
      violationSaveTask.cancel(false);
    }
    if (movementCheckTask != null) {
      movementCheckTask.cancel(false);
    }

    // Save all violation data
    if (violationTracker != null) {
      violationTracker.saveAll();
    }

    // Cleanup old violation files
    if (violationStorage != null) {
      violationStorage.cleanupOldFiles();
    }

    logger.at(Level.INFO).log("Hytale AntiCheat Plugin shutdown complete");
  }

  private void registerChecks() {
    // Movement checks
    checks.put(CheckType.SPEED, new SpeedCheck(this));
    checks.put(CheckType.FLY, new FlyCheck(this));
    checks.put(CheckType.VELOCITY, new VelocityCheck(this));
    checks.put(CheckType.NOFALL, new NoFallCheck(this));

    // Combat checks
    checks.put(CheckType.KILLAURA, new KillAuraCheck(this));
    checks.put(CheckType.REACH, new ReachCheck(this));
    checks.put(CheckType.AUTOCLICKER, new AutoClickerCheck(this));

    // Block checks
    checks.put(CheckType.NUKER, new NukerCheck(this));
    checks.put(CheckType.FASTBREAK, new FastBreakCheck(this));
    checks.put(CheckType.SCAFFOLD, new ScaffoldCheck(this));
  }

  private void registerListeners() {
    EventRegistry eventRegistry = getEventRegistry();

    movementListener = new MovementListener(this);
    combatListener = new CombatListener(this);
    blockListener = new BlockListener(this);
    eventWiring = new EventWiring(this);

    // Register player lifecycle events
    eventRegistry.register(PlayerConnectEvent.class, this::onPlayerConnect);
    // Note: PlayerDisconnectEvent doesn't have direct Player access, handle in shutdown

    // Register game events through event wiring
    eventWiring.registerEvents(eventRegistry);

    getLogger().at(java.util.logging.Level.INFO).log("Event wiring registered successfully");
  }

  private void registerCommands() {
    getCommandRegistry().registerCommand(new AntiCheatCommand(this));
  }

  private void scheduleTasks(AntiCheatConfig config) {
    var logger = getLogger();
    var decayLogger = logger.getSubLogger("ViolationDecay");
    var saveLogger = logger.getSubLogger("AutoSave");
    var movementLogger = logger.getSubLogger("MovementCheck");

    // Schedule violation decay task (every 5 minutes by default)
    if (config.isViolationDecayEnabled()) {
      int intervalMinutes = config.getDecayIntervalMinutes();
      long intervalSeconds = intervalMinutes * 60L;

      violationDecayTask = TaskScheduler.scheduleRepeating(
          () -> {
            try {
              violationTracker.decayViolations();
              decayLogger.at(Level.FINE).log("Violation decay executed");
            } catch (Exception e) {
              decayLogger.atSevere().withCause(e).log("Error during violation decay");
            }
          },
          intervalSeconds, // Initial delay
          intervalSeconds  // Period
      );

      logger.at(Level.INFO).log("Violation decay task scheduled (every %d minutes)", intervalMinutes);
    }

    // Schedule periodic violation save (every 60 seconds)
    violationSaveTask = TaskScheduler.scheduleRepeating(
        () -> {
          try {
            violationTracker.saveAll();
            saveLogger.at(Level.FINE).log("Violations saved");
          } catch (Exception e) {
            saveLogger.atSevere().withCause(e).log("Error saving violations");
          }
        },
        60, // Initial delay: 60 seconds
        60  // Period: 60 seconds
    );

    logger.at(Level.INFO).log("Violation auto-save task scheduled (every 60 seconds)");

    // Schedule movement check task (every 50ms = 1 tick)
    movementCheckTask = TaskScheduler.scheduleRepeatingMillis(
        () -> {
          try {
            checkPlayerMovement();
          } catch (Exception e) {
            movementLogger.atSevere().withCause(e).log("Error during movement checks");
          }
        },
        50,  // Initial delay: 50ms
        50   // Period: 50ms (1 tick)
    );

    logger.at(Level.INFO).log("Movement check task scheduled (every 50ms)");
  }

  private void onPlayerConnect(PlayerConnectEvent event) {
    PlayerRef playerRef = event.getPlayerRef();
    if (playerRef != null) {
      UUID uuid = playerRef.getUuid();
      playerDataMap.put(uuid, new PlayerData());
    }
  }

  private void onPlayerDisconnect(PlayerDisconnectEvent event) {
    // PlayerDisconnectEvent provides PlayerRef, not Player directly
    // UUID can be obtained from PlayerRef if needed for cleanup
    // For now, violations are saved periodically and on shutdown
    // Individual player cleanup could be added here if needed
  }

  /**
   * Returns the current anticheat configuration.
   *
   * @return the anticheat configuration
   */
  @Nonnull
  public AntiCheatConfig getConfig() {
    return config;
  }

  /**
   * Returns the path to the configuration file.
   *
   * @return the config file path
   */
  @Nonnull
  public Path getConfigPath() {
    return dataDirectory.resolve("anticheat-config.json");
  }

  /**
   * Reloads configuration from disk and applies it to all checks.
   * <p>
   * This method:
   * <ul>
   *   <li>Loads the configuration file</li>
   *   <li>Updates all check configurations</li>
   *   <li>Updates violation tracker thresholds</li>
   * </ul>
   *
   * @throws IOException if the configuration file cannot be read
   */
  public void reloadConfig() throws IOException {
    Path configPath = getConfigPath();
    AntiCheatConfig newConfig = AntiCheatConfig.load(configPath);
    applyConfig(newConfig);
    getLogger().at(Level.INFO).log("Configuration reloaded successfully");
  }

  /**
   * Applies a configuration to the running plugin.
   * <p>
   * This updates all checks with their new configurations by recreating them.
   * This is used by both the reload command and toggle command to ensure changes
   * are applied immediately.
   *
   * @param newConfig the new configuration to apply
   */
  private void applyConfig(@Nonnull AntiCheatConfig newConfig) {
    this.config = newConfig;

    // Update all existing checks with their new configurations
    // We recreate checks to pick up the new config
    for (CheckType checkType : CheckType.values()) {
      Check updatedCheck = createCheck(checkType);
      if (updatedCheck != null) {
        checks.put(checkType, updatedCheck);
      }
    }

    getLogger().at(Level.INFO).log("Applied new configuration to %d checks", checks.size());
  }

  /**
   * Creates a check instance for the given check type.
   *
   * @param checkType the type of check to create
   * @return the check instance, or null if the check type is not recognized
   */
  private Check createCheck(@Nonnull CheckType checkType) {
    switch (checkType) {
      case SPEED:
        return new SpeedCheck(this);
      case FLY:
        return new FlyCheck(this);
      case VELOCITY:
        return new VelocityCheck(this);
      case NOFALL:
        return new NoFallCheck(this);
      case KILLAURA:
        return new KillAuraCheck(this);
      case REACH:
        return new ReachCheck(this);
      case AUTOCLICKER:
        return new AutoClickerCheck(this);
      case NUKER:
        return new NukerCheck(this);
      case FASTBREAK:
        return new FastBreakCheck(this);
      case SCAFFOLD:
        return new ScaffoldCheck(this);
      default:
        return null;
    }
  }

  /**
   * Returns the violation tracker for managing player violations.
   *
   * @return the violation tracker instance
   */
  @Nonnull
  public ViolationTracker getViolationTracker() {
    return violationTracker;
  }

  /**
   * Returns a specific check by its type.
   *
   * @param checkType the type of check to retrieve
   * @return the check instance, or null if not found
   */
  public Check getCheck(@Nonnull CheckType checkType) {
    return checks.get(checkType);
  }

  /**
   * Returns a copy of all registered checks.
   *
   * @return a map of all check types to their check instances
   */
  @Nonnull
  public Map<CheckType, Check> getChecks() {
    return new HashMap<>(checks);
  }

  /**
   * Returns the player data for a specific player, creating it if it doesn't exist.
   *
   * @param uuid the player's UUID
   * @return the player data instance
   */
  @Nonnull
  public PlayerData getPlayerData(@Nonnull UUID uuid) {
    return playerDataMap.computeIfAbsent(uuid, k -> new PlayerData());
  }

  /**
   * Returns the movement listener for handling movement-related events.
   *
   * @return the movement listener instance
   */
  @Nonnull
  public MovementListener getMovementListener() {
    return movementListener;
  }

  /**
   * Returns the combat listener for handling combat-related events.
   *
   * @return the combat listener instance
   */
  @Nonnull
  public CombatListener getCombatListener() {
    return combatListener;
  }

  /**
   * Returns the block listener for handling block-related events.
   *
   * @return the block listener instance
   */
  @Nonnull
  public BlockListener getBlockListener() {
    return blockListener;
  }

  private void checkPlayerMovement() {
    // Get all players from all worlds
    Universe universe = Universe.get();
    for (World world : universe.getWorlds().values()) {
      // Queue the movement check to run on the world's main thread
      // This ensures thread-safe access to entity components
      world.execute(() -> {
        for (var playerRef : world.getPlayerRefs()) {
          try {
            var ref = playerRef.getReference();
            if (ref != null && ref.isValid()) {
              var store = ref.getStore();
              Player player = store.getComponent(ref, Player.getComponentType());
              if (player != null) {
                // Run movement checks (now on correct thread)
                movementListener.checkMovement(player);
              }
            }
          } catch (Exception e) {
            getLogger().at(java.util.logging.Level.SEVERE).log(
                "Error checking movement: " + e.getMessage()
            );
          }
        }
      });
    }
  }
}
