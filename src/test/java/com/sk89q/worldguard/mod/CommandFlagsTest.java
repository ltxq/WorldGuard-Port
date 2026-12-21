package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** blocked-cmds / allowed-cmds store "/tp"; Minecraft 1.20.1 hands the mod "tp Steve". */
class CommandFlagsTest {

    @Test
    void blockedCommandWithoutSlashIsBlocked() {
        assertFalse(CommandFlags.allowed(null, Set.of("/tp"), "tp Steve"));
        assertTrue(CommandFlags.allowed(null, Set.of("/tp"), "spawn"));
    }

    @Test
    void allowedListLetsOnlyThoseThrough() {
        assertTrue(CommandFlags.allowed(Set.of("/spawn"), null, "spawn"));
        assertFalse(CommandFlags.allowed(Set.of("/spawn"), null, "tp Steve"));
    }

    @Test
    void leadingSlashIsNotDoubled() {
        assertFalse(CommandFlags.allowed(null, Set.of("/tp"), "/tp Steve"));
    }
}
