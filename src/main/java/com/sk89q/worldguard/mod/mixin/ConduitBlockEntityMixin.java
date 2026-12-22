package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** gameplay.disable-conduit-effects. */
@Mixin(ConduitBlockEntity.class)
public abstract class ConduitBlockEntityMixin {

    @Inject(method = "applyEffects", at = @At("HEAD"), cancellable = true)
    private static void worldguard$applyEffects(Level level, BlockPos pos, List<BlockPos> frame, CallbackInfo ci) {
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> config.disableConduitEffects)) {
            ci.cancel();
        }
    }
}
