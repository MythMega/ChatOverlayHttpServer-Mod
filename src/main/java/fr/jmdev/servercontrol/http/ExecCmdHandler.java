package fr.jmdev.servercontrol.http;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import fr.jmdev.servercontrol.ServerControlMod;
import fr.jmdev.servercontrol.i18n.TranslationManager;
import fr.jmdev.servercontrol.logging.ModLogger;
import fr.jmdev.servercontrol.permissions.PermissionManager;
import fr.jmdev.servercontrol.permissions.PermissionResult;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Handles {@code POST /ExecCmd} requests.
 *
 * <p>Expected JSON body:
 * <pre>{ "Username": "string", "Cmd": "string (without slash)" }</pre>
 *
 * <p>The handler:
 * <ol>
 *   <li>Responds to OPTIONS pre-flight immediately with 200.</li>
 *   <li>Checks permissions via {@link PermissionManager}.</li>
 *   <li>On denial  : notifies all OPs and logs the attempt if debug is on.</li>
 *   <li>On success : executes the command, notifies all OPs, logs if debug is on.</li>
 *   <li>Always returns 200 with no body.</li>
 * </ol>
 */
public class ExecCmdHandler implements HttpHandler {

    private final PermissionManager  permissionManager;
    private final TranslationManager translationManager;
    private final ModLogger          logger;

    public ExecCmdHandler(PermissionManager permissionManager,
                          TranslationManager translationManager,
                          ModLogger logger) {
        this.permissionManager  = permissionManager;
        this.translationManager = translationManager;
        this.logger             = logger;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        HttpUtil.addCorsHeaders(exchange);

        // Handle CORS preflight
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            HttpUtil.sendEmpty(exchange, 200);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            HttpUtil.sendEmpty(exchange, 405);
            return;
        }

        try {
            JsonObject body = JsonParser.parseReader(
                    new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8)
            ).getAsJsonObject();

            String username = body.get("Username").getAsString().trim();
            String cmd      = body.get("Cmd").getAsString().trim();

            // Strip a leading slash if the caller accidentally included one
            if (cmd.startsWith("/")) cmd = cmd.substring(1);

            PermissionResult result = permissionManager.checkCommandPermission(username, cmd);

            if (result == PermissionResult.ALLOWED) {
                String notif = translationManager.translate("servercontrol.op.cmd_executed", username, cmd);
                logger.debug("Command ALLOWED: " + username + " -> /" + cmd);
                ServerControlMod.notifyOps(notif);
                ServerControlMod.executeMinecraftCommand(cmd);

            } else {
                String denyKey = switch (result) {
                    case BANNED_USER    -> "servercontrol.op.cmd_denied_banned_user";
                    case BANNED_COMMAND -> "servercontrol.op.cmd_denied_banned_cmd";
                    case OP_REQUIRED    -> "servercontrol.op.cmd_denied_op_required";
                    default             -> "servercontrol.op.cmd_denied_banned_user";
                };
                String notif = translationManager.translate(denyKey, username, cmd);
                logger.debug("Command DENIED (" + result.name() + "): " + username + " -> /" + cmd);
                ServerControlMod.notifyOps(notif);
            }

        } catch (Exception e) {
            logger.warn("Failed to process /ExecCmd: " + e.getMessage());
            if (ServerControlMod.getConfig().debug) {
                ServerControlMod.notifyOps("[ServerControl] /ExecCmd error: " + e.getMessage());
            }
        }

        HttpUtil.sendEmpty(exchange, 200);
    }
}
