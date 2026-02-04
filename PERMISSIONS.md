# Anticheat Permissions Guide

This document explains how to use the permission system to control access to anticheat functionality.

## Permission Nodes

All permissions follow the pattern: `tenebrislabs.anticheat.<category>.<action>`

### Command Permissions

| Permission | Description | Typical Role |
|------------|-------------|--------------|
| `tenebrislabs.anticheat.command` | Base permission - required for all commands | All staff |
| `tenebrislabs.anticheat.command.status` | View anticheat status and enabled checks | Moderator+ |
| `tenebrislabs.anticheat.command.violations` | View player violation history | Moderator+ |
| `tenebrislabs.anticheat.command.reset` | Reset player violations | Moderator+ |
| `tenebrislabs.anticheat.command.toggle` | Toggle checks on/off | Admin only |
| `tenebrislabs.anticheat.command.reload` | Reload configuration | Admin only |

### Functional Permissions

| Permission | Description | Typical Role |
|------------|-------------|--------------|
| `tenebrislabs.anticheat.alerts` | Receive violation alert broadcasts | Moderator+ |
| `tenebrislabs.anticheat.bypass` | Bypass all anticheat checks | Testing/Admin |

### Wildcard Permissions

| Permission | Description |
|------------|-------------|
| `tenebrislabs.anticheat.command.*` | All command permissions |
| `tenebrislabs.anticheat.*` | All anticheat permissions (commands + alerts + bypass) |

## Permission Hierarchy

### Typical Setup

```
Player (default)
└─ No anticheat permissions

Moderator
├─ tenebrislabs.anticheat.command (base access)
├─ tenebrislabs.anticheat.command.status
├─ tenebrislabs.anticheat.command.violations
├─ tenebrislabs.anticheat.command.reset
└─ tenebrislabs.anticheat.alerts

Admin
├─ tenebrislabs.anticheat.command.*  (all commands)
└─ tenebrislabs.anticheat.alerts

Owner/Developer
└─ tenebrislabs.anticheat.*  (everything, including bypass)
```

## Setting Up Permissions

Hytale uses the `/perm` command for permission management.

### Creating Permission Groups

```bash
# Create groups (if they don't exist)
/perm group create moderator
/perm group create admin
```

### Adding Permissions to Groups

```bash
# Moderator permissions
/perm group add moderator tenebrislabs.anticheat.command
/perm group add moderator tenebrislabs.anticheat.command.status
/perm group add moderator tenebrislabs.anticheat.command.violations
/perm group add moderator tenebrislabs.anticheat.command.reset
/perm group add moderator tenebrislabs.anticheat.alerts

# Admin permissions (use wildcard for all commands)
/perm group add admin tenebrislabs.anticheat.command.*
/perm group add admin tenebrislabs.anticheat.alerts

# For testing - give yourself bypass (use sparingly!)
/perm user <your_username> add tenebrislabs.anticheat.bypass
```

### Adding Users to Groups

```bash
# Add player to moderator group
/perm user PlayerName group add moderator

# Add player to admin group
/perm user PlayerName group add admin
```

### Removing Permissions

```bash
# Remove specific permission from group
/perm group remove moderator tenebrislabs.anticheat.command.reset

# Remove user from group
/perm user PlayerName group remove moderator

# Remove specific permission from user
/perm user PlayerName remove tenebrislabs.anticheat.bypass
```

## Permission Checking

Permissions are checked at two levels:

### 1. Command-Level (Automatic)
When a player tries to use a command, the permission is checked automatically.
If they lack permission, they'll see:
```
You do not have permission to use this command
```

### 2. Feature-Level (Checks)
- **Alerts**: Only players with `tenebrislabs.anticheat.alerts` receive violation broadcasts
- **Bypass**: Players with `tenebrislabs.anticheat.bypass` are not checked by any detection

## Use Cases

### Example 1: Moderator with Limited Access
You want moderators to see violations and reset them, but not toggle checks:

```bash
/perm group add moderator tenebrislabs.anticheat.command
/perm group add moderator tenebrislabs.anticheat.command.status
/perm group add moderator tenebrislabs.anticheat.command.violations
/perm group add moderator tenebrislabs.anticheat.command.reset
/perm group add moderator tenebrislabs.anticheat.alerts
```

### Example 2: Admin with Full Control
You want admins to have access to everything except bypass:

```bash
/perm group add admin tenebrislabs.anticheat.command.*
/perm group add admin tenebrislabs.anticheat.alerts
```

### Example 3: Testing Account
You're testing the anticheat and need to bypass checks temporarily:

```bash
/perm user TestAccount add tenebrislabs.anticheat.bypass
# When done testing:
/perm user TestAccount remove tenebrislabs.anticheat.bypass
```

### Example 4: View-Only Access
You want someone to only view status, not make changes:

```bash
/perm user PlayerName add tenebrislabs.anticheat.command
/perm user PlayerName add tenebrislabs.anticheat.command.status
/perm user PlayerName add tenebrislabs.anticheat.command.violations
```

## Negative Permissions

You can explicitly deny permissions using `-` prefix:

```bash
# Give admin all commands except reload
/perm group add admin tenebrislabs.anticheat.command.*
/perm group add admin -tenebrislabs.anticheat.command.reload
```

## Wildcard Behavior

Hytale supports wildcard permissions:

- `*` = Grant ALL permissions on the server
- `tenebrislabs.*` = Grant all TenebrisLabs plugin permissions
- `tenebrislabs.anticheat.*` = Grant all anticheat permissions
- `tenebrislabs.anticheat.command.*` = Grant all anticheat command permissions

## Best Practices

1. **Use Groups**: Always assign permissions to groups, not individual users
2. **Principle of Least Privilege**: Only grant the minimum permissions needed
3. **Separate Bypass**: Only give bypass permission when actively testing
4. **Document Changes**: Keep track of which groups have which permissions
5. **Test Permissions**: Verify permissions work as expected before giving to all staff
6. **Alerts Permission**: Give alerts permission thoughtfully - alert spam can be overwhelming

## Troubleshooting

### Command Shows "No Permission"
1. Check if user has base permission: `tenebrislabs.anticheat.command`
2. Check if user has specific command permission
3. Verify user is in the correct group: `/perm user <name> info`
4. Check group permissions: `/perm group <groupname> info`

### Not Receiving Alerts
1. Verify user has: `tenebrislabs.anticheat.alerts`
2. Check if alerts are enabled in config
3. Check violation threshold is being exceeded

### Bypass Not Working
1. Verify user has: `tenebrislabs.anticheat.bypass`
2. Check logs to ensure permission is being recognized
3. Ensure anticheat is enabled in config

## See Also

- Main command: `/anticheat` or `/ac`
- Hytale permissions: `/perm help`
- Plugin configuration: `plugins/hytale-anticheat/anticheat-config.json`
