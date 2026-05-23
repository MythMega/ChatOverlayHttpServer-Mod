package fr.jmdev.servercontrol.http;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import fr.jmdev.servercontrol.ServerControlMod;
import fr.jmdev.servercontrol.i18n.TranslationManager;
import fr.jmdev.servercontrol.logging.ModLogger;
import fr.jmdev.servercontrol.permissions.PermissionManager;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Handles {@code POST /SendMsg} requests.
 *
 * <p>Expected JSON body:
 * <pre>{ "Username": "string", "Msg": "string" }</pre>
 *
 * <p>Message format in chat: {@code [Username] Msg}
 *
 * <p>Behaviour:
 * <ul>
 *   <li>Denied users: OPs are notified, message is dropped.</li>
 *   <li>{@code streamServer=true}  : message is forwarded to Minecraft (broadcast on server / sent
 *       as chat by the local player on vanilla server).</li>
 *   <li>{@code streamServer=false} : message is shown only in the local client HUD.</li>
 * </ul>
 */
public class SendMsgHandler implements HttpHandler {

    private final PermissionManager  permissionManager;
    private final TranslationManager translationManager;
    private final ModLogger          logger;

    public SendMsgHandler(PermissionManager permissionManager,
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
            String msg      = body.get("Msg").getAsString();

            if (!permissionManager.canSendMessage(username)) {
                String notif = translationManager.translate("servercontrol.op.msg_denied_banned_user", username);
                logger.debug("Message DENIED (banned user): " + username);
                ServerControlMod.notifyOps(notif);
                HttpUtil.sendEmpty(exchange, 200);
                return;
            }

            // Accepted
            logger.debug("Message ACCEPTED from " + username + ": " + msg);
            ServerControlMod.sendChatMessage(username, msg);

        } catch (Exception e) {
            logger.warn("Failed to process /SendMsg: " + e.getMessage());
            if (ServerControlMod.getConfig().debug) {
                ServerControlMod.notifyOps("[ServerControl] /SendMsg error: " + e.getMessage());
            }
        }

        HttpUtil.sendEmpty(exchange, 200);
    }
}
