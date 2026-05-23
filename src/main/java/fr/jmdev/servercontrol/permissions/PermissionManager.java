package fr.jmdev.servercontrol.permissions;

import fr.jmdev.servercontrol.config.ModConfig;

/**
 * Checks permissions for HTTP-API requests against the current config.
 * All comparisons are case-insensitive.
 */
public class PermissionManager {

    private ModConfig config;

    public PermissionManager(ModConfig config) {
        this.config = config;
    }

    /** Call this after a config reload to keep permissions in sync. */
    public void updateConfig(ModConfig config) {
        this.config = config;
    }

    // -------------------------------------------------------------------------
    // Permission checks
    // -------------------------------------------------------------------------

    /**
     * Checks whether {@code username} may execute {@code cmd}.
     *
     * @param username  The username supplied in the HTTP request.
     * @param cmd       The command (without leading slash).
     * @return          The result of the permission evaluation.
     */
    public PermissionResult checkCommandPermission(String username, String cmd) {
        // 1. Check if user is banned from executing any commands
        if (containsIgnoreCase(config.bannedCommandUsers, username)) {
            return PermissionResult.BANNED_USER;
        }
        // 2. Check if the command is globally forbidden
        if (containsIgnoreCase(config.bannedCommands, cmd)) {
            return PermissionResult.BANNED_COMMAND;
        }
        // 3. Check if the command requires OP and the user is not OP
        if (containsIgnoreCase(config.opRequiredCommands, cmd) && !isOp(username)) {
            return PermissionResult.OP_REQUIRED;
        }
        return PermissionResult.ALLOWED;
    }

    /**
     * Returns {@code true} when {@code username} may send messages.
     */
    public boolean canSendMessage(String username) {
        return !containsIgnoreCase(config.bannedMessageUsers, username);
    }

    /**
     * Returns {@code true} when {@code username} is in the {@code opUsers} list.
     */
    public boolean isOp(String username) {
        return containsIgnoreCase(config.opUsers, username);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static boolean containsIgnoreCase(java.util.List<String> list, String value) {
        if (list == null || value == null) return false;
        return list.stream().anyMatch(item -> item.equalsIgnoreCase(value));
    }
}
