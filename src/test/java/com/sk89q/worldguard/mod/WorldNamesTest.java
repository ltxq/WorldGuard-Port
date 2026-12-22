package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldNamesTest {

    @Test
    void overworldKeepsTheLevelNameSoExistingDataStaysValid() {
        assertEquals("world", WorldNames.of("world", "minecraft:overworld"));
    }

    @Test
    void vanillaDimensionsUseBukkitNames() {
        assertEquals("world_nether", WorldNames.of("world", "minecraft:the_nether"));
        assertEquals("world_the_end", WorldNames.of("world", "minecraft:the_end"));
    }

    @Test
    void modDimensionIsOneFolderName() {
        assertEquals("world_mymod@caves+deep", WorldNames.of("world", "mymod:caves/deep"));
    }

    @Test
    void similarModDimensionsDoNotShareAName() {
        assertNotEquals(WorldNames.of("world", "a:b_c"), WorldNames.of("world", "a_b:c"));
        assertNotEquals(WorldNames.of("world", "a:b/c"), WorldNames.of("world", "a:b_c"));
    }
}
