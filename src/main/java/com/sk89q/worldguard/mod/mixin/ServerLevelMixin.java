package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.mod.WeatherRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Shadow @Final private ServerLevelData serverLevelData;

    /** weather.disable-weather, disable-thunderstorm, always-raining and always-thundering. */
    @Inject(method = "advanceWeatherCycle", at = @At("HEAD"))
    private void worldguard$applyWeatherConfig(CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!level.dimensionType().hasSkyLight()) return;
        boolean raining = serverLevelData.isRaining();
        boolean thundering = serverLevelData.isThundering();
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config ->
                WeatherRules.raining(raining, config.alwaysRaining, config.alwaysThundering, config.disableWeather) != raining)) {
            serverLevelData.setRaining(!raining);
        }
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config ->
                WeatherRules.thundering(thundering, config.alwaysThundering, config.disableWeather, config.disableThunder) != thundering)) {
            serverLevelData.setThundering(!thundering);
        }
    }

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void onAddFreshEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!CommonWorldGuardEvents.canSpawnEntity(entity, level)) {
            cir.setReturnValue(false);
        }
    }
}
