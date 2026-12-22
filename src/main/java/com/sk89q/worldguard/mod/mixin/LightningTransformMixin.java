package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** weather.disable-pig-zombification and disable-villager-witchification. */
@Mixin({Pig.class, Villager.class})
public abstract class LightningTransformMixin {

    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void worldguard$thunderHit(ServerLevel level, LightningBolt bolt, CallbackInfo ci) {
        boolean pig = (Object) this instanceof Pig;
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> pig ? config.disablePigZap : config.disableVillagerZap)) {
            ci.cancel();
        }
    }
}
