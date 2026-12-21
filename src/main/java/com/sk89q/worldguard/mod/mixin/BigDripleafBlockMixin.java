package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** use-dripleaf: big dripleaf does not tilt under a player who may not use it here. */
@Mixin(BigDripleafBlock.class)
public abstract class BigDripleafBlockMixin {

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void worldguard$onEntityInside(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (entity instanceof ServerPlayer player && !FlagGate.check(player, level, pos, ProtectedAction.USE_DRIPLEAF)) {
            ci.cancel();
        }
    }
}
