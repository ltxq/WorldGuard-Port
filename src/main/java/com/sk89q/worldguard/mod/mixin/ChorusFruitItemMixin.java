package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ChorusFruitItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** chorus-fruit-teleport: no chorus teleport out of or into a place where the flag is deny. */
@Mixin(ChorusFruitItem.class)
public abstract class ChorusFruitItemMixin {

    @Redirect(method = "finishUsingItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZ)Z"))
    private boolean worldguard$randomTeleport(LivingEntity entity, double x, double y, double z, boolean particles) {
        if (entity instanceof ServerPlayer player
                && (!FlagGate.check(player, player.level(), player.blockPosition(), ProtectedAction.CHORUS_TELEPORT)
                    || !FlagGate.check(player, player.level(), BlockPos.containing(x, y, z), ProtectedAction.CHORUS_TELEPORT))) {
            return false;
        }
        return entity.randomTeleport(x, y, z, particles);
    }
}
