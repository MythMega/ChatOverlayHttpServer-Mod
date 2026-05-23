package fr.jmdev.servercontrol.config;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Manages the ServerControl YAML configuration.
 * The config file is created automatically with full comments if it does not exist.
 */
public class ModConfig {

    public List<String> bannedCommandUsers;
    public List<String> bannedMessageUsers;
    public List<String> opUsers;
    public List<String> opRequiredCommands;
    public List<String> bannedCommands;
    public int port;
    public String language;
    public boolean streamServer;
    public boolean debug;

    private ModConfig() {}

    // -------------------------------------------------------------------------
    // Factory
    // -------------------------------------------------------------------------

    /** Returns an instance pre-filled with default values. */
    public static ModConfig defaults() {
        ModConfig cfg = new ModConfig();
        cfg.bannedCommandUsers  = new ArrayList<>();
        cfg.bannedMessageUsers  = new ArrayList<>();
        cfg.opUsers             = new ArrayList<>();
        cfg.opRequiredCommands  = new ArrayList<>();
        cfg.bannedCommands      = new ArrayList<>(Arrays.asList(
                "op", "ban", "ban-ip", "pardon", "pardon-ip", "stop", "restart", "kick"));
        cfg.port         = 6600;
        cfg.language     = "en";
        cfg.streamServer = true;
        cfg.debug        = false;
        return cfg;
    }

    // -------------------------------------------------------------------------
    // Load
    // -------------------------------------------------------------------------

    /**
     * Loads the config from {@code configPath}.
     * If the file does not exist, a default config is written and returned.
     */
    @SuppressWarnings("unchecked")
    public static ModConfig load(Path configPath) {
        if (!Files.exists(configPath)) {
            ModConfig def = defaults();
            def.save(configPath);
            return def;
        }

        try (Reader reader = Files.newBufferedReader(configPath)) {
            Yaml yaml = new Yaml();
            Map<String, Object> data = yaml.load(reader);
            if (data == null) {
                return defaults();
            }

            ModConfig cfg = defaults();

            Object v;

            v = data.get("bannedCommandUsers");
            if (v instanceof List)  cfg.bannedCommandUsers  = new ArrayList<>((List<String>) v);

            v = data.get("bannedMessageUsers");
            if (v instanceof List)  cfg.bannedMessageUsers  = new ArrayList<>((List<String>) v);

            v = data.get("opUsers");
            if (v instanceof List)  cfg.opUsers             = new ArrayList<>((List<String>) v);

            v = data.get("opRequiredCommands");
            if (v instanceof List)  cfg.opRequiredCommands  = new ArrayList<>((List<String>) v);

            v = data.get("bannedCommands");
            if (v instanceof List)  cfg.bannedCommands      = new ArrayList<>((List<String>) v);

            v = data.get("port");
            if (v instanceof Integer)     cfg.port = (Integer) v;
            else if (v instanceof String) { try { cfg.port = Integer.parseInt((String) v); } catch (NumberFormatException ignored) {} }

            v = data.get("language");
            if (v instanceof String) cfg.language = (String) v;

            v = data.get("streamServer");
            if (v instanceof Boolean)     cfg.streamServer = (Boolean) v;
            else if (v instanceof String) cfg.streamServer = Boolean.parseBoolean((String) v);

            v = data.get("debug");
            if (v instanceof Boolean)     cfg.debug = (Boolean) v;
            else if (v instanceof String) cfg.debug = Boolean.parseBoolean((String) v);

            return cfg;

        } catch (IOException e) {
            System.err.println("[ServerControl] Failed to load config: " + e.getMessage());
            return defaults();
        }
    }

    // -------------------------------------------------------------------------
    // Save
    // -------------------------------------------------------------------------

    /**
     * Writes the current config to disk, preserving all comments.
     */
    public void save(Path configPath) {
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, toYaml());
        } catch (IOException e) {
            System.err.println("[ServerControl] Failed to save config: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // YAML serialization (manual, to preserve comments)
    // -------------------------------------------------------------------------

    private String toYaml() {
        StringBuilder sb = new StringBuilder();
        sb.append("# ===== ServerControl Mod Configuration =====\n");
        sb.append("# Edit this file or use in-game /servercontrol commands.\n");
        sb.append("# Reload changes with: /servercontrol reload\n\n");

        sb.append("# List of usernames banned from executing commands via the HTTP API\n");
        sb.append("bannedCommandUsers:").append(listBlock(bannedCommandUsers)).append("\n\n");

        sb.append("# List of usernames banned from sending messages via the HTTP API\n");
        sb.append("bannedMessageUsers:").append(listBlock(bannedMessageUsers)).append("\n\n");

        sb.append("# List of usernames treated as OP by this mod (used for opRequiredCommands)\n");
        sb.append("opUsers:").append(listBlock(opUsers)).append("\n\n");

        sb.append("# Commands that require the user to be in opUsers to execute\n");
        sb.append("opRequiredCommands:").append(listBlock(opRequiredCommands)).append("\n\n");

        sb.append("# Commands that are always forbidden, regardless of the user\n");
        sb.append("# Default: op, ban, ban-ip, pardon, pardon-ip, stop, restart, kick\n");
        sb.append("bannedCommands:").append(listBlock(bannedCommands)).append("\n\n");

        sb.append("# Port for the internal HTTP server (default: 6600)\n");
        sb.append("port: ").append(port).append("\n\n");

        sb.append("# Language for in-game messages\n");
        sb.append("# Available values: en (English), fr (French), es (Spanish)\n");
        sb.append("# If the specified language file is missing, 'en' is used as fallback.\n");
        sb.append("# To change the language: set this value and run /servercontrol reload\n");
        sb.append("language: ").append(language).append("\n\n");

        sb.append("# If true, commands and messages received via the HTTP API are forwarded to Minecraft.\n");
        sb.append("# If false, messages are shown locally only; commands are ignored in client-only mode.\n");
        sb.append("streamServer: ").append(streamServer).append("\n\n");

        sb.append("# If true, all actions are logged in English to the server/client console.\n");
        sb.append("debug: ").append(debug).append("\n");

        return sb.toString();
    }

    /** Formats a list as a YAML block sequence, or inline '[]' if empty. */
    private static String listBlock(List<String> list) {
        if (list == null || list.isEmpty()) return " []";
        StringBuilder sb = new StringBuilder();
        for (String item : list) {
            sb.append("\n  - ").append(item);
        }
        return sb.toString();
    }
}
