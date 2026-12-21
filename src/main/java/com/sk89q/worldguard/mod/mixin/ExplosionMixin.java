package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(Explosion.class)
public abstract class ExplosionMixin {

    @Unique private static final Logger worldguard$LOGGER = LogManager.getLogger("WorldGuard");

    @Shadow @Final private Level level;
    @Shadow @Final private it.unimi.dsi.fastutil.objects.ObjectArrayList<BlockPos> toBlow;
    // The entity that actually exploded (primed TNT, creeper, fireball, wither skull...).
    // getIndirectSourceEntity() is the one who lit or shot it, which is not enough to tell
    // the kind of explosion: TNT lit by redstone has none, a ghast fireball gives the Ghast.
    @Shadow @Final @Nullable private Entity source;

    @Shadow @Nullable public abstract LivingEntity getIndirectSourceEntity();

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void onFinalizeExplosion(boolean spawnParticles, CallbackInfo ci) {
        if (this.level.isClientSide() || this.toBlow.isEmpty()) return;
        if (WorldGuardModCommon.getAdapter() == null) return;
        try {
            com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(this.level);
            RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();

            LivingEntity indirectSource = getIndirectSourceEntity();
            com.sk89q.worldguard.LocalPlayer player = indirectSource instanceof ServerPlayer serverPlayer
                ? WorldGuardModCommon.getAdapter().adaptPlayer(serverPlayer)
                : null;

            WorldConfiguration wcfg = WorldGuard.getInstance().getPlatform().getGlobalStateManager().get(world);
            if (worldguard$isBlockDamageToggledOff(wcfg, this.source)) {
                this.toBlow.clear();
                return;
            }

            StateFlag explosionFlag = worldguard$getExplosionFlag(this.source);
            // No "no regions here, allow" shortcut: getApplicableRegions().size() does not count
            // __global__, so that shortcut ignored flags set on the global region.
            this.toBlow.removeIf(pos -> {
                com.sk89q.worldedit.util.Location weLoc = new com.sk89q.worldedit.util.Location(
                    world, com.sk89q.worldedit.math.Vector3.at(pos.getX(), pos.getY(), pos.getZ()));
                if (player != null) {
                    return !query.testState(weLoc, player, Flags.BUILD, explosionFlag);
                }
                return query.queryState(weLoc, (com.sk89q.worldguard.LocalPlayer) null, explosionFlag) == StateFlag.State.DENY;
            });
        } catch (Throwable t) {
            // Fail closed: if the protection check breaks, destroy nothing rather than everything.
            this.toBlow.clear();
            worldguard$LOGGER.error("WorldGuard explosion check failed; blocks were not destroyed", t);
        }
    }

    @Unique
    private static boolean worldguard$isBlockDamageToggledOff(WorldConfiguration wcfg, @Nullable Entity exploder) {
        if (exploder instanceof PrimedTnt || exploder instanceof MinecartTNT) {
            return wcfg.blockTNTBlockDamage;
        } else if (exploder instanceof Creeper) {
            return wcfg.blockCreeperBlockDamage;
        } else if (exploder instanceof WitherSkull) {
            return wcfg.blockWitherSkullBlockDamage;
        } else if (exploder instanceof WitherBoss) {
            return wcfg.blockWitherBlockDamage;
        } else if (exploder instanceof AbstractHurtingProjectile) {
            return wcfg.blockFireballBlockDamage;
        }
        // Beds, respawn anchors, end crystals, /summon'd explosions, modded sources...
        return wcfg.blockOtherExplosions;
    }

    @Unique
    private static StateFlag worldguard$getExplosionFlag(@Nullable Entity exploder) {
        if (exploder instanceof PrimedTnt || exploder instanceof MinecartTNT) {
            return Flags.TNT;
        } else if (exploder instanceof Creeper) {
            return Flags.CREEPER_EXPLOSION;
        } else if (exploder instanceof WitherSkull || exploder instanceof WitherBoss) {
            return Flags.WITHER_DAMAGE;
        } else if (exploder instanceof AbstractHurtingProjectile) {
            return Flags.GHAST_FIREBALL;
        }
        return Flags.OTHER_EXPLOSION;
    }
}
