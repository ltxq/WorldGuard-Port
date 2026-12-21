package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Paintings and leash knots. An empty item frame reaches HangingEntity#hurt through super after
 * EntityHurtMixin already checked it, so item frames are skipped here.
 */
@Mixin(HangingEntity.class)
public abstract class HangingEntityHurtMixin {

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void worldguard$onHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        HangingEntity self = (HangingEntity) (Object) this;
        if (!(self instanceof ItemFrame) && !CommonWorldGuardEvents.canDamage(self, source, amount)) {
            cir.setReturnValue(false);
        }
    }
}
