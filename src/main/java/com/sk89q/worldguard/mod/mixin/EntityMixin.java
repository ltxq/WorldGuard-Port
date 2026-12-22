package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void onHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity) (Object) this;
        if (!CommonWorldGuardEvents.canDamage(entity, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    /** mobs.block-vehicle-entry: boats and minecarts do not pick up mobs. Loading saved passengers is forced. */
    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void worldguard$onStartRiding(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (!force && !(self instanceof net.minecraft.world.entity.player.Player)
                && (vehicle instanceof net.minecraft.world.entity.vehicle.Boat
                    || vehicle instanceof net.minecraft.world.entity.vehicle.AbstractMinecart)
                && CommonWorldGuardEvents.isBlockedByConfig(self.level(), config -> config.blockEntityVehicleEntry)) {
            cir.setReturnValue(false);
        }
    }

    // Impide que un jugador se baje de un vehículo dentro de una región donde no tendría
    // permiso de RIDE/INTERACT, igual que RegionProtectionListener#onVehicleExit en el
    // original ("Don't disembark here!"). Sin esto, el port dejaba desmontar en cualquier
    // lugar sin importar la región.
    @Inject(method = "stopRiding()V", at = @At("HEAD"), cancellable = true)
    private void worldguard$onStopRiding(CallbackInfo ci) {
        if (WorldGuardModCommon.getAdapter() == null) return;
        Entity self = (Entity) (Object) this;
        if (!(self instanceof ServerPlayer player)) return;
        if (self.level().isClientSide()) return;

        Entity vehicle = self.getVehicle();
        if (vehicle == null) return;
        // Like Bukkit's onVehicleExit: only a player getting off a tameable mount (horse,
        // llama...) by sneaking. Teleports, death, removal and boats/minecarts must still
        // dismount, or /tp and entry pushback fail inside such regions.
        if (!player.isShiftKeyDown() || player.isDeadOrDying() || player.isRemoved()) return;
        if (!(vehicle instanceof net.minecraft.world.entity.OwnableEntity)) return;

        LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(player);
        if (WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(localPlayer, localPlayer.getWorld())) {
            return;
        }

        BlockPos pos = vehicle.blockPosition();
        com.sk89q.worldedit.world.World world = WorldGuardModCommon.getAdapter().adaptWorld(vehicle.level());
        com.sk89q.worldedit.util.Location weLoc = new com.sk89q.worldedit.util.Location(
            world,
            com.sk89q.worldedit.math.BlockVector3.at(pos.getX(), pos.getY(), pos.getZ()).toVector3()
        );

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        boolean canDismount = com.sk89q.worldguard.mod.flag.FlagRules.testBuild(
            query.getApplicableRegions(weLoc), localPlayer, Flags.RIDE, Flags.INTERACT);
        if (!canDismount) {
            player.sendSystemMessage(Component.literal(com.sk89q.worldguard.mod.WorldGuardLang.get(player, "dismount.denied")));
            ci.cancel();
        }
    }
}
