package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BuildPermissionsTest {

    private static boolean allowed(String granted, String kind, String id, String action) {
        return BuildPermissions.allowed(Set.of(granted)::contains, kind, id, action);
    }

    @Test
    void deniedWithoutPermission() {
        assertFalse(allowed("something.else", "block", "minecraft:stone", "place"));
        assertFalse(allowed("worldguard.build.block.stone.remove", "block", "minecraft:stone", "place"));
    }

    @Test
    void bothNodeOrdersOfBukkitWork() {
        assertTrue(allowed("worldguard.build.block.stone.place", "block", "minecraft:stone", "place"));
        assertTrue(allowed("worldguard.build.block.place.stone", "block", "minecraft:stone", "place"));
    }

    @Test
    void modContentIncludesTheModId() {
        assertTrue(allowed("worldguard.build.block.place.create.shaft", "block", "create:shaft", "place"));
        assertFalse(allowed("worldguard.build.block.place.shaft", "block", "create:shaft", "place"));
    }
}
