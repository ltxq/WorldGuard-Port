package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.domains.Association;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.RegionResultSet;
import com.sk89q.worldguard.protection.association.Associables;
import com.sk89q.worldguard.protection.association.RegionOverlapAssociation;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.regions.GlobalProtectedRegion;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FlagRulesTest {
    private ProtectedCuboidRegion home;
    private ApplicableRegionSet inHome;
    private final ApplicableRegionSet wilderness = new RegionResultSet(new ArrayList<>(List.<ProtectedRegion>of()), null);
    private final RegionAssociable member = Associables.constant(Association.MEMBER);
    private final RegionAssociable stranger = Associables.constant(Association.NON_MEMBER);

    @BeforeEach
    void setUp() {
        home = new ProtectedCuboidRegion("home", BlockVector3.at(0, 0, 0), BlockVector3.at(10, 10, 10));
        inHome = new RegionResultSet(new ArrayList<>(List.<ProtectedRegion>of(home)), null);
    }

    @Test
    void strangerCannotOpenChestByDefault() {
        FlagDecision d = FlagRules.decide(inHome, stranger, ProtectedAction.USE_CONTAINER, false);
        assertFalse(d.allowed());
        assertEquals("build-deny", d.reason());
    }

    @Test
    void memberCanOpenChestByDefault() {
        FlagDecision d = FlagRules.decide(inHome, member, ProtectedAction.USE_CONTAINER, false);
        assertTrue(d.allowed());
        assertEquals("build-allow", d.reason());
    }

    @Test
    void chestAccessAllowLetsStranger() {
        home.setFlag(Flags.CHEST_ACCESS, State.ALLOW);
        FlagDecision d = FlagRules.decide(inHome, stranger, ProtectedAction.USE_CONTAINER, false);
        assertTrue(d.allowed());
        assertEquals("flag-allow", d.reason());
    }

    @Test
    void blockBreakAllowLetsStranger() {
        home.setFlag(Flags.BLOCK_BREAK, State.ALLOW);
        assertTrue(FlagRules.decide(inHome, stranger, ProtectedAction.BLOCK_BREAK, false).allowed());
    }

    @Test
    void blockBreakDenyStopsMember() {
        home.setFlag(Flags.BLOCK_BREAK, State.DENY);
        FlagDecision d = FlagRules.decide(inHome, member, ProtectedAction.BLOCK_BREAK, false);
        assertFalse(d.allowed());
        assertEquals("flag-deny", d.reason());
    }

    @Test
    void wildernessAllowsStranger() {
        assertTrue(FlagRules.decide(wilderness, stranger, ProtectedAction.BLOCK_BREAK, false).allowed());
        assertTrue(FlagRules.decide(wilderness, stranger, ProtectedAction.USE_CONTAINER, false).allowed());
        assertTrue(FlagRules.decide(wilderness, stranger, ProtectedAction.PLACE_ENTITY, false).allowed());
    }

    @Test
    void globalDenyAppliesInWilderness() {
        GlobalProtectedRegion global = new GlobalProtectedRegion("__global__");
        global.setFlag(Flags.ITEM_DROP, State.DENY);
        ApplicableRegionSet set = new RegionResultSet(new ArrayList<>(List.<ProtectedRegion>of()), global);
        assertFalse(FlagRules.decide(set, stranger, ProtectedAction.ITEM_DROP, false).allowed());
    }

    @Test
    void itemDropAllowedByDefault() {
        FlagDecision d = FlagRules.decide(inHome, stranger, ProtectedAction.ITEM_DROP, false);
        assertTrue(d.allowed());
        assertEquals("default-allow", d.reason());
    }

    @Test
    void itemDropDenyStopsMember() {
        home.setFlag(Flags.ITEM_DROP, State.DENY);
        FlagDecision d = FlagRules.decide(inHome, member, ProtectedAction.ITEM_DROP, false);
        assertFalse(d.allowed());
        assertEquals("flag-deny", d.reason());
    }

    @Test
    void bypassAlwaysAllows() {
        home.setFlag(Flags.BLOCK_BREAK, State.DENY);
        FlagDecision d = FlagRules.decide(inHome, stranger, ProtectedAction.BLOCK_BREAK, true);
        assertTrue(d.allowed());
        assertEquals("bypass", d.reason());
    }

    @Test
    void placeEntityNeedsMembership() {
        assertTrue(FlagRules.decide(inHome, member, ProtectedAction.PLACE_ENTITY, false).allowed());
        assertFalse(FlagRules.decide(inHome, stranger, ProtectedAction.PLACE_ENTITY, false).allowed());
    }

    @Test
    void everyActionHasFlagsOrIsBuildOnly() {
        Set<ProtectedAction> buildOnly = Set.of(ProtectedAction.PLACE_ENTITY, ProtectedAction.DESTROY_PAINTING,
                ProtectedAction.DESTROY_ITEM_FRAME, ProtectedAction.PISTON_MOVE);
        for (ProtectedAction a : ProtectedAction.values()) {
            assertEquals(!buildOnly.contains(a), a.flags().length > 0, a.name());
        }
    }

    @Test
    void strangerCannotBreakPaintingOrItemFrameByDefault() {
        assertFalse(FlagRules.decide(inHome, stranger, ProtectedAction.DESTROY_PAINTING, false).allowed());
        assertFalse(FlagRules.decide(inHome, stranger, ProtectedAction.DESTROY_ITEM_FRAME, false).allowed());
        assertTrue(FlagRules.decide(inHome, member, ProtectedAction.DESTROY_PAINTING, false).allowed());
    }

    @Test
    void pistonInsideSameRegionAllowed() {
        assertTrue(FlagRules.decide(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of(home)), ProtectedAction.PISTON_MOVE, false).allowed());
    }

    @Test
    void pistonFromOutsideDenied() {
        assertFalse(FlagRules.decide(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of()), ProtectedAction.PISTON_MOVE, false).allowed());
    }

    @Test
    void buildAllowLetsOutsidePistonIn() {
        home.setFlag(Flags.BUILD, State.ALLOW);
        assertTrue(FlagRules.decide(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of()), ProtectedAction.PISTON_MOVE, false).allowed());
    }

    @Test
    void explosionByStrangerDenied() {
        assertFalse(FlagRules.testBuild(inHome, stranger, Flags.TNT));
        assertTrue(FlagRules.testBuild(inHome, member, Flags.TNT));
    }

    @Test
    void playerExplosionWithDefaultAllowFlagStillNeedsMembership() {
        assertFalse(FlagRules.testPlayerExplosion(inHome, stranger, Flags.OTHER_EXPLOSION));
        assertFalse(FlagRules.testPlayerExplosion(inHome, stranger, Flags.CREEPER_EXPLOSION));
        assertTrue(FlagRules.testPlayerExplosion(inHome, member, Flags.OTHER_EXPLOSION));
    }

    @Test
    void playerExplosionFlagDenyStopsMember() {
        home.setFlag(Flags.OTHER_EXPLOSION, State.DENY);
        assertFalse(FlagRules.testPlayerExplosion(inHome, member, Flags.OTHER_EXPLOSION));
    }

    @Test
    void playerTntFollowsBuildRules() {
        assertFalse(FlagRules.testPlayerExplosion(inHome, stranger, Flags.TNT));
        home.setFlag(Flags.TNT, State.ALLOW);
        assertTrue(FlagRules.testPlayerExplosion(inHome, stranger, Flags.TNT));
    }

    @Test
    void strangerCannotSplashPotionsByDefault() {
        assertFalse(FlagRules.decide(inHome, stranger, ProtectedAction.POTION_SPLASH, false).allowed());
        assertTrue(FlagRules.decide(inHome, member, ProtectedAction.POTION_SPLASH, false).allowed());
        assertTrue(FlagRules.decide(wilderness, stranger, ProtectedAction.POTION_SPLASH, false).allowed());
    }

    @Test
    void potionSplashAllowLetsStranger() {
        home.setFlag(Flags.POTION_SPLASH, State.ALLOW);
        assertTrue(FlagRules.decide(inHome, stranger, ProtectedAction.POTION_SPLASH, false).allowed());
    }

    @Test
    void pistonsDenyStopsPistonInsideItsOwnRegion() {
        home.setFlag(Flags.PISTONS, State.DENY);
        FlagDecision d = FlagRules.decidePiston(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of(home)));
        assertFalse(d.allowed());
        assertEquals("flag-deny", d.reason());
    }

    @Test
    void decidePistonFollowsBuildOtherwise() {
        assertTrue(FlagRules.decidePiston(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of(home))).allowed());
        assertFalse(FlagRules.decidePiston(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of())).allowed());
    }

    private static RegionOverlapAssociation at(ProtectedRegion... regions) {
        return new RegionOverlapAssociation(Set.of(regions));
    }

    @Test
    void tntFromOutsideCannotBreakIntoRegion() {
        assertFalse(FlagRules.testExplosion(inHome, at(), Flags.TNT, false));
    }

    @Test
    void tntInsideItsOwnRegionBreaks() {
        assertTrue(FlagRules.testExplosion(inHome, at(home), Flags.TNT, false));
    }

    @Test
    void creeperFromOutsideBreaksUnlessDenied() {
        assertTrue(FlagRules.testExplosion(inHome, at(), Flags.CREEPER_EXPLOSION, false));
        home.setFlag(Flags.CREEPER_EXPLOSION, State.DENY);
        assertFalse(FlagRules.testExplosion(inHome, at(home), Flags.CREEPER_EXPLOSION, false));
    }

    @Test
    void wildernessExplosionsFollowGlobalRegion() {
        assertTrue(FlagRules.testExplosion(wilderness, at(), Flags.TNT, false));
        com.sk89q.worldguard.protection.regions.GlobalProtectedRegion global =
            new com.sk89q.worldguard.protection.regions.GlobalProtectedRegion("__global__");
        global.setFlag(Flags.CREEPER_EXPLOSION, State.DENY);
        global.setFlag(Flags.TNT, State.DENY);
        ApplicableRegionSet wild = new RegionResultSet(new ArrayList<>(List.<ProtectedRegion>of()), global);
        assertFalse(FlagRules.testExplosion(wild, at(), Flags.CREEPER_EXPLOSION, false));
        assertFalse(FlagRules.testExplosion(wild, at(), Flags.TNT, false));
    }

    @Test
    void playerCausedExplosionStillNeedsBuild() {
        assertFalse(FlagRules.testExplosion(inHome, stranger, Flags.CREEPER_EXPLOSION, true));
        assertTrue(FlagRules.testExplosion(inHome, member, Flags.CREEPER_EXPLOSION, true));
    }

    @Test
    void strangerCannotTrampleFarmlandByDefault() {
        assertFalse(FlagRules.decide(inHome, stranger, ProtectedAction.TRAMPLE_BLOCKS, false).allowed());
        assertTrue(FlagRules.decide(inHome, member, ProtectedAction.TRAMPLE_BLOCKS, false).allowed());
        home.setFlag(Flags.TRAMPLE_BLOCKS, State.ALLOW);
        assertTrue(FlagRules.decide(inHome, stranger, ProtectedAction.TRAMPLE_BLOCKS, false).allowed());
    }

    @Test
    void witherFromOutsideCannotBreakBlocksInARegion() {
        assertFalse(FlagRules.testWither(inHome, new RegionOverlapAssociation(Set.<ProtectedRegion>of())));
        assertTrue(FlagRules.testWither(wilderness, new RegionOverlapAssociation(Set.<ProtectedRegion>of())));
    }

    @Test
    void witherInsideARegionFollowsWitherDamage() {
        RegionAssociable inside = new RegionOverlapAssociation(Set.<ProtectedRegion>of(home));
        assertTrue(FlagRules.testWither(inHome, inside));
        home.setFlag(Flags.WITHER_DAMAGE, State.DENY);
        assertFalse(FlagRules.testWither(inHome, inside));
    }

    @Test
    void strangerCannotStepOnPlatesUnlessUseIsAllowed() {
        assertFalse(FlagRules.decide(inHome, stranger, ProtectedAction.STEP_ON_BLOCK, false).allowed());
        assertTrue(FlagRules.decide(inHome, member, ProtectedAction.STEP_ON_BLOCK, false).allowed());
        home.setFlag(Flags.USE, State.ALLOW);
        assertTrue(FlagRules.decide(inHome, stranger, ProtectedAction.STEP_ON_BLOCK, false).allowed());
    }
}
