package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Released Fabric jars run with intermediary class names (net.minecraft.class_1548), so matching
 * Minecraft classes by name only works in a dev run. Use instanceof instead.
 */
class NoClassNameMatchingTest {

    @Test
    void sourcesDoNotMatchMinecraftClassesByName() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<String> offenders = files.filter(p -> p.toString().endsWith(".java"))
                .filter(p -> {
                    try {
                        return Files.readString(p).contains("getClass().getName()");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertEquals(List.of(), offenders);
        }
    }
}
