package fr.jmdev.servercontrol.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fr.jmdev.servercontrol.ServerControlMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Registers all {@code /servercontrol} commands on the server side and
 * provides the shared business-logic methods used by both server and client
 * command registrations.
 *
 * <p>All logic methods return a feedback string (already translated) so the
 * caller only needs to forward it to the appropriate command source.
 */
public final class ServerControlCommands {

    private ServerControlCommands() {}

    // =========================================================================
    // Business-logic helpers  (called from server AND client registrations)
    // =========================================================================

    public static String doBanMessageUser(String pseudo) {
        List<String> list = ServerControlMod.getConfig().bannedMessageUsers;
        if (!containsIgnoreCase(list, pseudo)) list.add(pseudo);
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.ban_message_user", pseudo);
    }

    public static String doUnbanMessageUser(String pseudo) {
        ServerControlMod.getConfig().bannedMessageUsers.removeIf(s -> s.equalsIgnoreCase(pseudo));
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.unban_message_user", pseudo);
    }

    public static String doBanCommandUser(String pseudo) {
        List<String> list = ServerControlMod.getConfig().bannedCommandUsers;
        if (!containsIgnoreCase(list, pseudo)) list.add(pseudo);
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.ban_command_user", pseudo);
    }

    public static String doUnbanCommandUser(String pseudo) {
        ServerControlMod.getConfig().bannedCommandUsers.removeIf(s -> s.equalsIgnoreCase(pseudo));
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.unban_command_user", pseudo);
    }

    public static String doBanCommand(String cmd) {
        List<String> list = ServerControlMod.getConfig().bannedCommands;
        if (!containsIgnoreCase(list, cmd)) list.add(cmd);
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.ban_command", cmd);
    }

    public static String doUnbanCommand(String cmd) {
        ServerControlMod.getConfig().bannedCommands.removeIf(s -> s.equalsIgnoreCase(cmd));
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.unban_command", cmd);
    }

    public static String doSetStreamServer(boolean value) {
        ServerControlMod.getConfig().streamServer = value;
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.stream_server", value);
    }

    public static String doSetDebugMode(boolean value) {
        ServerControlMod.getConfig().debug = value;
        ServerControlMod.getModLogger().updateConfig(ServerControlMod.getConfig());
        ServerControlMod.getConfig().save(ServerControlMod.getConfigPath());
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.debug_mode", value);
    }

    public static String doReload() {
        ServerControlMod.reloadConfig();
        return ServerControlMod.getTranslationManager().translate("servercontrol.cmd.reload");
    }

    // =========================================================================
    // Server-side command registration
    // =========================================================================

    /**
     * Registers the full {@code /servercontrol} command tree on the server.
     * Requires at least OP level 2 to use any sub-command.
     */
    public static void registerServerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            literal("servercontrol")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))

                // /servercontrol ban-message-user <pseudo>
                .then(literal("ban-message-user")
                    .then(argument("pseudo", StringArgumentType.word())
                        .executes(ctx -> {
                            String msg = doBanMessageUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol unban-message-user <pseudo>
                .then(literal("unban-message-user")
                    .then(argument("pseudo", StringArgumentType.word())
                        .suggests((ctx, b) -> suggest(b, ServerControlMod.getConfig().bannedMessageUsers))
                        .executes(ctx -> {
                            String msg = doUnbanMessageUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol ban-command-user <pseudo>
                .then(literal("ban-command-user")
                    .then(argument("pseudo", StringArgumentType.word())
                        .executes(ctx -> {
                            String msg = doBanCommandUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol unban-command-user <pseudo>
                .then(literal("unban-command-user")
                    .then(argument("pseudo", StringArgumentType.word())
                        .suggests((ctx, b) -> suggest(b, ServerControlMod.getConfig().bannedCommandUsers))
                        .executes(ctx -> {
                            String msg = doUnbanCommandUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol ban-command <cmd>
                .then(literal("ban-command")
                    .then(argument("cmd", StringArgumentType.word())
                        .executes(ctx -> {
                            String msg = doBanCommand(StringArgumentType.getString(ctx, "cmd"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol unban-command <cmd>
                .then(literal("unban-command")
                    .then(argument("cmd", StringArgumentType.word())
                        .suggests((ctx, b) -> suggest(b, ServerControlMod.getConfig().bannedCommands))
                        .executes(ctx -> {
                            String msg = doUnbanCommand(StringArgumentType.getString(ctx, "cmd"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol stream-server <true|false>
                .then(literal("stream-server")
                    .then(argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            String msg = doSetStreamServer(BoolArgumentType.getBool(ctx, "value"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol debug-mode <true|false>
                .then(literal("debug-mode")
                    .then(argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            String msg = doSetDebugMode(BoolArgumentType.getBool(ctx, "value"));
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })
                    )
                )

                // /servercontrol reload
                .then(literal("reload")
                    .executes(ctx -> {
                        String msg = doReload();
                        ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                        return 1;
                    })
                )
        );
    }

    // =========================================================================
    // Shared autocomplete helper
    // =========================================================================

    public static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, List<String> options) {
        String remaining = builder.getRemaining().toLowerCase();
        options.stream()
               .filter(s -> s.toLowerCase().startsWith(remaining))
               .forEach(builder::suggest);
        return builder.buildFuture();
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        return list.stream().anyMatch(s -> s.equalsIgnoreCase(value));
    }
}
