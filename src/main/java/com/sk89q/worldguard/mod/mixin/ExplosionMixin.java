package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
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

    @Shadow @Final private Level level;
    @Shadow @Final private double x;
    @Shadow @Final private double y;
    @Shadow @Final private double z;
    @Shadow @Final private it.unimi.dsi.fastutil.objects.ObjectArrayList<BlockPos> toBlow;

    @Shadow @Nullable public abstract net.minecraft.world.entity.LivingEntity getIndirectSourceEntity();
    @Shadow @Nullable public abstract net.minecraft.world.entity.Entity getDirectSourceEntity();

    /** ignition.block-tnt and mobs.block-*-explosions: no block damage, entity damage or knockback. */
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void worldguard$onExplode(CallbackInfo ci) {
        net.minecraft.world.entity.Entity exploder = getDirectSourceEntity();
        if (com.sk89q.worldguard.mod.CommonWorldGuardEvents.isBlockedByConfig(this.level,
                config -> worldguard$isExplosionToggledOff(config, exploder))) {
            ci.cancel();
        }
    }

    @Unique
    private static boolean worldguard$isExplosionToggledOff(com.sk89q.worldguard.config.WorldConfiguration wcfg, net.minecraft.world.entity.Entity exploder) {
        if (exploder instanceof net.minecraft.world.entity.monster.Creeper) {
            return wcfg.blockCreeperExplosions;
        } else if (exploder instanceof net.minecraft.world.entity.projectile.WitherSkull) {
            return wcfg.blockWitherSkullExplosions;
        } else if (exploder instanceof net.minecraft.world.entity.boss.wither.WitherBoss) {
            return wcfg.blockWitherExplosions;
        } else if (exploder instanceof net.minecraft.world.entity.projectile.Fireball) {
            return wcfg.blockFireballExplosions;
        }
        return (exploder instanceof net.minecraft.world.entity.item.PrimedTnt
            || exploder instanceof net.minecraft.world.entity.vehicle.MinecartTNT) && wcfg.blockTNTExplosions;
    }

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void onFinalizeExplosion(boolean spawnParticles, CallbackInfo ci) {
        if (this.level.isClientSide() || this.toBlow.isEmpty()) return;
        if (WorldGuardModCommon.getAdapter() == null) return;
        try {
            com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(this.level);
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();

            net.minecraft.world.entity.LivingEntity indirectSource = getIndirectSourceEntity();
            com.sk89q.worldguard.LocalPlayer localPlayer = null;
            if (indirectSource instanceof net.minecraft.server.level.ServerPlayer) {
                localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer((net.minecraft.server.level.ServerPlayer) indirectSource);
            }

            final com.sk89q.worldguard.LocalPlayer finalPlayer = localPlayer;
            // The flag depends on what exploded (primed TNT, creeper...), not on who caused it:
            // for player-lit TNT the indirect source is the player.
            net.minecraft.world.entity.Entity directSource = getDirectSourceEntity();
            StateFlag explosionFlag = worldguard$getExplosionFlag(directSource);

            // Interruptores duros de config.yml para el daño a bloques por tipo de explosión
            // (independientes de las regiones): antes de C2 no tenían ningún efecto.
            com.sk89q.worldguard.config.WorldConfiguration wcfg = WorldGuard.getInstance().getPlatform()
                .getGlobalStateManager().get(world);
            if (worldguard$isBlockDamageToggledOff(wcfg, directSource)) {
                this.toBlow.clear();
                return;
            }

            // Without a player, the explosion acts as a member of the regions at its centre.
            final com.sk89q.worldguard.protection.association.RegionAssociable cause = finalPlayer != null
                ? finalPlayer
                : new com.sk89q.worldguard.protection.association.RegionOverlapAssociation(query.getApplicableRegions(
                    new com.sk89q.worldedit.util.Location(world, com.sk89q.worldedit.math.Vector3.at(this.x, this.y, this.z))).getRegions());

            this.toBlow.removeIf(pos -> {
                com.sk89q.worldedit.util.Location weLoc = new com.sk89q.worldedit.util.Location(
                    world, 
                    com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3()
                );
                
                // Always query: __global__ flags apply where no region is (size() leaves it out).
                return !com.sk89q.worldguard.mod.flag.FlagRules.testExplosion(query.getApplicableRegions(weLoc), cause, explosionFlag, finalPlayer != null);
            });
        } catch (Throwable t) {
            // Fail closed: if the protection check breaks, destroy nothing rather than everything.
            this.toBlow.clear();
            org.apache.logging.log4j.LogManager.getLogger("WorldGuard")
                .error("WorldGuard explosion check failed; blocks were not destroyed", t);
        }
    }

    @Unique
    private boolean worldguard$isBlockDamageToggledOff(com.sk89q.worldguard.config.WorldConfiguration wcfg, net.minecraft.world.entity.Entity exploder) {
        // block-other-explosions is for "other" explosions only (beds, anchors, crystals,
        // modded sources); it used to switch off block damage from every explosion.
        if (exploder == null) {
            return wcfg.blockOtherExplosions;
        }
        // instanceof, not class names: released jars run with intermediary names.
        if (exploder instanceof net.minecraft.world.entity.monster.Creeper) {
            return wcfg.blockCreeperBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.projectile.WitherSkull) {
            return wcfg.blockWitherSkullBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.boss.wither.WitherBoss) {
            return wcfg.blockWitherBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.projectile.Fireball) {
            return wcfg.blockFireballBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.item.PrimedTnt
                || exploder instanceof net.minecraft.world.entity.vehicle.MinecartTNT) {
            return wcfg.blockTNTBlockDamage;
        }
        return wcfg.blockOtherExplosions;
    }

    @Unique
    private StateFlag worldguard$getExplosionFlag(net.minecraft.world.entity.Entity exploder) {
        if (exploder == null) {
            return Flags.OTHER_EXPLOSION;
        }
        if (exploder instanceof net.minecraft.world.entity.monster.Creeper) {
            return Flags.CREEPER_EXPLOSION;
        } else if (exploder instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                || exploder instanceof net.minecraft.world.entity.projectile.WitherSkull) {
            return Flags.WITHER_DAMAGE;
        } else if (exploder instanceof net.minecraft.world.entity.projectile.LargeFireball) {
            return Flags.GHAST_FIREBALL;
        } else if (exploder instanceof net.minecraft.world.entity.item.PrimedTnt
                || exploder instanceof net.minecraft.world.entity.vehicle.MinecartTNT) {
            return Flags.TNT;
        }
        return Flags.OTHER_EXPLOSION;
    }
}


