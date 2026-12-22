package com.sk89q.worldguard.mod;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.mod.flag.FlagRules;
import com.sk89q.worldguard.protection.association.RegionOverlapAssociation;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;
import java.util.Set;

/** The parts of config.yml that act on the world itself: fluids, fire, sponges, eggs and rescues. */
public final class WorldOptions {
    private WorldOptions() {}

    /** The config of a server world, or null on the client and while WorldGuard is not running. */
    @Nullable
    public static WorldConfiguration config(Level level) {
        if (level.isClientSide() || WorldGuardModCommon.getAdapter() == null) {
            return null;
        }
        return WorldGuard.getInstance().getPlatform().getGlobalStateManager()
            .get(WorldGuardModCommon.getAdapter().adaptWorld(level));
    }

    /** Whether a list option (block ids) contains this block. */
    public static boolean isListed(Set<String> ids, BlockState state) {
        return !ids.isEmpty() && ids.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }

    private static Location location(Level level, BlockPos pos) {
        World world = WorldGuardModCommon.getAdapter().adaptWorld(level);
        return new Location(world, BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3());
    }

    private static RegionQuery query() {
        return WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
    }

    /** Whether player heals from food and on peaceful (health-regen and default.disable-health-regain). */
    public static boolean canRegenerate(ServerPlayer player) {
        WorldConfiguration config = config(player.level());
        return config == null || !config.disableHealthRegain
            && query().queryState(location(player.level(), player.blockPosition()),
                WorldGuardModCommon.getAdapter().adaptPlayer(player), Flags.HEALTH_REGEN) != StateFlag.State.DENY;
    }

    /** Whether fluid may flow in this direction into pos. */
    public static boolean canFluidSpread(Level level, BlockPos pos, Direction direction, FluidState fluid) {
        WorldConfiguration config = config(level);
        if (config == null) {
            return true;
        }
        boolean water = fluid.is(FluidTags.WATER);
        boolean lava = fluid.is(FluidTags.LAVA);
        if (water && (isListed(config.preventWaterDamage, level.getBlockState(pos)) || isNearSponge(config, level, pos))) {
            return false;
        }
        if (lava && !config.allowedLavaSpreadOver.isEmpty()
                && !isListed(config.allowedLavaSpreadOver, level.getBlockState(pos.below()))) {
            return false;
        }

        RegionQuery query = query();
        Location target = location(level, pos);
        if (water && query.queryState(target, null, Flags.WATER_FLOW) == StateFlag.State.DENY
                || lava && query.queryState(target, null, Flags.LAVA_FLOW) == StateFlag.State.DENY) {
            return false;
        }
        if (!config.checkLiquidFlow) {
            return true;
        }
        // The fluid acts as a member of the regions it comes from, like pistons and explosions.
        Location source = location(level, pos.relative(direction.getOpposite()));
        return FlagRules.testBuild(query.getApplicableRegions(target),
            new RegionOverlapAssociation(query.getApplicableRegions(source).getRegions()), Flags.BLOCK_PLACE);
    }

    private static boolean isNearSponge(WorldConfiguration config, Level level, BlockPos pos) {
        if (!config.simulateSponge) {
            return false;
        }
        int r = config.spongeRadius;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (level.getBlockState(near).is(Blocks.SPONGE) && isSpongeActive(config, level, near)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSpongeActive(WorldConfiguration config, Level level, BlockPos pos) {
        return !config.redstoneSponges || !level.hasNeighborSignal(pos);
    }

    /**
     * simulation.sponge: a sponge keeps the water around it away instead of soaking it up.
     *
     * @return false when the option is off and the vanilla sponge should act
     */
    public static boolean simulateSponge(Level level, BlockPos sponge) {
        WorldConfiguration config = config(level);
        if (config == null || !config.simulateSponge) {
            return false;
        }
        boolean active = isSpongeActive(config, level, sponge);
        int r = active ? config.spongeRadius : config.spongeRadius + 1;
        for (BlockPos pos : BlockPos.betweenClosed(sponge.offset(-r, -r, -r), sponge.offset(r, r, r))) {
            FluidState fluid = level.getFluidState(pos);
            if (!fluid.is(FluidTags.WATER)) {
                continue;
            }
            if (!active) {
                // Switched off by redstone: let the water around it flow back.
                level.scheduleTick(pos.immutable(), fluid.getType(), fluid.getType().getTickDelay(level));
            } else if (level.getBlockState(pos).getBlock() instanceof LiquidBlock) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return true;
    }

    /** Whether fire may appear at pos by spreading. */
    public static boolean canFireSpreadTo(Level level, BlockPos pos) {
        WorldConfiguration config = config(level);
        if (config == null) {
            return true;
        }
        if (!CommonWorldGuardEvents.checkFireBurnOut(level, pos)) {
            return false;
        }
        if (config.disableFireSpreadBlocks.isEmpty()) {
            return true;
        }
        for (Direction direction : Direction.values()) {
            if (direction != Direction.UP
                    && isListed(config.disableFireSpreadBlocks, level.getBlockState(pos.relative(direction)))) {
                return false;
            }
        }
        return true;
    }

    /** Whether sculk may grow at pos (sculk-growth and dynamics.disable-sculk-growth). */
    public static boolean canSculkGrow(Level level, BlockPos pos) {
        WorldConfiguration config = config(level);
        return config == null || !config.disableSculkGrowth
            && query().queryState(location(level, pos), null, Flags.SCULK_GROWTH) != StateFlag.State.DENY;
    }

    public static boolean canTrampleTurtleEgg(Entity trampler, Level level, BlockPos pos) {
        WorldConfiguration config = config(level);
        if (config == null) {
            return true;
        }
        if (trampler instanceof Player ? config.disablePlayerTurtleEggTrampling : config.disableCreatureTurtleEggTrampling) {
            return false;
        }
        return CommonWorldGuardEvents.isTramplingAllowed(trampler, level, pos);
    }

    /**
     * Brings a player who fell into the void back to the ground of that column, or to the
     * world's spawn if there is none.
     *
     * @return false if there is no ground at either place
     */
    public static boolean rescueFromVoid(ServerPlayer player, boolean resetFall) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, player.blockPosition());
        if (ground.getY() <= level.getMinBuildHeight()) {
            ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getSharedSpawnPos());
        }
        if (ground.getY() <= level.getMinBuildHeight()) {
            return false;
        }
        player.teleportTo(level, ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, player.getYRot(), player.getXRot());
        if (resetFall) {
            player.resetFallDistance();
        }
        return true;
    }
}
