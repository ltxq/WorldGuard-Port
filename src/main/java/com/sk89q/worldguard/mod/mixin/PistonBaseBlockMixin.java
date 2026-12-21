package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {

    @Inject(method = "moveBlocks", at = @At("HEAD"), cancellable = true)
    private void onMoveBlocks(Level level, BlockPos pos, Direction direction, boolean extend, CallbackInfoReturnable<Boolean> cir) {
        if (WorldGuardModCommon.getAdapter() == null) return;

        // Resolver la estructura de bloques que el pistón intenta mover
        PistonStructureResolver resolver = new PistonStructureResolver(level, pos, direction, extend);
        if (!resolver.resolve()) {
            return; // Si el movimiento no es válido según las reglas del pistón, no hacemos nada
        }

        // Cross-border protection like Bukkit: the piston acts as a member of the regions it
        // stands in, so it may move blocks inside those regions (and in the wilderness) but
        // not into, out of or inside a region it is not part of. pistons deny stops all pistons.
        com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(level);
        com.sk89q.worldedit.util.Location pistonLoc = new com.sk89q.worldedit.util.Location(
            world, com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3());
        com.sk89q.worldguard.protection.association.RegionAssociable piston =
            new com.sk89q.worldguard.protection.association.RegionOverlapAssociation(
                WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery().getApplicableRegions(pistonLoc).getRegions());

        List<BlockPos> checked = new java.util.ArrayList<>();
        // Blocks move away from the piston when extending and towards it when a sticky piston retracts.
        net.minecraft.core.Direction move = extend ? direction : direction.getOpposite();
        for (BlockPos pushPos : resolver.getToPush()) {
            checked.add(pushPos);
            checked.add(pushPos.relative(move));
        }
        checked.addAll(resolver.getToDestroy());
        for (BlockPos checkPos : checked) {
            if (com.sk89q.worldguard.mod.CommonWorldGuardEvents.isDenied(level, checkPos, com.sk89q.worldguard.protection.flags.Flags.PISTONS)
                || !FlagGate.check(null, level, checkPos, piston, ProtectedAction.PISTON_MOVE)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
