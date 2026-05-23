package fr.jmdev.servercontrol.client.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.jmdev.servercontrol.ServerControlMod;
import fr.jmdev.servercontrol.commands.ServerControlCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/**
 * Registers the {@code /servercontrol} command tree on the <em>client</em> side.
 *
 * <p>These commands are intercepted before being sent to the server, which means
 * they work even when the mod is installed client-only on a vanilla server.
 * All business logic is delegated to {@link ServerControlCommands} so that there
 * is a single source of truth.
 */
public final class ClientServerControlCommands {

    private ClientServerControlCommands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(
            ClientCommands.literal("servercontrol")

                // /servercontrol ban-message-user <pseudo>
                .then(ClientCommands.literal("ban-message-user")
                    .then(ClientCommands.argument("pseudo", StringArgumentType.word())
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doBanMessageUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol unban-message-user <pseudo>
                .then(ClientCommands.literal("unban-message-user")
                    .then(ClientCommands.argument("pseudo", StringArgumentType.word())
                        .suggests((ctx, b) -> ServerControlCommands.suggest(b, ServerControlMod.getConfig().bannedMessageUsers))
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doUnbanMessageUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol ban-command-user <pseudo>
                .then(ClientCommands.literal("ban-command-user")
                    .then(ClientCommands.argument("pseudo", StringArgumentType.word())
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doBanCommandUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol unban-command-user <pseudo>
                .then(ClientCommands.literal("unban-command-user")
                    .then(ClientCommands.argument("pseudo", StringArgumentType.word())
                        .suggests((ctx, b) -> ServerControlCommands.suggest(b, ServerControlMod.getConfig().bannedCommandUsers))
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doUnbanCommandUser(StringArgumentType.getString(ctx, "pseudo"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol ban-command <cmd>
                .then(ClientCommands.literal("ban-command")
                    .then(ClientCommands.argument("cmd", StringArgumentType.word())
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doBanCommand(StringArgumentType.getString(ctx, "cmd"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol unban-command <cmd>
                .then(ClientCommands.literal("unban-command")
                    .then(ClientCommands.argument("cmd", StringArgumentType.word())
                        .suggests((ctx, b) -> ServerControlCommands.suggest(b, ServerControlMod.getConfig().bannedCommands))
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doUnbanCommand(StringArgumentType.getString(ctx, "cmd"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol stream-server <true|false>
                .then(ClientCommands.literal("stream-server")
                    .then(ClientCommands.argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doSetStreamServer(BoolArgumentType.getBool(ctx, "value"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol debug-mode <true|false>
                .then(ClientCommands.literal("debug-mode")
                    .then(ClientCommands.argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            String msg = ServerControlCommands.doSetDebugMode(BoolArgumentType.getBool(ctx, "value"));
                            ctx.getSource().sendFeedback(Component.literal(msg));
                            return 1;
                        })
                    )
                )

                // /servercontrol reload
                .then(ClientCommands.literal("reload")
                    .executes(ctx -> {
                        String msg = ServerControlCommands.doReload();
                        ctx.getSource().sendFeedback(Component.literal(msg));
                        return 1;
                    })
                )
        );
    }
}
