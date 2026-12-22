package com.sk89q.worldguard.mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * One-time upgrade for servers from before 1.6.2, where every dimension used the data of the
 * main world. Nothing recorded which dimension a region was made in, so each dimension gets a
 * copy: no place loses its protection, and admins can remove what they do not need.
 */
public final class DimensionSplit {
    /** Present in the worlds folder once the split is done; later dimensions start empty. */
    static final String MARKER = ".dimensions-split";

    private static final List<String> FILES = List.of("regions.yml", "config.yml", "blacklist.txt");

    private DimensionSplit() {}

    /** @return the worlds that received a copy; empty if there was nothing to do */
    public static List<String> run(Path worldsDir, String mainWorld, Collection<String> otherWorlds) throws IOException {
        Path marker = worldsDir.resolve(MARKER);
        if (Files.exists(marker)) {
            return List.of();
        }
        List<String> copied = new ArrayList<>();
        for (String world : otherWorlds) {
            boolean any = false;
            for (String file : FILES) {
                any |= copy(worldsDir.resolve(mainWorld).resolve(file), worldsDir.resolve(world).resolve(file));
            }
            if (any) {
                copied.add(world);
            }
        }
        Files.createDirectories(worldsDir);
        Files.createFile(marker);
        return copied;
    }

    private static boolean copy(Path from, Path to) throws IOException {
        if (!hasContent(from) || hasContent(to)) {
            return false;
        }
        Files.createDirectories(to.getParent());
        // Through a temporary file, so an interrupted copy is not taken for finished data.
        Path temp = to.resolveSibling(to.getFileName() + ".split-tmp");
        Files.copy(from, temp, StandardCopyOption.REPLACE_EXISTING);
        Files.move(temp, to, StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    private static boolean hasContent(Path file) throws IOException {
        return Files.isRegularFile(file) && Files.size(file) > 0;
    }
}
