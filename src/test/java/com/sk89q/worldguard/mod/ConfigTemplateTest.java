package com.sk89q.worldguard.mod;

import com.sk89q.util.yaml.YAMLFormat;
import com.sk89q.util.yaml.YAMLProcessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTemplateTest {

    @TempDir
    Path dir;

    @Test
    void explainsSectionsAndStaysReadable() throws Exception {
        Path file = Files.createFile(dir.resolve("config.yml"));
        YAMLProcessor config = new YAMLProcessor(file.toFile(), true, YAMLFormat.EXTENDED);
        config.load();
        config.getBoolean("mobs.block-creeper-explosions", false);
        config.getBoolean("regions.enable", true);

        ConfigTemplate.addComments(config);
        config.save();

        String text = Files.readString(file);
        assertTrue(text.matches("(?s).*# [^\\n]+\\nmobs:.*"), text);
        assertTrue(text.matches("(?s).*# [^\\n]+\\nregions:.*"), text);
        YAMLProcessor again = new YAMLProcessor(file.toFile(), false, YAMLFormat.EXTENDED);
        again.load();
        assertTrue(again.getBoolean("regions.enable", false));
    }

    /** Lists without a default are not written by themselves. */
    @Test
    void everyListOptionIsShown() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/sk89q/worldguard/mod/ModWorldConfiguration.java"));
        java.util.regex.Matcher lists = java.util.regex.Pattern.compile("getStringList\\(\"([^\"]+)\", null\\)").matcher(source);
        YAMLProcessor config = new YAMLProcessor(Files.createFile(dir.resolve("config.yml")).toFile(), true, YAMLFormat.EXTENDED);
        config.load();
        config.setProperty("mobs.block-creature-spawn", java.util.List.of("minecraft:bat"));

        ConfigTemplate.addComments(config);

        int count = 0;
        while (lists.find()) {
            count++;
            assertNotNull(config.getProperty(lists.group(1)), lists.group(1));
        }
        assertTrue(count > 5);
        config.save();
        assertFalse(Files.readString(dir.resolve("config.yml")).contains("&id"), "lists must not be linked to each other");
        assertEquals(java.util.List.of("minecraft:bat"), config.getProperty("mobs.block-creature-spawn"));
    }
}
