package fr.jmdev.servercontrol.client;

import fr.jmdev.servercontrol.ServerControlMod;
import fr.jmdev.servercontrol.client.commands.ClientServerControlCommands;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client entry point for ServerControl.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Register the {@code /servercontrol} client-side commands (works on vanilla servers).</li>
 *   <li>Register the three client callbacks required by {@link ServerControlMod}:
 *     <ol>
 *       <li>{@code clientNotifier} – shows OP notifications to the local player.</li>
 *       <li>{@code clientCommandExecutor} – sends a command to the connected server.</li>
 *       <li>{@code clientMessageSender} – broadcasts or shows a chat message locally.</li>
 *     </ol>
 *   </li>
 * </ul>
 *
 * <p>None of the callbacks block; they always schedule work on the client thread via
 * {@code MinecraftClient#execute}.
 */
public class ServerControlModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        // ── Register client-side /servercontrol commands ──────────────────────
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                ClientServerControlCommands.register(dispatcher));

        // ── OP notification: show message to local player ─────────────────────
        ServerControlMod.setClientNotifier(message -> {
            Minecraft client = Minecraft.getInstance();
            client.execute(() -> {
                if (client.player != null) {
                    client.player.sendSystemMessage(Component.literal(message));
                }
            });
        });

        // ── Command executor: forward command to connected server ─────────────
        ServerControlMod.setClientCommandExecutor(cmd -> {
            Minecraft client = Minecraft.getInstance();
            client.execute(() -> {
                if (client.player == null || client.getConnection() == null) return;
                // Strip leading slash if present
                String clean = cmd.startsWith("/") ? cmd.substring(1) : cmd;
                client.getConnection().sendCommand(clean);
                ServerControlMod.getModLogger().debug("Client forwarded command to server: /" + clean);
            });
        });

        // ── Message sender: stream to server OR display locally ───────────────
        ServerControlMod.setClientMessageSender(formatted -> {
            Minecraft client = Minecraft.getInstance();
            client.execute(() -> {
                if (client.player == null) return;

                if (ServerControlMod.getConfig().streamServer) {
                    // Send to the connected Minecraft server as a chat message
                    if (client.getConnection() != null) {
                        client.getConnection().sendChat(formatted);
                        ServerControlMod.getModLogger().debug("Client streamed message to server: " + formatted);
                    }
                } else {
                    // Display only in the local HUD (no server involvement)
                    client.gui.getChat().addClientSystemMessage(Component.literal(formatted));
                    ServerControlMod.getModLogger().debug("Client displayed message locally: " + formatted);
                }
            });
        });

        ServerControlMod.getModLogger().debug("Client callbacks registered.");
    }
}
