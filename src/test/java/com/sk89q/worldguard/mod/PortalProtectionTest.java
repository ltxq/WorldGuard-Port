package com.sk89q.worldguard.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PortalProtectionTest {

    @Test
    void forcedPortalInTheOverworldIsBuiltAtLeastAtHeight70() {
        assertEquals(List.of(new BlockPos(9, 69, 9), new BlockPos(12, 73, 11)),
            PortalProtection.forcedArea(new BlockPos(10, 20, 10), Direction.Axis.X, -64, 320, 384));
    }

    @Test
    void forcedPortalStaysBelowTheNetherRoof() {
        assertEquals(List.of(new BlockPos(9, 117, 9), new BlockPos(11, 121, 12)),
            PortalProtection.forcedArea(new BlockPos(10, 200, 10), Direction.Axis.Z, 0, 256, 128));
    }
}
