package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** weather.disable-powered-creepers: lightning still hurts the creeper but does not charge it. */
@Mixin(Creeper.class)
public abstract class CreeperMixin {

    @Inject(method = "thunderHit", cancellable = true, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/syncher/SynchedEntityData;set(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;)V"))
    private void worldguard$charge(ServerLevel level, LightningBolt bolt, CallbackInfo ci) {
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> config.disableCreeperPower)) {
            ci.cancel();
        }
    }
}
