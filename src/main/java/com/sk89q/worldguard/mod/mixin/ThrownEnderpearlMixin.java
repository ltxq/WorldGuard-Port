package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** enderpearl: no pearl teleport out of or into a place where the flag is deny. */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {

    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void worldguard$onHit(HitResult result, CallbackInfo ci) {
        ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
        if (self.level().isClientSide() || !(self.getOwner() instanceof ServerPlayer owner)) return;
        BlockPos landing = BlockPos.containing(result.getLocation());
        if (!FlagGate.check(owner, owner.level(), owner.blockPosition(), ProtectedAction.ENDERPEARL)
                || !FlagGate.check(owner, self.level(), landing, ProtectedAction.ENDERPEARL)) {
            self.discard();
            ci.cancel();
        }
    }
}
