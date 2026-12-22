package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.protection.flags.Flags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** lava-fire: lava does not set fire to blocks where the flag is deny. */
@Mixin(LavaFluid.class)
public abstract class LavaFluidMixin {

    @Redirect(method = "randomTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean worldguard$placeFire(Level level, BlockPos pos, BlockState state) {
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> config.preventLavaFire)
                || CommonWorldGuardEvents.isDenied(level, pos, Flags.LAVA_FIRE)) {
            return false;
        }
        return level.setBlockAndUpdate(pos, state);
    }
}
