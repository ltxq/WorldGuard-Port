package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.protection.flags.Flags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FrostedIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** frosted-ice-melt: frosted ice does not melt where the flag is deny. */
@Mixin(FrostedIceBlock.class)
public abstract class FrostedIceBlockMixin {

    @Inject(method = "slightlyMelt", at = @At("HEAD"), cancellable = true)
    private void worldguard$onMelt(BlockState state, Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (CommonWorldGuardEvents.isDenied(level, pos, Flags.FROSTED_ICE_MELT)) {
            cir.setReturnValue(false);
        }
    }
}
