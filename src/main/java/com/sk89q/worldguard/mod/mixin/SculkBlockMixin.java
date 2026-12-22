package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.WorldOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SculkBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** sculk-growth: sensors and shriekers growing on sculk. */
@Mixin(SculkBlock.class)
public abstract class SculkBlockMixin {

    @Inject(method = "canPlaceGrowth", at = @At("HEAD"), cancellable = true)
    private static void worldguard$canPlaceGrowth(LevelAccessor accessor, BlockPos sculk, CallbackInfoReturnable<Boolean> cir) {
        if (accessor instanceof Level level && !WorldOptions.canSculkGrow(level, sculk.above())) {
            cir.setReturnValue(false);
        }
    }
}
