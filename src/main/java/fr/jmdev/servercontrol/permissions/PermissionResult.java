package fr.jmdev.servercontrol.permissions;

/**
 * Result of a command permission check.
 */
public enum PermissionResult {
    /** The request is allowed. */
    ALLOWED,
    /** The username is in bannedCommandUsers. */
    BANNED_USER,
    /** The command is in bannedCommands. */
    BANNED_COMMAND,
    /** The command is in opRequiredCommands but the user is not in opUsers. */
    OP_REQUIRED
}
