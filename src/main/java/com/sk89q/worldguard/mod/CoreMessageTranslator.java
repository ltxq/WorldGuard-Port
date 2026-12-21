package com.sk89q.worldguard.mod;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sk89q.worldedit.util.formatting.text.Component;
import com.sk89q.worldedit.util.formatting.text.TextComponent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Translates the English messages of worldguard-core (output of /rg and friends) using the
 * table /lang/core_&lt;locale&gt;.json. Keys are English texts where %s stands for any value;
 * values are the translation with the captured values put back in order. Text that matches no
 * entry is returned unchanged.
 */
public final class CoreMessageTranslator {
    private static final Logger LOGGER = LogManager.getLogger("WorldGuard");
    private static final boolean LOG_UNTRANSLATED = Boolean.getBoolean("worldguard.logUntranslated");
    private static volatile CoreMessageTranslator forBuild;

    private final Map<String, String> exact = new HashMap<>();
    private final Map<Pattern, String> patterns = new LinkedHashMap<>();
    private final Set<String> reported = ConcurrentHashMap.newKeySet();

    private CoreMessageTranslator(Map<String, String> table) {
        for (Map.Entry<String, String> e : table.entrySet()) {
            if (e.getKey().contains("%s")) {
                patterns.put(toPattern(e.getKey()), e.getValue());
            } else {
                exact.put(e.getKey(), e.getValue());
            }
        }
    }

    /** Reads /lang/core_&lt;locale&gt;.json; without that file the translator changes nothing. */
    public static CoreMessageTranslator load(String locale) {
        try (InputStream in = CoreMessageTranslator.class.getResourceAsStream("/lang/core_" + locale + ".json")) {
            if (in == null) {
                return new CoreMessageTranslator(Map.of());
            }
            Map<String, String> table = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<LinkedHashMap<String, String>>() {}.getType());
            return new CoreMessageTranslator(table != null ? table : Map.of());
        } catch (Exception e) {
            LOGGER.error("Failed to load core message table for " + locale, e);
            return new CoreMessageTranslator(Map.of());
        }
    }

    /** The translator for the language this jar was built for. */
    public static CoreMessageTranslator forBuild() {
        CoreMessageTranslator t = forBuild;
        if (t == null) {
            t = load(LangBundle.buildLocale());
            forBuild = t;
        }
        return t;
    }

    public String translate(String text) {
        if (text == null || text.isEmpty() || (exact.isEmpty() && patterns.isEmpty())) {
            return text;
        }
        String hit = exact.get(text);
        if (hit != null) {
            return hit;
        }
        for (Map.Entry<Pattern, String> e : patterns.entrySet()) {
            Matcher m = e.getKey().matcher(text);
            if (m.matches()) {
                return fill(e.getValue(), m);
            }
        }
        if (LOG_UNTRANSLATED && text.chars().anyMatch(Character::isLetter) && reported.add(text)) {
            LOGGER.info("[Untranslated] " + text);
        }
        return text;
    }

    /** Translates every text node of the tree, keeping styles, events and structure. */
    public Component translate(Component component) {
        if (exact.isEmpty() && patterns.isEmpty()) {
            return component;
        }
        Component result = component;
        if (result instanceof TextComponent text) {
            String translated = translate(text.content());
            if (!translated.equals(text.content())) {
                result = text.content(translated);
            }
        }
        List<Component> children = result.children();
        if (!children.isEmpty()) {
            List<Component> translatedChildren = new ArrayList<>(children.size());
            for (Component child : children) {
                translatedChildren.add(translate(child));
            }
            result = result.children(translatedChildren);
        }
        return result;
    }

    private static Pattern toPattern(String key) {
        StringBuilder regex = new StringBuilder();
        String[] parts = key.split("%s", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) regex.append("(.*?)");
            if (!parts[i].isEmpty()) regex.append(Pattern.quote(parts[i]));
        }
        return Pattern.compile(regex.toString(), Pattern.DOTALL);
    }

    private static String fill(String template, Matcher m) {
        StringBuilder out = new StringBuilder();
        int group = 1;
        int from = 0;
        for (int at = template.indexOf("%s"); at >= 0; at = template.indexOf("%s", from)) {
            out.append(template, from, at);
            out.append(group <= m.groupCount() ? m.group(group++) : "");
            from = at + 2;
        }
        out.append(template.substring(from));
        return out.toString();
    }
}
