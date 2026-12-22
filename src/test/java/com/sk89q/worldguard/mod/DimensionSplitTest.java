package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DimensionSplitTest {

    @TempDir
    Path worlds;

    private Path write(String world, String file, String text) throws IOException {
        Path path = worlds.resolve(world).resolve(file);
        Files.createDirectories(path.getParent());
        return Files.writeString(path, text);
    }

    private String read(String world, String file) throws IOException {
        return Files.readString(worlds.resolve(world).resolve(file));
    }

    @Test
    void copiesSharedDataToEveryOtherDimension() throws IOException {
        write("world", "regions.yml", "regions: old");
        write("world", "config.yml", "config: old");
        write("world", "blacklist.txt", "old");

        List<String> copied = DimensionSplit.run(worlds, "world", List.of("world_nether", "world_the_end"));

        assertEquals(List.of("world_nether", "world_the_end"), copied);
        assertEquals("regions: old", read("world_nether", "regions.yml"));
        assertEquals("config: old", read("world_the_end", "config.yml"));
        assertEquals("old", read("world_the_end", "blacklist.txt"));
        assertEquals("regions: old", read("world", "regions.yml"));
    }

    @Test
    void runsOnlyOnceSoALaterDimensionStartsEmpty() throws IOException {
        write("world", "regions.yml", "regions: old");
        DimensionSplit.run(worlds, "world", List.of("world_nether"));

        List<String> copied = DimensionSplit.run(worlds, "world", List.of("world_nether", "world_mymod@new"));

        assertEquals(List.of(), copied);
        assertTrue(Files.exists(worlds.resolve("world_nether/regions.yml")));
        assertFalse(Files.exists(worlds.resolve("world_mymod@new")));
    }

    @Test
    void keepsDataADimensionAlreadyHas() throws IOException {
        write("world", "regions.yml", "regions: old");
        write("world", "config.yml", "config: old");
        write("world_nether", "regions.yml", "regions: nether");
        write("world_nether", "config.yml", "");

        DimensionSplit.run(worlds, "world", List.of("world_nether"));

        assertEquals("regions: nether", read("world_nether", "regions.yml"));
        assertEquals("config: old", read("world_nether", "config.yml"), "an empty file holds no settings");
    }

    @Test
    void newServerHasNothingToCopyAndIsMarkedDone() throws IOException {
        assertEquals(List.of(), DimensionSplit.run(worlds.resolve("worlds"), "world", List.of("world_nether")));

        Path regions = worlds.resolve("worlds/world/regions.yml");
        Files.createDirectories(regions.getParent());
        Files.writeString(regions, "regions: overworld only");
        assertEquals(List.of(), DimensionSplit.run(worlds.resolve("worlds"), "world", List.of("world_nether")));
        assertFalse(Files.exists(worlds.resolve("worlds/world_nether")));
        assertTrue(Files.exists(worlds.resolve("worlds/" + DimensionSplit.MARKER)));
    }
}
