package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** mobs.block-enderdragon-portal-creation: killing the dragon does not open the exit portal. */
@Mixin(EndDragonFight.class)
public abstract class EndDragonFightMixin {

    @Shadow @Final private ServerLevel level;

    @Inject(method = "spawnExitPortal", at = @At("HEAD"), cancellable = true)
    private void worldguard$spawnExitPortal(boolean active, CallbackInfo ci) {
        if (active && CommonWorldGuardEvents.isBlockedByConfig(level, config -> config.blockEnderDragonPortalCreation)) {
            ci.cancel();
        }
    }
}
