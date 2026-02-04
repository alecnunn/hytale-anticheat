package com.tenebrislabs.hytale.anticheat;

/**
 * Permission nodes for the anticheat plugin.
 * <p>
 * Permission structure follows the pattern: {@code tenebrislabs.anticheat.command.<action>.<resource>}
 * </p>
 *
 * <h3>Permission Groups</h3>
 * <ul>
 *   <li><strong>Moderator</strong> - Can view violations and reset them</li>
 *   <li><strong>Admin</strong> - Full access including toggle and reload</li>
 *   <li><strong>Alerts</strong> - Receives violation alerts</li>
 *   <li><strong>Bypass</strong> - Bypass all anticheat checks</li>
 * </ul>
 *
 * <h3>Usage Example</h3>
 * <pre>{@code
 * // In commands - grant moderator group access to view violations
 * /perm group add moderator tenebrislabs.anticheat.command.violations
 *
 * // Grant admin full command access
 * /perm group add admin tenebrislabs.anticheat.command.*
 *
 * // Add user to moderator group
 * /perm user <username> group add moderator
 * }</pre>
 */
public final class Permissions {

    // Base permission for all anticheat commands
    public static final String COMMAND_BASE = "tenebrislabs.anticheat.command";

    // Individual command permissions

    /**
     * Permission to use {@code /anticheat status} command.
     * <p>Shows which checks are enabled/disabled.</p>
     */
    public static final String COMMAND_STATUS = "tenebrislabs.anticheat.command.status";

    /**
     * Permission to use {@code /anticheat violations <player>} command.
     * <p>Allows viewing violation history for any player.</p>
     */
    public static final String COMMAND_VIOLATIONS = "tenebrislabs.anticheat.command.violations";

    /**
     * Permission to use {@code /anticheat reset <player>} command.
     * <p>Allows clearing violations for players.</p>
     */
    public static final String COMMAND_RESET = "tenebrislabs.anticheat.command.reset";

    /**
     * Permission to use {@code /anticheat toggle <check>} command.
     * <p>Allows enabling/disabling individual checks at runtime.</p>
     */
    public static final String COMMAND_TOGGLE = "tenebrislabs.anticheat.command.toggle";

    /**
     * Permission to use {@code /anticheat reload} command.
     * <p>Allows reloading the configuration from disk.</p>
     */
    public static final String COMMAND_RELOAD = "tenebrislabs.anticheat.command.reload";

    // Functional permissions

    /**
     * Permission to receive violation alerts.
     * <p>Users with this permission will see alert messages when players
     * accumulate violations above the alert threshold.</p>
     */
    public static final String RECEIVE_ALERTS = "tenebrislabs.anticheat.alerts";

    /**
     * Permission to bypass all anticheat checks.
     * <p>Players with this permission will not be checked by any anticheat detection.</p>
     */
    public static final String BYPASS = "tenebrislabs.anticheat.bypass";

    /**
     * Wildcard permission granting all anticheat command permissions.
     * <p>Equivalent to granting all individual command permissions.</p>
     */
    public static final String COMMAND_ALL = "tenebrislabs.anticheat.command.*";

    /**
     * Root wildcard permission granting all anticheat permissions.
     * <p>Includes commands, alerts, and bypass.</p>
     */
    public static final String ALL = "tenebrislabs.anticheat.*";

    private Permissions() {
        // Utility class - prevent instantiation
    }
}
