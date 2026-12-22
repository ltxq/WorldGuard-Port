package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** use and interact for blocks that react to being touched. Buttons only react to arrows. */
@Mixin({BasePressurePlateBlock.class, TripWireBlock.class, ButtonBlock.class})
public abstract class TouchTriggerMixin {

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void worldguard$entityInside(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        boolean ignored = (Object) this instanceof ButtonBlock && !(entity instanceof AbstractArrow);
        if (!level.isClientSide() && !ignored && !CommonWorldGuardEvents.canTrigger(entity, level, pos)) {
            ci.cancel();
        }
    }
}
