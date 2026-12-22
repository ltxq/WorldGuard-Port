package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.WorldOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkVeinBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/** sculk-growth: veins and the blocks they turn into sculk. World generation is not a Level. */
@Mixin(SculkVeinBlock.class)
public abstract class SculkVeinBlockMixin {

    @Inject(method = "regrow", at = @At("HEAD"), cancellable = true)
    private static void worldguard$regrow(LevelAccessor accessor, BlockPos pos, BlockState state,
                                          Collection<Direction> faces, CallbackInfoReturnable<Boolean> cir) {
        if (accessor instanceof Level level && !WorldOptions.canSculkGrow(level, pos)) {
            cir.setReturnValue(false);
        }
    }

    /** The second block read is the one to convert; air can not be converted. */
    @Redirect(method = "attemptPlaceSculk", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/world/level/LevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState worldguard$blockToConvert(LevelAccessor accessor, BlockPos pos) {
        if (accessor instanceof Level level && !WorldOptions.canSculkGrow(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return accessor.getBlockState(pos);
    }
}
