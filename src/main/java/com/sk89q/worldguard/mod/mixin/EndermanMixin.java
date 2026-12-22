package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** enderman-grief when picking up: checked at the block, not where the enderman stands. */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal")
public abstract class EndermanMixin {

    /** A protected block looks like air to the goal, so it is neither removed nor carried. */
    @Redirect(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState worldguard$getBlockState(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || CommonWorldGuardEvents.canEndermanGrief(level, pos)) {
            return state;
        }
        return Blocks.AIR.defaultBlockState();
    }
}
