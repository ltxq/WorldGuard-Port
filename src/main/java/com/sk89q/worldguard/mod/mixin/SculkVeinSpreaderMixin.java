package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.WorldOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** sculk-growth: veins spreading to new blocks. */
@Mixin(targets = "net.minecraft.world.level.block.SculkVeinBlock$SculkVeinSpreaderConfig")
public abstract class SculkVeinSpreaderMixin {

    @Inject(method = "stateCanBeReplaced", at = @At("HEAD"), cancellable = true)
    private void worldguard$canSpread(BlockGetter getter, BlockPos from, BlockPos to, Direction direction, BlockState state,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (getter instanceof Level level && !WorldOptions.canSculkGrow(level, to)) {
            cir.setReturnValue(false);
        }
    }
}
