package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** weather.disable-lightning-strike-fire. */
@Mixin(LightningBolt.class)
public abstract class LightningBoltMixin {

    @Inject(method = "spawnFire", at = @At("HEAD"), cancellable = true)
    private void worldguard$spawnFire(int extraFires, CallbackInfo ci) {
        if (CommonWorldGuardEvents.isBlockedByConfig(((Entity) (Object) this).level(), config -> config.preventLightningFire)) {
            ci.cancel();
        }
    }
}
