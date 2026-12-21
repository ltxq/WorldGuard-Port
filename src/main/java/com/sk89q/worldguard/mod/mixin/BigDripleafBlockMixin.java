package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BigDripleafBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * use-dripleaf: big dripleaf does not tilt under a player who may not use it here. The check
 * runs only when vanilla would tilt the leaf, not on every tick a player stands on it.
 */
@Mixin(BigDripleafBlock.class)
public abstract class BigDripleafBlockMixin {

    @Redirect(method = "entityInside", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/BigDripleafBlock;canEntityTilt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean worldguard$canEntityTilt(BlockPos pos, Entity entity) {
        if (!BigDripleafBlockInvoker.worldguard$canEntityTilt(pos, entity)) {
            return false;
        }
        return !(entity instanceof ServerPlayer player)
            || FlagGate.check(player, player.level(), pos, ProtectedAction.USE_DRIPLEAF);
    }
}
