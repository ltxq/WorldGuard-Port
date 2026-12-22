package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** mobs.block-zombie-door-destruction. */
@Mixin(BreakDoorGoal.class)
public abstract class BreakDoorGoalMixin extends DoorInteractGoal {

    private BreakDoorGoalMixin(Mob mob) {
        super(mob);
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void worldguard$canUse(CallbackInfoReturnable<Boolean> cir) {
        if (CommonWorldGuardEvents.isBlockedByConfig(this.mob.level(), config -> config.blockZombieDoorDestruction)) {
            cir.setReturnValue(false);
        }
    }
}
