# Anticheat Configuration Guide

This document provides detailed explanations for all configuration parameters in `anticheat-config.json`.

## Table of Contents

1. [Global Settings](#global-settings)
2. [Violation System](#violation-system)
3. [Grace Periods](#grace-periods)
4. [Enforcement](#enforcement)
5. [Check-Specific Settings](#check-specific-settings)

## Global Settings

### enabled
- **Type**: boolean
- **Default**: true
- **Description**: Master switch for the entire anticheat system. Set to false to disable all checks without removing the plugin.

### verbose_logging
- **Type**: boolean
- **Default**: false
- **Description**: Enable detailed debug logging. Useful for troubleshooting false positives or testing new configurations.

### alert_permissions
- **Type**: string
- **Default**: "anticheat.alerts"
- **Description**: Permission node required for staff to receive violation alerts.

## Violation System

### violation_decay

Violations automatically decrease over time to prevent permanent flagging of legitimate players who had temporary lag or mistakes.

**enabled**
- **Type**: boolean
- **Default**: true
- **Description**: Enable automatic violation decay.

**interval_minutes**
- **Type**: integer
- **Default**: 5
- **Description**: How often to apply decay (in minutes).
- **Tuning**: Decrease for faster forgiveness, increase for stricter tracking.

**decay_percentage**
- **Type**: integer (0-100)
- **Default**: 50
- **Description**: Percentage of violations to remove each interval.
- **Tuning**: Higher values = faster forgiveness. 50% means violations halve every interval.

## Grace Periods

Grace periods prevent false positives during legitimate server events.

### spawn_seconds
- **Type**: float
- **Default**: 3.0
- **Description**: Time after spawning before checks activate.
- **Reason**: Prevents false positives from spawn teleportation effects.
- **Tuning**: Increase if players flag immediately after spawn.

### teleport_seconds
- **Type**: float
- **Default**: 10.0
- **Description**: Time after teleportation before checks activate.
- **Reason**: Server-side teleports can cause velocity anomalies.
- **Tuning**: Increase if /tp or /home commands cause false flags.

## Enforcement

Controls how the system responds to violations.

### warning_threshold
- **Type**: integer
- **Default**: 5
- **Description**: Number of violations before warning the player.
- **Tuning**: Increase to be more lenient, decrease to warn sooner.

### alert_threshold
- **Type**: integer
- **Default**: 15
- **Description**: Number of violations before alerting staff for manual review.
- **Tuning**: This should be significantly higher than warning_threshold.

### warning_message
- **Type**: string
- **Default**: "Warning: Suspicious behavior detected. Please play legitimately."
- **Description**: Message sent to player when they reach warning threshold.

### alert_format
- **Type**: string
- **Default**: "ALERT: {player} flagged for {check} ({violations} violations) - Manual review required"
- **Description**: Format for staff alerts. Supports placeholders: {player}, {check}, {violations}

## Check-Specific Settings

Each check type has its own parameters. All checks share these common fields:

- **enabled**: Enable/disable this specific check
- **severity_per_violation**: How much each detection increases the violation level

### SPEED

Detects players moving faster than legitimate game mechanics allow.

**max_speed_multiplier**
- **Type**: float
- **Default**: 1.2
- **Description**: Maximum allowed speed relative to base movement speed.
- **Tuning**: Increase if sprint-jumping causes false positives. 1.2 = 20% tolerance above normal speed.

**consecutive_violations_required**
- **Type**: integer
- **Default**: 3
- **Description**: Number of consecutive speed violations needed to flag.
- **Reason**: Prevents single-tick anomalies from triggering alerts.
- **Tuning**: Decrease for stricter detection, increase to reduce false positives.

### FLY

Detects unauthorized flight or hovering in mid-air.

**max_airtime_seconds**
- **Type**: float
- **Default**: 3.0
- **Description**: Maximum time a player can be airborne without touching ground.
- **Tuning**: Increase if legitimate jump mechanics cause flags (e.g., gliders, jump boosts).

**hover_tolerance**
- **Type**: float
- **Default**: 0.1
- **Description**: Maximum vertical velocity (blocks/tick) allowed while airborne to be considered hovering.
- **Tuning**: Increase if slow falling or elytra gliding causes false positives.

### VELOCITY

Detects players ignoring or reducing knockback.

**tolerance_percentage**
- **Type**: integer (0-100)
- **Default**: 30
- **Description**: Allowed deviation from expected velocity after being hit.
- **Tuning**: Increase if legitimate knockback variation causes false positives (30% = 30% tolerance).

### NOFALL

Detects players bypassing fall damage.

**min_fall_distance**
- **Type**: float
- **Default**: 3.0
- **Description**: Minimum fall distance (blocks) before damage is expected.
- **Tuning**: Match this to game mechanics. Adjust if players take damage from shorter falls.

### KILLAURA

Detects automated combat systems (attacking multiple targets with perfect aim).

**max_rotation_speed_degrees**
- **Type**: float
- **Default**: 180
- **Description**: Maximum camera rotation speed (degrees/tick) during combat.
- **Tuning**: Increase if legitimate flick shots cause flags. 180 allows for fast human reactions.

**max_attacks_per_second**
- **Type**: integer
- **Default**: 10
- **Description**: Maximum attack rate considered legitimate.
- **Tuning**: Match to game's attack speed cap.

**multi_target_window_ms**
- **Type**: integer
- **Default**: 100
- **Description**: Time window (milliseconds) for detecting attacks on multiple targets.
- **Reason**: Killaura clients attack multiple entities within a very short timeframe.
- **Tuning**: Decrease for stricter detection (50ms), increase if AoE abilities exist.

### REACH

Detects hitting entities from beyond maximum reach distance.

**max_reach_blocks**
- **Type**: float
- **Default**: 6.0
- **Description**: Maximum allowed reach distance in blocks.
- **Tuning**: Set to match game's legitimate reach distance plus small tolerance.

**consecutive_violations_required**
- **Type**: integer
- **Default**: 2
- **Description**: Consecutive reach violations needed to flag.
- **Reason**: Prevents lag-induced position desync from triggering alerts.

### AUTOCLICKER

Detects automated clicking with statistical analysis.

**max_cps**
- **Type**: integer
- **Default**: 20
- **Description**: Maximum clicks per second considered humanly possible.
- **Tuning**: 15-20 is typical human limit. Butterfly/drag clicking can reach 20+.

**min_variance_ms**
- **Type**: integer
- **Default**: 5
- **Description**: Minimum variance in click timing (milliseconds) expected from humans.
- **Reason**: Autoclickers have extremely consistent timing (0-2ms variance).
- **Tuning**: Increase if false positives occur with rhythmic human clicking.

**sample_size**
- **Type**: integer
- **Default**: 20
- **Description**: Number of clicks to analyze before detecting.
- **Tuning**: Larger samples = more accurate but slower detection.

### NUKER

Detects rapid block breaking in short timeframes.

**max_blocks_per_second**
- **Type**: integer
- **Default**: 5
- **Description**: Maximum blocks breakable per second.
- **Tuning**: Match to fastest legitimate mining tools/enchantments.

**window_seconds**
- **Type**: integer
- **Default**: 1
- **Description**: Time window for counting block breaks.

### FASTBREAK

Detects instant block breaking (bypassing mining time).

**tolerance_percentage**
- **Type**: integer (0-100)
- **Default**: 10
- **Description**: Allowed reduction in mining time before flagging.
- **Tuning**: 10% tolerates slight timing variations. Increase if server TPS drops cause flags.

### SCAFFOLD

Detects rapid block placement with suspicious head movements (bridging cheats).

**max_placement_rate**
- **Type**: integer
- **Default**: 10
- **Description**: Maximum blocks placeable per second.
- **Tuning**: Human bridging is typically 5-8 blocks/sec. 10+ indicates automation.

**rotation_snap_threshold**
- **Type**: integer
- **Default**: 160
- **Description**: Minimum rotation change (degrees) considered a suspicious snap.
- **Reason**: Scaffold clients snap view to placement positions instantly.
- **Tuning**: Lower values (90-120) for stricter detection. 160+ allows fast human turning.

## Troubleshooting

### High False Positive Rate

1. Enable `verbose_logging` to see exactly what's triggering
2. Increase grace periods (spawn/teleport)
3. Increase check-specific tolerance values
4. Increase `consecutive_violations_required` for movement checks

### Missing Detections

1. Decrease tolerance/threshold values
2. Decrease `consecutive_violations_required`
3. Decrease `alert_threshold` for faster staff notification
4. Enable all checks that were disabled
5. Reduce `violation_decay.decay_percentage`

### Performance Issues

1. Disable unused checks
2. Increase `sample_size` for statistical checks (reduces check frequency)
3. Disable `verbose_logging`
4. Increase violation thresholds to reduce alert spam

## Best Practices

1. **Start lenient**: Begin with high tolerances and gradually tighten based on data
2. **Monitor alerts**: Track which checks trigger most often to identify tuning needs
3. **Test changes**: Modify one parameter at a time and observe results
4. **Document custom values**: Note why specific settings were changed for your server
5. **Regular review**: Periodically check violation logs to ensure configuration remains effective
