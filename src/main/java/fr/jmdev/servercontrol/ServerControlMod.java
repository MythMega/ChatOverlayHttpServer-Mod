package fr.jmdev.servercontrol;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.jmdev.servercontrol.commands.ServerControlCommands;
import fr.jmdev.servercontrol.config.ModConfig;
import fr.jmdev.servercontrol.http.ModHttpServer;
import fr.jmdev.servercontrol.i18n.TranslationManager;
import fr.jmdev.servercontrol.logging.ModLogger;
import fr.jmdev.servercontrol.permissions.PermissionManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Main entry point for the ServerControl mod.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Load configuration from {@code Config/ServerControl/config.yml}</li>
 *   <li>Initialise all subsystems (logger, translations, permissions, HTTP server)</li>
 *   <li>Register Fabric lifecycle and command events</li>
 *   <li>Expose static helpers for HTTP handlers (thread-safe fire-and-forget)</li>
 * </ul>
 *
 * <p>Client-only callbacks ({@link #setClientNotifier}, {@link #setClientCommandExecutor},
 * {@link #setClientMessageSender}) are registered from {@code ServerControlModClient}
 * so that this class never directly references {@code MinecraftClient}.
 */
public class ServerControlMod implements ModInitializer {

    public static final String MOD_ID = "server-control-mod";

    // -------------------------------------------------------------------------
    // Static state
    // -------------------------------------------------------------------------

    private static Path             configPath;
    private static ModConfig        config;
    private static ModLogger        modLogger;
    private static TranslationManager translationManager;
    private static PermissionManager permissionManager;
    private static ModHttpServer    httpServer;

    /** Set by SERVER_STARTED / cleared by SERVER_STOPPING. Volatile for HTTP-thread visibility. */
    private static volatile MinecraftServer currentServer;

    // Client-side callbacks – set from ServerControlModClient (client sourceset).
    private static volatile Consumer<String> clientNotifier;
    private static volatile Consumer<String> clientCommandExecutor;
    private static volatile Consumer<String> clientMessageSender;

    // -------------------------------------------------------------------------
    // ModInitializer
    // -------------------------------------------------------------------------

    @Override
    public void onInitialize() {
        configPath = FabricLoader.getInstance().getGameDir().resolve("Config/ServerControl/config.yml");
        config     = ModConfig.load(configPath);

        modLogger          = new ModLogger(LoggerFactory.getLogger(MOD_ID), config);
        translationManager = new TranslationManager(config.language);
        permissionManager  = new PermissionManager(config);

        httpServer = new ModHttpServer(config, permissionManager, translationManager, modLogger);
        httpServer.start();

        // Track the running Minecraft server instance
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            currentServer = server;
            modLogger.debug("Minecraft server started, HTTP commands will be executed server-side.");
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            currentServer = null;
            modLogger.debug("Minecraft server stopping.");
        });

        // Register /servercontrol commands (server-side)
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                ServerControlCommands.registerServerCommands(dispatcher));

        modLogger.info("ServerControl initialised. HTTP server listening on localhost:" + config.port);
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    public static ModConfig getConfig()                    { return config; }
    public static Path      getConfigPath()                { return configPath; }
    public static ModLogger getModLogger()                 { return modLogger; }
    public static TranslationManager getTranslationManager() { return translationManager; }
    public static PermissionManager  getPermissionManager()  { return permissionManager; }
    public static MinecraftServer    getCurrentServer()       { return currentServer; }

    // -------------------------------------------------------------------------
    // Client-side callback registration (called from ServerControlModClient)
    // -------------------------------------------------------------------------

    public static void setClientNotifier(Consumer<String> notifier)             { clientNotifier        = notifier; }
    public static void setClientCommandExecutor(Consumer<String> executor)      { clientCommandExecutor = executor; }
    public static void setClientMessageSender(Consumer<String> sender)          { clientMessageSender   = sender; }

    // -------------------------------------------------------------------------
    // Shared actions (called from HTTP handlers – run on HTTP thread)
    // -------------------------------------------------------------------------

    /**
     * Sends {@code message} to every online player that has OP status.
     * On server: dispatches on the server thread.
     * Client-only: delegates to the registered client notifier.
     */
    public static void notifyOps(String message) {
        MinecraftServer server = currentServer;
        if (server != null) {
            final PlayerList playerList = server.getPlayerList();
            server.execute(() -> {
                for (ServerPlayer player : playerList.getPlayers()) {
                    if (playerList.isOp(player.nameAndId())) {
                        player.sendSystemMessage(Component.literal(message));
                    }
                }
            });
        } else if (clientNotifier != null) {
            clientNotifier.accept(message);
        }
    }

    /**
     * Executes {@code cmd} (without leading slash) on Minecraft.
     * Respects the {@code streamServer} flag: if false, the command is ignored.
     */
    public static void executeMinecraftCommand(String cmd) {
        if (!config.streamServer) {
            modLogger.debug("Command ignored (streamServer=false): /" + cmd);
            return;
        }
        MinecraftServer server = currentServer;
        if (server != null) {
            server.execute(() -> {
                try {
                    server.getCommands().getDispatcher().execute(cmd, server.createCommandSourceStack());
                    modLogger.debug("Executed server command: /" + cmd);
                } catch (CommandSyntaxException e) {
                    modLogger.warn("CommandSyntaxException executing '" + cmd + "': " + e.getMessage());
                    notifyOps("[ServerControl] Command /" + cmd + " failed: " + e.getMessage());
                }
            });
        } else if (clientCommandExecutor != null) {
            clientCommandExecutor.accept(cmd);
        } else {
            modLogger.debug("No server or client executor available for command: /" + cmd);
        }
    }

    /**
     * Broadcasts {@code "[username] msg"} in Minecraft chat.
     * Server: sends to all players.
     * Client-only: delegates to the registered message sender (stream / local).
     */
    public static void sendChatMessage(String username, String msg) {
        String formatted = "[" + username + "] " + msg;
        MinecraftServer server = currentServer;
        if (config.streamServer && server != null) {
            // Dedicated or integrated server with streaming enabled: broadcast to all players (gray)
            server.execute(() ->
                server.getPlayerList().broadcastSystemMessage(
                    Component.literal(formatted).withStyle(ChatFormatting.GRAY), false)
            );
            modLogger.debug("Broadcast message: " + formatted);
        } else if (clientMessageSender != null) {
            // Client present (client-only on vanilla, or integrated server with streamServer=false)
            clientMessageSender.accept(formatted);
        } else {
            modLogger.debug("Message suppressed (streamServer=false, dedicated server): " + formatted);
        }
    }

    // -------------------------------------------------------------------------
    // Config reload
    // -------------------------------------------------------------------------

    /**
     * Reloads the config file from disk and restarts the HTTP server if the port changed.
     */
    public static void reloadConfig() {
        int  oldPort = config.port;
        config = ModConfig.load(configPath);

        modLogger.updateConfig(config);
        translationManager.load(config.language);
        permissionManager.updateConfig(config);

        if (config.port != oldPort) {
            modLogger.info("Port changed from " + oldPort + " to " + config.port + " – restarting HTTP server.");
            if (httpServer != null) httpServer.stop();
            httpServer = new ModHttpServer(config, permissionManager, translationManager, modLogger);
            httpServer.start();
        }
        modLogger.info("Configuration reloaded (language=" + config.language
                + ", port=" + config.port
                + ", streamServer=" + config.streamServer
                + ", debug=" + config.debug + ").");
    }
}