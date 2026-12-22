package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Projectiles of players that light, break or trigger the block they hit. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class ProjectileHitMixin {

    @Inject(method = "onProjectileHit", at = @At("HEAD"), cancellable = true)
    private void worldguard$onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci) {
        if (!level.isClientSide() && !CommonWorldGuardEvents.canProjectileAffect(projectile, level, hit.getBlockPos(), state)) {
            ci.cancel();
        }
    }
}
