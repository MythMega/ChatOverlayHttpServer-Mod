package fr.jmdev.servercontrol.i18n;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads and serves translations from embedded JSON language files.
 * Language files are stored at: /servercontrol/lang/{lang}.json
 * Falls back to English if the requested language is unavailable or a key is missing.
 */
public class TranslationManager {

    private static final String LANG_PATH   = "/servercontrol/lang/";
    private static final String FALLBACK    = "en";
    private static final Gson   GSON        = new Gson();

    /** English fallback translations (always loaded). */
    private final Map<String, String> fallback     = new HashMap<>();
    /** Active language translations. */
    private final Map<String, String> translations = new HashMap<>();

    public TranslationManager(String language) {
        loadLang(FALLBACK, fallback);
        load(language);
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Switches to the given language.
     * If the language file is missing, the manager continues using English.
     */
    public void load(String language) {
        translations.clear();
        if (language == null || language.isBlank() || !loadLang(language, translations)) {
            translations.putAll(fallback);
        }
    }

    /**
     * Returns the translation for {@code key}, formatted with {@code args} via {@link MessageFormat}.
     * Falls back to English if the key is absent in the active language.
     * Returns the bare key if no translation exists at all.
     */
    public String translate(String key, Object... args) {
        String raw = translations.getOrDefault(key, fallback.getOrDefault(key, key));
        if (args.length == 0) return raw;
        try {
            return MessageFormat.format(raw, args);
        } catch (Exception e) {
            return raw; // Return unformatted on error rather than crashing
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private boolean loadLang(String lang, Map<String, String> target) {
        String path = LANG_PATH + lang + ".json";
        InputStream is = TranslationManager.class.getResourceAsStream(path);
        if (is == null) return false;
        try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json == null) return false;
            json.entrySet().forEach(e -> target.put(e.getKey(), e.getValue().getAsString()));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
