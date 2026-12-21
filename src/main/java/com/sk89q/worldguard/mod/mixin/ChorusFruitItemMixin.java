package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ChorusFruitItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * chorus-fruit-teleport: no chorus teleport out of or into a place where the flag is deny.
 * The fruit is still eaten. The starting point is checked once per fruit (vanilla tries up
 * to 16 destinations), and a player who may not leave is not dismounted either.
 */
@Mixin(ChorusFruitItem.class)
public abstract class ChorusFruitItemMixin {

    /** Set for the duration of one finishUsingItem call; the server thread runs it. */
    @Unique
    private static boolean worldguard$originDenied;

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void worldguard$checkOrigin(ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        worldguard$originDenied = entity instanceof ServerPlayer player
            && !FlagGate.check(player, level, player.blockPosition(), ProtectedAction.CHORUS_TELEPORT);
    }

    @Redirect(method = "finishUsingItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z"))
    private boolean worldguard$isPassenger(LivingEntity entity) {
        return !worldguard$originDenied && entity.isPassenger();
    }

    @Redirect(method = "finishUsingItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZ)Z"))
    private boolean worldguard$randomTeleport(LivingEntity entity, double x, double y, double z, boolean particles) {
        if (worldguard$originDenied) {
            return false;
        }
        if (entity instanceof ServerPlayer player
                && !FlagGate.check(player, player.level(), BlockPos.containing(x, y, z), ProtectedAction.CHORUS_TELEPORT)) {
            return false;
        }
        return entity.randomTeleport(x, y, z, particles);
    }
}
