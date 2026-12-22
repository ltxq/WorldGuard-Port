package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** physics.vine-like-rope-ladders and allow-portal-anywhere: these blocks stay without support. */
@Mixin({LadderBlock.class, NetherPortalBlock.class})
public abstract class BlockSupportMixin {

    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void worldguard$keep(BlockState state, Direction direction, BlockState neighbor, LevelAccessor accessor,
                                 BlockPos pos, BlockPos neighborPos, CallbackInfoReturnable<BlockState> cir) {
        if (!(accessor instanceof Level level)) return;
        boolean portal = (Object) this instanceof NetherPortalBlock;
        if (CommonWorldGuardEvents.isBlockedByConfig(level, config -> portal ? config.allowPortalAnywhere : config.ropeLadders)
                && (portal || level.getBlockState(pos.above()).getBlock() instanceof LadderBlock)) {
            cir.setReturnValue(state);
        }
    }
}
