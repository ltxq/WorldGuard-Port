package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.BuildPermissions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * build-permission-nodes for placing blocks. Checked here, where a block is really placed: a
 * click on a chest with a block in hand opens the chest and needs no permission to place.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void worldguard$place(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getPlayer() instanceof ServerPlayer player && !BuildPermissions.check(player, context.getLevel(), "block",
                BuiltInRegistries.BLOCK.getKey(((BlockItem) (Object) this).getBlock()), "place")) {
            player.containerMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
