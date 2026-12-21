package com.sk89q.worldguard.mod;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * The messages of one language. Each released jar ships one language and names it in
 * worldguard-build.properties, so every player sees that language whatever their client uses.
 */
public final class LangBundle {
    private static final Logger LOGGER = LogManager.getLogger("WorldGuard");
    private static final String DEFAULT_LOCALE = "en_us";

    private final Map<String, String> messages;

    private LangBundle(Map<String, String> messages) {
        this.messages = messages;
    }

    /** Reads /lang/&lt;locale&gt;.json from the classpath; a missing file gives an empty bundle. */
    public static LangBundle load(String locale) {
        String path = "/lang/" + locale + ".json";
        try (InputStream in = LangBundle.class.getResourceAsStream(path)) {
            if (in == null) {
                LOGGER.warn("Language file not found: " + path);
                return new LangBundle(Collections.emptyMap());
            }
            Type type = new TypeToken<Map<String, String>>() {}.getType();
            Map<String, String> map = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), type);
            return new LangBundle(map != null ? map : Collections.emptyMap());
        } catch (Exception e) {
            LOGGER.error("Failed to load language file " + path, e);
            return new LangBundle(Collections.emptyMap());
        }
    }

    /**
     * The language this jar was built for (worldguard-build.properties, key "language"). Without that
     * file (a dev run) it is the system property worldguard.lang, or en_us.
     */
    public static String buildLocale() {
        try (InputStream in = LangBundle.class.getResourceAsStream("/worldguard-build.properties")) {
            if (in != null) {
                Properties props = new Properties();
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                String language = props.getProperty("language");
                if (language != null && !language.isBlank()) {
                    return language.trim();
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to read worldguard-build.properties", e);
        }
        return System.getProperty("worldguard.lang", DEFAULT_LOCALE);
    }

    /** The message for key, formatted with args; the key itself when the message is missing. */
    public String get(String key, Object... args) {
        String template = messages.get(key);
        if (template == null) {
            return key;
        }
        return args.length > 0 ? String.format(template, args) : template;
    }

    public Set<String> keys() {
        return Collections.unmodifiableSet(messages.keySet());
    }
}
