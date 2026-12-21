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
    @Shadow @Final private it.unimi.dsi.fastutil.objects.ObjectArrayList<BlockPos> toBlow;

    @Shadow @Nullable public abstract net.minecraft.world.entity.LivingEntity getIndirectSourceEntity();
    @Shadow @Nullable public abstract net.minecraft.world.entity.Entity getDirectSourceEntity();

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void onFinalizeExplosion(boolean spawnParticles, CallbackInfo ci) {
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

            // Filtrar toBlow para remover los bloques protegidos por WorldGuard
            this.toBlow.removeIf(pos -> {
                com.sk89q.worldedit.util.Location weLoc = new com.sk89q.worldedit.util.Location(
                    world, 
                    com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3()
                );
                
                boolean canExplode;
                if (query.getApplicableRegions(weLoc).size() == 0) {
                    // Si no hay regiones, la explosión está permitida por defecto
                    canExplode = true;
                } else if (finalPlayer != null) {
                    // Player-caused: needs build permission (see FlagRules#testPlayerExplosion)
                    canExplode = com.sk89q.worldguard.mod.flag.FlagRules.testPlayerExplosion(query.getApplicableRegions(weLoc), finalPlayer, explosionFlag);
                } else {
                    // Si no hay jugador causante, sólo el flag de explosión (evitamos Flags.BUILD y testState para evitar NullPointerException)
                    canExplode = query.queryState(weLoc, null, explosionFlag) != com.sk89q.worldguard.protection.flags.StateFlag.State.DENY;
                }
                
                return !canExplode;
            });
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Unique
    private boolean worldguard$isBlockDamageToggledOff(com.sk89q.worldguard.config.WorldConfiguration wcfg, net.minecraft.world.entity.Entity exploder) {
        if (wcfg.blockOtherExplosions) {
            return true;
        }
        if (exploder == null) {
            return false;
        }
        // instanceof, not class names: released jars run with intermediary names.
        if (exploder instanceof net.minecraft.world.entity.monster.Creeper) {
            return wcfg.blockCreeperBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                || exploder instanceof net.minecraft.world.entity.projectile.WitherSkull) {
            return wcfg.blockWitherBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.projectile.Fireball) {
            return wcfg.blockFireballBlockDamage;
        } else if (exploder instanceof net.minecraft.world.entity.item.PrimedTnt
                || exploder instanceof net.minecraft.world.entity.vehicle.MinecartTNT) {
            return wcfg.blockTNTBlockDamage;
        }
        return false;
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


