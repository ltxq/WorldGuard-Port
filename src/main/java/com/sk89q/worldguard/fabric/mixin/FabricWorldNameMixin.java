package com.sk89q.worldguard.fabric.mixin;

import com.sk89q.worldedit.fabric.FabricWorld;
import com.sk89q.worldguard.mod.WorldNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives every dimension its own world name (see {@link WorldNames}). worldguard-core calls
 * World#getName directly for regions, permissions, flags and commands, on worlds that come
 * straight from WorldEdit, so the name has to be right at its source.
 */
@Mixin(value = FabricWorld.class, remap = false)
public abstract class FabricWorldNameMixin {

    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void worldguard$dimensionName(CallbackInfoReturnable<String> cir) {
        String dimension = ((FabricWorld) (Object) this).getWorld().dimension().location().toString();
        cir.setReturnValue(WorldNames.of(cir.getReturnValue(), dimension));
    }
}
