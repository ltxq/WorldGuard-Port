package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** wither-damage and mobs.block-wither-block-damage for the blocks around a hurt wither. */
@Mixin(WitherBoss.class)
public abstract class WitherBossMixin {

    @Redirect(method = "customServerAiStep", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
    private boolean worldguard$destroyBlock(Level level, BlockPos pos, boolean drop, Entity wither) {
        return CommonWorldGuardEvents.canWitherBreak(wither, level, pos) && level.destroyBlock(pos, drop, wither);
    }
}
