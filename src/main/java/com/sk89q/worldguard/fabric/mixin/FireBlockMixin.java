package com.sk89q.worldguard.fabric.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.mod.WorldOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aplica Flags.FIRE_SPREAD (auditoría, hallazgo H1). Variante Fabric/vanilla de
 * checkBurnOut(...) (5 parámetros). Ver {@link CommonWorldGuardEvents#checkFireBurnOut}
 * para el porqué de que este mixin viva aquí y no en el módulo common: NeoForge parchea
 * este mismo método con un parámetro Direction extra que vanilla no tiene, así que cada
 * plataforma necesita su propio mixin fino con la firma exacta de su propio jar de juego.
 */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {

    @Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
    private void worldguard$onCheckBurnOut(Level level, BlockPos pos, int odds, RandomSource random, int age, CallbackInfo ci) {
        if (!CommonWorldGuardEvents.checkFireBurnOut(level, pos)) {
            ci.cancel();
        }
    }

    /** The second setBlock of tick() lights a new block nearby; the first only ages this fire. */
    @Redirect(method = "tick", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean worldguard$spreadFire(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        return WorldOptions.canFireSpreadTo(level, pos) && level.setBlock(pos, state, flags);
    }
}
