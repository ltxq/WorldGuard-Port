package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** physics.no-physics-gravel and no-physics-sand. */
@Mixin(FallingBlock.class)
public abstract class FallingBlockMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void worldguard$fall(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        boolean gravel = state.is(Blocks.GRAVEL);
        boolean sand = state.is(Blocks.SAND) || state.is(Blocks.RED_SAND);
        if ((gravel || sand)
                && CommonWorldGuardEvents.isBlockedByConfig(level, config -> gravel ? config.noPhysicsGravel : config.noPhysicsSand)) {
            ci.cancel();
        }
    }
}
