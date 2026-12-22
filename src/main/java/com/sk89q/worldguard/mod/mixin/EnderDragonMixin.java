package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.protection.flags.Flags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** enderdragon-block-damage: the dragon does not break blocks where the flag is deny. */
@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {

    @Redirect(method = "checkWalls", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean worldguard$removeBlock(Level level, BlockPos pos, boolean isMoving) {
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> config.blockEnderDragonBlockDamage)
                || CommonWorldGuardEvents.isDenied(level, pos, Flags.ENDERDRAGON_BLOCK_DAMAGE)) {
            return false;
        }
        return level.removeBlock(pos, isMoving);
    }
}
