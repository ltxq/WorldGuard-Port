package com.sk89q.worldguard.mod;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.mod.flag.FlagRules;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * regions.nether-portal-protection: the portal the game builds on the other side is not placed
 * where the player can not build. Places outside such regions are still used.
 */
public final class PortalProtection {
    /** Who the portal is being built for, which PortalForcer does not know, and the outcome. */
    private static final class Attempt {
        private final ServerPlayer player;
        private boolean denied;

        private Attempt(ServerPlayer player) {
            this.player = player;
        }
    }

    private static final ThreadLocal<Attempt> ATTEMPT = new ThreadLocal<>();

    private PortalProtection() {}

    /** Whether travelling between these worlds can build a portal that has to be checked. */
    public static boolean applies(Level from, ServerLevel to) {
        WorldConfiguration config = WorldOptions.config(to);
        return config != null && config.useRegions && config.regionNetherPortalProtection
            && (from.dimension() == Level.NETHER || to.dimension() == Level.NETHER);
    }

    /**
     * Finds or builds the exit portal for player.
     *
     * @return empty if no portal may be built; the player must then stay where they are
     */
    public static <T> Optional<T> enter(ServerPlayer player, Supplier<T> findEntry) {
        Attempt attempt = new Attempt(player);
        ATTEMPT.set(attempt);
        try {
            T entry = findEntry.get();
            return attempt.denied ? Optional.empty() : Optional.ofNullable(entry);
        } finally {
            ATTEMPT.remove();
        }
    }

    /**
     * The corners of what PortalForcer builds when it finds no free place: the frame and the
     * platform with the space above it.
     */
    static List<BlockPos> forcedArea(BlockPos pos, Direction.Axis axis, int minHeight, int maxHeight, int logicalHeight) {
        int top = Math.min(maxHeight, minHeight + logicalHeight) - 1;
        BlockPos base = pos.atY(Mth.clamp(pos.getY(), Math.max(minHeight + 1, 70), top - 9));
        Direction along = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        BlockPos a = base.relative(along, -1).relative(along.getClockWise(), -1);
        BlockPos b = base.relative(along, 2).relative(along.getClockWise(), 1);
        return List.of(new BlockPos(Math.min(a.getX(), b.getX()), base.getY() - 1, Math.min(a.getZ(), b.getZ())),
            new BlockPos(Math.max(a.getX(), b.getX()), base.getY() + 3, Math.max(a.getZ(), b.getZ())));
    }

    /** Whether the portal may be forced at pos; if not, the player is told and stays. */
    public static boolean canForce(ServerLevel level, BlockPos pos, Direction.Axis axis) {
        List<BlockPos> area = forcedArea(pos, axis, level.getMinBuildHeight(), level.getMaxBuildHeight(), level.getLogicalHeight());
        if (canBuild(level, area.get(0), area.get(1))) {
            return true;
        }
        Attempt attempt = ATTEMPT.get();
        attempt.denied = true;
        CommonWorldGuardEvents.tellDenyMessage(attempt.player, new Location(WorldGuardModCommon.getAdapter().adaptWorld(level),
            pos.getX(), pos.getY(), pos.getZ()), WorldGuardModCommon.getAdapter().adaptPlayer(attempt.player), "portal");
        return false;
    }

    /** Whether the current player may have a portal built between these corners. */
    public static boolean canBuild(ServerLevel level, BlockPos a, BlockPos b) {
        Attempt attempt = ATTEMPT.get();
        if (attempt == null) {
            return true;
        }
        World world = WorldGuardModCommon.getAdapter().adaptWorld(level);
        LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(attempt.player);
        if (WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(localPlayer, world)) {
            return true;
        }
        RegionManager manager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(world);
        if (manager == null) {
            return false; // The regions could not be loaded: deny, like everywhere else.
        }
        ApplicableRegionSet regions = manager.getApplicableRegions(new ProtectedCuboidRegion("__portal_check", true,
            BlockVector3.at(a.getX(), a.getY(), a.getZ()), BlockVector3.at(b.getX(), b.getY(), b.getZ())));
        return FlagRules.testBuild(regions, localPlayer, Flags.BLOCK_BREAK)
            && FlagRules.testBuild(regions, localPlayer, Flags.BLOCK_PLACE);
    }
}
