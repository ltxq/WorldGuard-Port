package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.PortalProtection;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.portal.PortalForcer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** regions.nether-portal-protection, see {@link PortalProtection}. */
@Mixin(PortalForcer.class)
public abstract class PortalForcerMixin {

    @Shadow @Final private ServerLevel level;

    /** Only the call without a side offset is the place of the frame itself. */
    @Inject(method = "canHostFrame", at = @At("RETURN"), cancellable = true)
    private void worldguard$canHostFrame(BlockPos pos, BlockPos.MutableBlockPos scratch, Direction direction, int side,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (side == 0 && cir.getReturnValueZ()
                && !PortalProtection.canBuild(level, pos.relative(direction, -1).below(), pos.relative(direction, 2).above(3))) {
            cir.setReturnValue(false);
        }
    }

    /** Without a free place the game clears a spot and builds a platform there. */
    @Inject(method = "createPortal", cancellable = true,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(III)I"))
    private void worldguard$forcePortal(BlockPos pos, Direction.Axis axis,
                                        CallbackInfoReturnable<Optional<BlockUtil.FoundRectangle>> cir) {
        if (!PortalProtection.canForce(level, pos, axis)) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
