package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.WorldOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SpongeBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** simulation.sponge.*. */
@Mixin(SpongeBlock.class)
public abstract class SpongeBlockMixin {

    @Inject(method = "tryAbsorbWater", at = @At("HEAD"), cancellable = true)
    private void worldguard$absorb(Level level, BlockPos pos, CallbackInfo ci) {
        if (WorldOptions.simulateSponge(level, pos)) {
            ci.cancel();
        }
    }
}
