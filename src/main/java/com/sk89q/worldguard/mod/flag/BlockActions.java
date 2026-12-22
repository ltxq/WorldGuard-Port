package com.sk89q.worldguard.mod.flag;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Which protected action using or shooting a block is. */
public final class BlockActions {
    private BlockActions() {}

    /**
     * The protected action for right-clicking the block at pos, or null for a block that does
     * nothing when used (so placing a block against it is only a placement).
     */
    @Nullable
    public static ProtectedAction useAction(Level level, BlockPos pos) {
        net.minecraft.world.level.block.Block block = level.getBlockState(pos).getBlock();
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof net.minecraft.world.Container
            || blockEntity instanceof net.minecraft.world.MenuProvider
            || block instanceof net.minecraft.world.level.block.EnderChestBlock) {
            return ProtectedAction.USE_CONTAINER;
        }
        if (block instanceof net.minecraft.world.level.block.BedBlock) return ProtectedAction.USE_BED;
        if (block instanceof net.minecraft.world.level.block.RespawnAnchorBlock) return ProtectedAction.USE_RESPAWN_ANCHOR;
        if (block instanceof net.minecraft.world.level.block.TntBlock) return ProtectedAction.USE_TNT;
        if (block instanceof net.minecraft.world.level.block.AnvilBlock) return ProtectedAction.USE_ANVIL;
        if (block instanceof net.minecraft.world.level.block.DoorBlock
            || block instanceof net.minecraft.world.level.block.TrapDoorBlock
            || block instanceof net.minecraft.world.level.block.FenceGateBlock
            || block instanceof net.minecraft.world.level.block.LeverBlock
            || block instanceof net.minecraft.world.level.block.ButtonBlock
            || block instanceof net.minecraft.world.level.block.PressurePlateBlock) {
            return ProtectedAction.USE_BLOCK;
        }
        if (block instanceof net.minecraft.world.level.block.RepeaterBlock
            || block instanceof net.minecraft.world.level.block.ComparatorBlock
            || block instanceof net.minecraft.world.level.block.NoteBlock
            || block instanceof net.minecraft.world.level.block.CakeBlock
            || block instanceof net.minecraft.world.level.block.CandleBlock
            || block instanceof net.minecraft.world.level.block.CampfireBlock
            || block instanceof net.minecraft.world.level.block.ComposterBlock
            || block instanceof net.minecraft.world.level.block.CauldronBlock
            || block instanceof net.minecraft.world.level.block.AbstractCauldronBlock
            || block instanceof net.minecraft.world.level.block.FlowerPotBlock
            || block instanceof net.minecraft.world.level.block.DaylightDetectorBlock
            || block instanceof net.minecraft.world.level.block.BellBlock
            || block instanceof net.minecraft.world.level.block.JukeboxBlock
            || block instanceof net.minecraft.world.level.block.ChiseledBookShelfBlock
            || block instanceof net.minecraft.world.level.block.DecoratedPotBlock
            || block instanceof net.minecraft.world.level.block.SignBlock
            || block instanceof net.minecraft.world.level.block.SweetBerryBushBlock
            || block instanceof net.minecraft.world.level.block.CaveVinesBlock
            || block instanceof net.minecraft.world.level.block.CaveVinesPlantBlock
            || block instanceof net.minecraft.world.level.block.RedStoneWireBlock
            || block instanceof net.minecraft.world.level.block.DragonEggBlock
            || block instanceof net.minecraft.world.level.block.CandleCakeBlock) {
            return ProtectedAction.INTERACT_BLOCK;
        }
        return null;
    }

    /** The protected action for shooting a block, or null if the projectile does nothing to it. */
    @Nullable
    public static ProtectedAction projectileAction(net.minecraft.world.level.block.Block block, boolean burning) {
        if (block instanceof net.minecraft.world.level.block.TntBlock) {
            return burning ? ProtectedAction.USE_TNT : null;
        }
        if (block instanceof net.minecraft.world.level.block.CampfireBlock
            || block instanceof net.minecraft.world.level.block.AbstractCandleBlock) {
            return burning ? ProtectedAction.LIGHTER : null;
        }
        if (block instanceof net.minecraft.world.level.block.ChorusFlowerBlock
            || block instanceof net.minecraft.world.level.block.PointedDripstoneBlock) {
            return ProtectedAction.BLOCK_BREAK;
        }
        if (block instanceof net.minecraft.world.level.block.TargetBlock
            || block instanceof net.minecraft.world.level.block.BellBlock) {
            return ProtectedAction.USE_BLOCK;
        }
        return block instanceof net.minecraft.world.level.block.BigDripleafBlock ? ProtectedAction.USE_DRIPLEAF : null;
    }
}
