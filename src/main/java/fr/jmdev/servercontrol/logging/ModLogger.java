package fr.jmdev.servercontrol.logging;

import fr.jmdev.servercontrol.config.ModConfig;
import org.slf4j.Logger;

/**
 * Wraps SLF4J to provide debug-aware logging for ServerControl.
 * All debug messages are in English and are only printed when {@code debug = true}.
 */
public class ModLogger {

    private final Logger logger;
    private ModConfig config;

    public ModLogger(Logger logger, ModConfig config) {
        this.logger = logger;
        this.config = config;
    }

    /** Call this after a config reload so debug flag stays current. */
    public void updateConfig(ModConfig config) {
        this.config = config;
    }

    // -------------------------------------------------------------------------
    // Logging methods
    // -------------------------------------------------------------------------

    /** Only logs when {@code debug = true} in config. Always in English. */
    public void debug(String message) {
        if (config.debug) {
            logger.info("[ServerControl DEBUG] " + message);
        }
    }

    /** Always logs, regardless of debug flag. */
    public void info(String message) {
        logger.info("[ServerControl] " + message);
    }

    /** Always logs as a warning. */
    public void warn(String message) {
        logger.warn("[ServerControl] " + message);
    }

    /** Always logs as an error. */
    public void error(String message) {
        logger.error("[ServerControl] " + message);
    }
}
