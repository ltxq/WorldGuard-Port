package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flags.FROSTED_ICE_FORM. In 1.20.1 Frost Walker is a normal enchantment class, so this hooks
 * {@link FrostWalkerEnchantment#onEntityMoved} (the original 1.12 hook) instead of the data-driven
 * ReplaceDisk effect used by 1.21. As in 1.21, the whole ice disk is cancelled based on the
 * position of the entity rather than filtered block by block.
 */
@Mixin(FrostWalkerEnchantment.class)
public abstract class FrostWalkerMixin {

    @Inject(method = "onEntityMoved", at = @At("HEAD"), cancellable = true)
    private static void worldguard$onEntityMoved(LivingEntity entity, Level level, BlockPos pos, int enchantLevel, CallbackInfo ci) {
        if (WorldGuardModCommon.getAdapter() == null || !(level instanceof ServerLevel serverLevel)) return;

        com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(serverLevel);
        com.sk89q.worldedit.util.Location weLoc = new com.sk89q.worldedit.util.Location(
            world,
            com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3()
        );

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        boolean allowed;
        if (entity instanceof ServerPlayer serverPlayer) {
            LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(serverPlayer);
            allowed = query.testBuild(weLoc, localPlayer, Flags.BLOCK_PLACE, Flags.FROSTED_ICE_FORM);
        } else {
            allowed = query.testBuild(weLoc, (com.sk89q.worldguard.protection.association.RegionAssociable) null,
                Flags.BLOCK_PLACE, Flags.FROSTED_ICE_FORM);
        }

        if (!allowed) {
            ci.cancel();
        }
    }
}
