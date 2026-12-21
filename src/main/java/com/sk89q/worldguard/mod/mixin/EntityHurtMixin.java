package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * These classes override Entity#hurt without calling it, so EntityMixin alone never sees
 * damage to mobs, players, paintings, item frames, armor stands or vehicles. Players reach
 * LivingEntity#hurt through super calls.
 */
@Mixin({LivingEntity.class, HangingEntity.class, ItemFrame.class, ArmorStand.class, AbstractMinecart.class, Boat.class})
public abstract class EntityHurtMixin {

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void worldguard$onHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!CommonWorldGuardEvents.canDamage((Entity) (Object) this, source, amount)) {
            cir.setReturnValue(false);
        }
    }
}
