package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("HEAD"), cancellable = true)
    private void onDrop(ItemStack itemStack, boolean throwRandomly, boolean retainOwnership, CallbackInfoReturnable<ItemEntity> cir) {
        Player player = (Player) (Object) this;
        // Death drops are not item-drop (Bukkit's flag covers players throwing items).
        if (itemStack.isEmpty() || player.isDeadOrDying()) {
            return;
        }
        if (!CommonWorldGuardEvents.canDropItem(player, itemStack.getItem())) {
            // Vanilla already took the stack out of the inventory (Q, throwing from a menu,
            // /give overflow): put it back instead of deleting it. Whatever does not fit is
            // dropped as usual rather than lost.
            player.getInventory().add(itemStack);
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.containerMenu.sendAllDataToRemote();
            }
            if (itemStack.isEmpty()) {
                cir.setReturnValue(null);
            }
        }
    }

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void onInteractOn(Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Player player = (Player) (Object) this;
        InteractionResult result = CommonWorldGuardEvents.onInteractEntity(player, entity, hand);
        if (result == InteractionResult.FAIL) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    /** Healing on peaceful difficulty; healing from food is in FoodDataMixin. */
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "aiStep",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
    private float worldguard$peacefulHeal(float amount) {
        return (Object) this instanceof net.minecraft.server.level.ServerPlayer player
            && !com.sk89q.worldguard.mod.WorldOptions.canRegenerate(player) ? 0.0F : amount;
    }
}
