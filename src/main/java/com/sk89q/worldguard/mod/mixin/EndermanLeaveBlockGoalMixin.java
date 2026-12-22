package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** enderman-grief when placing: checked at the block, not where the enderman stands. */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal")
public abstract class EndermanLeaveBlockGoalMixin {

    @Inject(method = "canPlaceBlock", at = @At("HEAD"), cancellable = true)
    private void worldguard$canPlaceBlock(Level level, BlockPos pos, BlockState carried, BlockState target,
                                          BlockState below, BlockPos belowPos, CallbackInfoReturnable<Boolean> cir) {
        if (!CommonWorldGuardEvents.canEndermanGrief(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
