package fr.jmdev.servercontrol.http;

import com.sun.net.httpserver.HttpServer;
import fr.jmdev.servercontrol.config.ModConfig;
import fr.jmdev.servercontrol.i18n.TranslationManager;
import fr.jmdev.servercontrol.logging.ModLogger;
import fr.jmdev.servercontrol.permissions.PermissionManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Manages the lifecycle of the embedded HTTP server.
 *
 * <p>The server binds to {@code localhost:{port}} only – it is never exposed to
 * the external network.  A cached thread pool is used so that concurrent requests
 * are handled without blocking the game loop.
 *
 * <p>Endpoints registered:
 * <ul>
 *   <li>{@code /ExecCmd} – execute a Minecraft command</li>
 *   <li>{@code /SendMsg} – send a chat message</li>
 * </ul>
 */
public class ModHttpServer {

    private HttpServer server;

    private final ModConfig          config;
    private final PermissionManager  permissionManager;
    private final TranslationManager translationManager;
    private final ModLogger          logger;

    public ModHttpServer(ModConfig config,
                         PermissionManager permissionManager,
                         TranslationManager translationManager,
                         ModLogger logger) {
        this.config             = config;
        this.permissionManager  = permissionManager;
        this.translationManager = translationManager;
        this.logger             = logger;
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    /** Starts the HTTP server. Logs a warning on failure (port already in use, etc.). */
    public void start() {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", config.port), 0);
            server.createContext("/ExecCmd", new ExecCmdHandler(permissionManager, translationManager, logger));
            server.createContext("/SendMsg", new SendMsgHandler(permissionManager, translationManager, logger));
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
            logger.info("HTTP server started on localhost:" + config.port);
        } catch (IOException e) {
            logger.error("Failed to start HTTP server on port " + config.port + ": " + e.getMessage());
            server = null;
        }
    }

    /** Stops the HTTP server immediately (0-second grace period). */
    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
            logger.info("HTTP server stopped.");
        }
    }

    /** @return {@code true} if the server is currently running. */
    public boolean isRunning() {
        return server != null;
    }
}
