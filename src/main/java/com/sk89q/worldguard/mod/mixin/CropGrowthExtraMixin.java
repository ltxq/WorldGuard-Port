package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flags.CROP_GROWTH for plants that grow without being a CropBlock: sugar cane, cactus,
 * bamboo, chorus, pitcher crop and the "growing plant heads" (kelp, twisting/weeping vines,
 * cave vines). Before this, crop-growth deny did not stop any of them.
 *
 * Kept apart from RandomTickBlocksMixin with require = 0, so a target whose randomTick
 * moved in a later version only loses this check instead of stopping the server.
 */
@Mixin({
    SugarCaneBlock.class, CactusBlock.class, BambooStalkBlock.class, BambooSaplingBlock.class,
    ChorusFlowerBlock.class, PitcherCropBlock.class, GrowingPlantHeadBlock.class
})
public abstract class CropGrowthExtraMixin {

    @Inject(method = "randomTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void worldguard$onGrowTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!CommonWorldGuardEvents.canRandomTick(state, level, pos)) {
            ci.cancel();
        }
    }
}
