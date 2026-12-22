package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The one place where mixins and events ask whether a protected action may happen: handles
 * bypass, the region query, the deny message and the debug log.
 */
public final class FlagGate {

    private FlagGate() {
    }

    /** Whether player may do action at pos; sends the deny message when not. */
    public static boolean check(ServerPlayer player, Level level, BlockPos pos, ProtectedAction action) {
        if (WorldGuardModCommon.getAdapter() == null || level.isClientSide()) return true;
        LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(player);
        boolean bypass = WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(localPlayer, localPlayer.getWorld());
        return run(player, localPlayer, localPlayer.getName(), level, pos, action, bypass);
    }

    /**
     * Same check with an explicit subject, for actions without a player (pistons use the regions
     * around the piston). player may be null; then no message is sent and there is no bypass.
     */
    public static boolean check(@Nullable ServerPlayer player, Level level, BlockPos pos,
                                RegionAssociable subject, ProtectedAction action) {
        if (WorldGuardModCommon.getAdapter() == null || level.isClientSide()) return true;
        String actor = player != null ? player.getGameProfile().getName() : "-";
        return run(player, subject, actor, level, pos, action, false);
    }

    /** Whether a piston (as the regions around it) may move a block into or out of pos. One region query. */
    public static boolean checkPiston(Level level, BlockPos pos, RegionAssociable piston) {
        if (WorldGuardModCommon.getAdapter() == null || level.isClientSide()) return true;
        Location loc = location(level, pos);
        ApplicableRegionSet set = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery().getApplicableRegions(loc);
        FlagDecision decision = FlagRules.decidePiston(set, piston);
        debug("-", loc, pos, set, decision);
        return decision.allowed();
    }

    /** The decision for player at pos as text, for /wg debug; sends no message to the player. */
    public static String explain(ServerPlayer player, Level level, BlockPos pos, ProtectedAction action) {
        LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(player);
        boolean bypass = WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(localPlayer, localPlayer.getWorld());
        Location loc = location(level, pos);
        ApplicableRegionSet set = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery().getApplicableRegions(loc);
        List<String> ids = new ArrayList<>();
        for (ProtectedRegion region : set.getRegions()) {
            ids.add(region.getId());
        }
        return FlagDebug.format(localPlayer.getName(), ((World) loc.getExtent()).getName(), pos.getX(), pos.getY(), pos.getZ(),
            ids, FlagRules.decide(set, localPlayer, action, bypass));
    }

    private static boolean run(@Nullable ServerPlayer player, @Nullable RegionAssociable subject, String actor,
                               Level level, BlockPos pos, ProtectedAction action, boolean bypass) {
        Location loc = location(level, pos);
        ApplicableRegionSet set = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery().getApplicableRegions(loc);
        FlagDecision decision = FlagRules.decide(set, subject, action, bypass);
        debug(actor, loc, pos, set, decision);
        if (!decision.allowed() && player != null && action.whatKey() != null && subject instanceof LocalPlayer localPlayer) {
            CommonWorldGuardEvents.tellDenyMessage(player, loc, localPlayer, action.whatKey());
        }
        return decision.allowed();
    }

    private static void debug(String actor, Location loc, BlockPos pos, ApplicableRegionSet set, FlagDecision decision) {
        if (FlagDebug.isEnabled()) {
            List<String> ids = new ArrayList<>();
            for (ProtectedRegion region : set.getRegions()) {
                ids.add(region.getId());
            }
            FlagDebug.log(actor, loc.getExtent() instanceof World w ? w.getName() : "?", pos.getX(), pos.getY(), pos.getZ(), ids, decision);
        }
    }

    private static Location location(Level level, BlockPos pos) {
        World world = WorldGuardModCommon.getAdapter().adaptWorld(level);
        return new Location(world, BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3());
    }
}
