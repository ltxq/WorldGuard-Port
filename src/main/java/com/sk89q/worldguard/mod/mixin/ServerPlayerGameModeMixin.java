package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow @Final protected ServerPlayer player;
    @Shadow protected net.minecraft.server.level.ServerLevel level;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void onDestroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (WorldGuardModCommon.getAdapter() == null) return;

        com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(this.level);
        com.sk89q.worldguard.LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(this.player);

        // La blacklist es independiente de las regiones (el original no la exime con el
        // bypass de región), así que se comprueba antes de mirar el bypass.
        if (!CommonWorldGuardEvents.checkBreakBlacklist(this.player, this.level, pos)) {
            cir.setReturnValue(false);
            return;
        }

        // Protección de cofres por cartel [Lock] (interruptor nicho pendiente de la auditoría):
        // es un sistema independiente de las regiones en el original (ChestProtectionListener
        // no comprueba el bypass de región), así que se evalúa igual que la blacklist, antes
        // del bypass.
        com.sk89q.worldedit.util.Location weBreakLoc = new com.sk89q.worldedit.util.Location(
            world,
            com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3()
        );
        com.sk89q.worldguard.config.WorldConfiguration breakCfg = WorldGuard.getInstance().getPlatform()
            .getGlobalStateManager().get(world);
        if (breakCfg instanceof com.sk89q.worldguard.mod.ModWorldConfiguration modBreakCfg
            && modBreakCfg.isChestProtected(weBreakLoc, localPlayer)) {
            this.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                com.sk89q.worldguard.mod.WorldGuardLang.get(this.player, "chest-protection.protected")));
            cir.setReturnValue(false);
            return;
        }

        if (!FlagGate.check(this.player, this.level, pos, ProtectedAction.BLOCK_BREAK)) {
            cir.setReturnValue(false);
        }
    }

    // protection.item-durability (config.yml, C2): si está en false ("durabilidad infinita"),
    // repone el daño de la herramienta a 0 en cada bloque roto exitosamente, igual que
    // WorldGuardBlockListener#onBlockBreak en el original.
    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void worldguard$onDestroyBlockReturn(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (WorldGuardModCommon.getAdapter() == null) return;
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;

        com.sk89q.worldguard.config.WorldConfiguration wcfg = WorldGuard.getInstance().getPlatform()
            .getGlobalStateManager().get(WorldGuardModCommon.getAdapter().adaptWorld(this.level));
        if (!wcfg.itemDurability) {
            this.player.getMainHandItem().setDamageValue(0);
        }
    }

    /**
     * Buckets, boats and lily pads act through Item#use (no clicked block), so useItemOn never
     * sees them: check the block they would change. Bukkit fires bucket and place events here.
     */
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void worldguard$onUseItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                      CallbackInfoReturnable<InteractionResult> cir) {
        if (WorldGuardModCommon.getAdapter() == null || stack.isEmpty()) return;
        net.minecraft.world.item.Item item = stack.getItem();
        boolean emptyBucket = item == net.minecraft.world.item.Items.BUCKET;
        boolean filledBucket = item instanceof net.minecraft.world.item.BucketItem && !emptyBucket;
        boolean boat = item instanceof net.minecraft.world.item.BoatItem;
        boolean lilyPad = item instanceof net.minecraft.world.item.PlaceOnWaterBlockItem;
        if (!emptyBucket && !filledBucket && !boat && !lilyPad) return;

        // Same reach as Item#getPlayerPOVHitResult; an empty bucket, a boat and a lily pad aim at fluids.
        net.minecraft.world.phys.HitResult hit = player.pick(5.0D, 1.0F, !filledBucket);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        BlockPos hitPos = blockHit.getBlockPos();

        java.util.List<BlockPos> targets = new java.util.ArrayList<>();
        ProtectedAction action;
        if (emptyBucket) {
            action = ProtectedAction.BLOCK_BREAK;      // takes the fluid
            targets.add(hitPos);
        } else if (filledBucket) {
            action = ProtectedAction.BLOCK_PLACE;      // pours into the block or next to it
            if (level.getBlockState(hitPos).getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer) {
                targets.add(hitPos);
            }
            targets.add(hitPos.relative(blockHit.getDirection()));
        } else if (boat) {
            action = ProtectedAction.PLACE_VEHICLE;
            targets.add(hitPos.above());
        } else {
            action = ProtectedAction.BLOCK_PLACE;      // lily pad goes on top of the water
            targets.add(hitPos.above());
        }
        for (BlockPos target : targets) {
            if (!FlagGate.check(player, level, target, action)) {
                // The client may already show the result; send the real state back.
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(level, target));
                player.containerMenu.sendAllDataToRemote();
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void onUseItemOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        if (WorldGuardModCommon.getAdapter() == null) return;

        com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(level);
        com.sk89q.worldguard.LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(player);

        BlockPos pos = hitResult.getBlockPos();

        // También podemos necesitar chequear la posición adyacente (donde se coloca el bloque)
        BlockPos placePos = pos.relative(hitResult.getDirection());

        // La blacklist es independiente de las regiones (el original no la exime con el
        // bypass de región), así que se comprueba antes de mirar el bypass.
        if (!CommonWorldGuardEvents.checkInteractBlacklist(player, level, pos)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem earlyBlockItem
            && !CommonWorldGuardEvents.checkPlaceBlacklist(player, level, placePos, earlyBlockItem.getBlock())) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }

        // Protección de cofres por cartel [Lock] (interruptor nicho pendiente de la auditoría):
        // sistema independiente de las regiones en el original (ChestProtectionListener no
        // comprueba el bypass de región), así que se evalúa antes del bypass, igual que la
        // blacklist. isChestProtected() ya filtra internamente por tipo de bloque (isChest), así
        // que se puede llamar sin comprobar antes si pos es un cofre/horno/etc.
        com.sk89q.worldedit.util.Location weInteractLoc = new com.sk89q.worldedit.util.Location(
            world,
            com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3()
        );
        com.sk89q.worldguard.config.WorldConfiguration interactCfg = WorldGuard.getInstance().getPlatform()
            .getGlobalStateManager().get(world);
        if (interactCfg instanceof com.sk89q.worldguard.mod.ModWorldConfiguration modInteractCfg
            && modInteractCfg.isChestProtected(weInteractLoc, localPlayer)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                com.sk89q.worldguard.mod.WorldGuardLang.get(player, "chest-protection.protected")));
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }

        boolean isPlacingItem = stack.getItem() instanceof net.minecraft.world.item.BlockItem
            || stack.getItem() instanceof net.minecraft.world.item.BucketItem;

        // 1. Using the clicked block. Membership-aware like RegionProtectionListener#onUseBlock
        // on Bukkit: members may, non-members may not unless the specific flag is allow.
        // Vanilla skips the block's own use action when sneaking with an item in hand.
        boolean skipsBlockUse = player.isSecondaryUseActive() && !stack.isEmpty();
        ProtectedAction useAction = skipsBlockUse ? null : worldguard$useAction(level, pos);
        if (useAction == null && worldguard$changesClickedBlock(stack)) {
            useAction = ProtectedAction.INTERACT_BLOCK;
        }
        if (useAction != null) {
            if (!FlagGate.check(player, level, pos, useAction)) {
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        }

        // 2. Lighters: hard switch ignition.block-lighter (with override permission, like
        // WorldGuardBlockListener#onBlockIgnite) plus block-place + lighter at the fire spot.
        boolean isLighter = stack.getItem() == net.minecraft.world.item.Items.FLINT_AND_STEEL
            || stack.getItem() == net.minecraft.world.item.Items.FIRE_CHARGE;
        if (isLighter) {
            com.sk89q.worldguard.config.WorldConfiguration wcfg =
                WorldGuard.getInstance().getPlatform().getGlobalStateManager().get(world);
            if (wcfg.blockLighter && !localPlayer.hasPermission("worldguard.override.lighter")) {
                CommonWorldGuardEvents.tellDenyMessage(player, worldguard$loc(world, placePos), localPlayer, "lighter");
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
            if (!FlagGate.check(player, level, placePos, ProtectedAction.LIGHTER)) {
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        }

        // 3. Vehicles
        boolean isVehicleItem = stack.getItem() instanceof net.minecraft.world.item.MinecartItem
            || stack.getItem() instanceof net.minecraft.world.item.BoatItem;
        if (isVehicleItem && !FlagGate.check(player, level, placePos, ProtectedAction.PLACE_VEHICLE)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }

        // 4. Hanging entities, armor stands and end crystals placed through useOn.
        boolean isEntityPlacementItem = stack.getItem() instanceof net.minecraft.world.item.HangingEntityItem
            || stack.getItem() instanceof net.minecraft.world.item.ArmorStandItem
            || stack.getItem() instanceof net.minecraft.world.item.EndCrystalItem;
        if (isEntityPlacementItem && !FlagGate.check(player, level, placePos, ProtectedAction.PLACE_ENTITY)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }

        com.sk89q.worldedit.util.Location wePlaceLoc = worldguard$loc(world, placePos);

        // Protección de cofres por cartel [Lock] (interruptor nicho pendiente de la auditoría):
        // impide colocar un cofre/horno/dispensador/dropper en el hueco que un cartel [Lock]
        // ajeno ya reclama, igual que ChestProtectionListener#onPlaceBlock en el original (usa
        // el mismo conjunto legado de tipos "cofre" que BukkitSignChestProtection, más estrecho
        // que Flags.CHEST_ACCESS de arriba: no incluye barril/hopper/shulker/etc.).
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem placeBlockItem) {
            net.minecraft.world.level.block.Block placedBlock = placeBlockItem.getBlock();
            boolean isLegacyChestType = placedBlock instanceof net.minecraft.world.level.block.ChestBlock
                || placedBlock instanceof net.minecraft.world.level.block.DispenserBlock
                || placedBlock instanceof net.minecraft.world.level.block.FurnaceBlock;
            com.sk89q.worldguard.config.WorldConfiguration placeCfg = WorldGuard.getInstance().getPlatform()
                .getGlobalStateManager().get(world);
            if (isLegacyChestType && placeCfg instanceof com.sk89q.worldguard.mod.ModWorldConfiguration modPlaceCfg
                && modPlaceCfg.isChestProtected(wePlaceLoc, localPlayer)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    com.sk89q.worldguard.mod.WorldGuardLang.get(player, "chest-protection.protected-placement")));
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        }

        // 5. Placing a block or a fluid.
        if (isPlacingItem && !FlagGate.check(player, level, placePos, ProtectedAction.BLOCK_PLACE)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    /**
     * The protected action for right-clicking the block at pos, or null for a block that does
     * nothing when used (so placing a block against it is only a placement).
     */
    @org.spongepowered.asm.mixin.Unique
    private static ProtectedAction worldguard$useAction(Level level, BlockPos pos) {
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

    /** Items that change the block they are used on (Bukkit fires a block use event for these). */
    @org.spongepowered.asm.mixin.Unique
    private static boolean worldguard$changesClickedBlock(ItemStack stack) {
        net.minecraft.world.item.Item item = stack.getItem();
        return item instanceof net.minecraft.world.item.BoneMealItem
            || item instanceof net.minecraft.world.item.HoeItem
            || item instanceof net.minecraft.world.item.ShovelItem
            || item instanceof net.minecraft.world.item.AxeItem
            || item instanceof net.minecraft.world.item.ShearsItem
            || item instanceof net.minecraft.world.item.SpawnEggItem
            || item instanceof net.minecraft.world.item.BrushItem
            || item instanceof net.minecraft.world.item.HoneycombItem
            || item instanceof net.minecraft.world.item.EnderEyeItem
            || item instanceof net.minecraft.world.item.RecordItem
            || item instanceof net.minecraft.world.item.BottleItem
            || item instanceof net.minecraft.world.item.PotionItem
            || item instanceof net.minecraft.world.item.DyeItem
            || item instanceof net.minecraft.world.item.GlowInkSacItem
            || item instanceof net.minecraft.world.item.InkSacItem;
    }

    @org.spongepowered.asm.mixin.Unique
    private static com.sk89q.worldedit.util.Location worldguard$loc(com.sk89q.worldedit.world.World world, BlockPos pos) {
        return new com.sk89q.worldedit.util.Location(world,
            com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3());
    }
}
