package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.protection.flags.Flags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CoralBlock;
import net.minecraft.world.level.block.CoralFanBlock;
import net.minecraft.world.level.block.CoralPlantBlock;
import net.minecraft.world.level.block.CoralWallFanBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** coral-fade: coral out of water does not die where the flag is deny. */
@Mixin({CoralBlock.class, CoralPlantBlock.class, CoralFanBlock.class, CoralWallFanBlock.class})
public abstract class CoralBlocksMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void worldguard$onTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> config.disableCoralBlockFade)
                || CommonWorldGuardEvents.isDenied(level, pos, Flags.CORAL_FADE)) {
            ci.cancel();
        }
    }
}
