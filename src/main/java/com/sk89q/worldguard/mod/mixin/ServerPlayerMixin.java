package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import com.sk89q.worldguard.session.MoveType;
import com.sk89q.worldguard.session.Session;
import com.sk89q.worldguard.session.handler.GodMode;
import com.sk89q.worldguard.session.handler.WaterBreathing;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements com.sk89q.worldguard.mod.LanguageHolder {

    @Unique private double worldguard$lastX = Double.NaN;
    @Unique private double worldguard$lastY = Double.NaN;
    @Unique private double worldguard$lastZ = Double.NaN;
    @Unique private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> worldguard$lastDimension = null;
    @Unique private boolean worldguard$autoModesApplied = false;
    @Unique private String worldguard$language = null;

    /** 1.20.1 does not keep the client language on ServerPlayer, so remember it here. */
    @Inject(method = "updateOptions", at = @At("HEAD"))
    private void worldguard$rememberLanguage(net.minecraft.network.protocol.game.ServerboundClientInformationPacket packet, CallbackInfo ci) {
        this.worldguard$language = packet.language();
    }

    @Override
    public String worldguard$getLanguage() {
        return worldguard$language;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        if (WorldGuardModCommon.getAdapter() == null) return;

        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.level().isClientSide()) return;
        if (player.connection == null) return; // Evitar NullPointerException durante el login muy temprano

        LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(player);
        Session session = WorldGuard.getInstance().getPlatform().getSessionManager().get(localPlayer);
        if (session == null) return;

        // Activa modo dios / respiración acuática automáticamente para jugadores del grupo
        // "wg-invincible"/"wg-amphibious" (equipo de scoreboard, ver ModPlayer#hasGroup) o
        // con el permiso worldguard.auto-invincible, igual que
        // PlayerModesListener#onProcessPlayer en el original — incluidos los toggles
        // useGodGroup/useGodPermission/useAmphibiousGroup de config.yml, que ahora sí se
        // cargan (ver ModWorldConfiguration, hallazgo C2). Antes no existía ningún
        // equivalente al join (auditoría, hallazgo M6). Solo se aplica una vez por conexión;
        // set(...) ya es idempotente (no reactiva algo que el jugador desactivó a mano
        // después), así que hacerlo cada tick sería redundante e innecesariamente costoso.
        if (!worldguard$autoModesApplied) {
            worldguard$autoModesApplied = true;
            com.sk89q.worldguard.config.ConfigurationManager globalConfig =
                WorldGuard.getInstance().getPlatform().getGlobalStateManager();
            if ((globalConfig.useGodGroup && localPlayer.hasGroup("wg-invincible"))
                || (globalConfig.useGodPermission && localPlayer.hasPermission("worldguard.auto-invincible"))) {
                GodMode.set(localPlayer, session, true);
            }
            if (globalConfig.useAmphibiousGroup && localPlayer.hasGroup("wg-amphibious")) {
                WaterBreathing.set(localPlayer, session, true);
            }
        }

        // Tick session
        session.tick(localPlayer);

        // Vanilla re-sends the real world time every second; put a time-lock back after it.
        if (player.server.getTickCount() % 20 == 0) {
            com.sk89q.worldguard.mod.ModPlayer.resendOverrides(player);
        }

        // Check if position changed. The last position belongs to one dimension: after a
        // dimension change, sending the player "back" to it would put them at those
        // coordinates in the new dimension (void, lava, inside blocks). Start over instead.
        if (Double.isNaN(worldguard$lastX) || worldguard$lastDimension != player.level().dimension()) {
            worldguard$lastDimension = player.level().dimension();
            worldguard$lastX = player.getX();
            worldguard$lastY = player.getY();
            worldguard$lastZ = player.getZ();
            return;
        }

        int lastBlockX = (int) Math.floor(worldguard$lastX);
        int lastBlockY = (int) Math.floor(worldguard$lastY);
        int lastBlockZ = (int) Math.floor(worldguard$lastZ);
        int currBlockX = (int) Math.floor(player.getX());
        int currBlockY = (int) Math.floor(player.getY());
        int currBlockZ = (int) Math.floor(player.getZ());

        if (lastBlockX != currBlockX || lastBlockY != currBlockY || lastBlockZ != currBlockZ) {
            com.sk89q.worldedit.util.Location toLoc = new com.sk89q.worldedit.util.Location(
                WorldGuardModCommon.getAdapter().adaptWorld(player.level()),
                com.sk89q.worldedit.math.Vector3.at(player.getX(), player.getY(), player.getZ())
            );

            MoveType moveType = MoveType.MOVE;
            double dx = player.getX() - worldguard$lastX;
            double dy = player.getY() - worldguard$lastY;
            double dz = player.getZ() - worldguard$lastZ;
            if (dx * dx + dy * dy + dz * dz > 100.0) {
                // More than 10 blocks in one tick: a teleport (ender pearl, /tp, //jumpto...),
                // so exit-via-teleport and the teleport rules of the core apply.
                moveType = MoveType.TELEPORT;
            } else if (player.isFallFlying()) {
                moveType = MoveType.GLIDE;
            } else if (player.isSwimming()) {
                moveType = MoveType.SWIM;
            } else if (player.getVehicle() != null) {
                moveType = MoveType.RIDE;
            }

            com.sk89q.worldedit.util.Location disallowedLoc = session.testMoveTo(localPlayer, toLoc, moveType);
            if (disallowedLoc != null) {
                // Teleport back to last valid position
                player.teleportTo((net.minecraft.server.level.ServerLevel) player.level(), worldguard$lastX, worldguard$lastY, worldguard$lastZ, java.util.EnumSet.noneOf(net.minecraft.world.entity.RelativeMovement.class), player.getYRot(), player.getXRot());
            } else {
                worldguard$lastX = player.getX();
                worldguard$lastY = player.getY();
                worldguard$lastZ = player.getZ();
            }
        }
    }
}
