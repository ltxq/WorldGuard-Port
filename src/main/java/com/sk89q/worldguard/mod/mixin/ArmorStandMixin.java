package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.BuildPermissions;
import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Taking or swapping an armor stand's gear goes through interactAt, not Player#interactOn. */
@Mixin(ArmorStand.class)
public abstract class ArmorStandMixin {

    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void worldguard$onInteractAt(Player player, Vec3 vec, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ArmorStand self = (ArmorStand) (Object) this;
        if (player instanceof ServerPlayer serverPlayer
                && !(BuildPermissions.check(serverPlayer, self.level(), "entity",
                        BuiltInRegistries.ENTITY_TYPE.getKey(self.getType()), "interact")
                    && FlagGate.check(serverPlayer, self.level(), self.blockPosition(), ProtectedAction.INTERACT_ENTITY))) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
