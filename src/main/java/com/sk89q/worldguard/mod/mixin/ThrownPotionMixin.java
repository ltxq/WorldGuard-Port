package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** potion-splash: a player's thrown potion has no effect where the flag is deny. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {

    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void worldguard$onHit(HitResult result, CallbackInfo ci) {
        ThrownPotion self = (ThrownPotion) (Object) this;
        if (self.level().isClientSide() || !(self.getOwner() instanceof ServerPlayer owner)) return;
        if (!FlagGate.check(owner, self.level(), BlockPos.containing(result.getLocation()), ProtectedAction.POTION_SPLASH)) {
            self.discard();
            ci.cancel();
        }
    }
}
