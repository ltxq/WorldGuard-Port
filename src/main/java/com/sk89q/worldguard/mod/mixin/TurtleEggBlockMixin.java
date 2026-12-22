package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.WorldOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** turtle-egg.* options and the trample-blocks flag. */
@Mixin(TurtleEggBlock.class)
public abstract class TurtleEggBlockMixin {

    @Inject(method = "destroyEgg", at = @At("HEAD"), cancellable = true)
    private void worldguard$destroyEgg(Level level, BlockState state, BlockPos pos, Entity entity, int chance, CallbackInfo ci) {
        if (!WorldOptions.canTrampleTurtleEgg(entity, level, pos)) {
            ci.cancel();
        }
    }
}
