package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.mod.PortalProtection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.portal.PortalInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** player-damage.disable-death-messages and regions.nether-portal-protection. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDeathAndPortalMixin {

    /** The entry found before travelling, used once by the game's own lookup. */
    @Unique
    private PortalInfo worldguard$entry;

    @Shadow
    protected abstract PortalInfo findDimensionEntryPoint(ServerLevel destination);

    /** The first game rule read in die() is showDeathMessages. */
    @Redirect(method = "die", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean worldguard$showDeathMessage(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        return rules.getBoolean(key)
            && !CommonWorldGuardEvents.isBlockedByConfig(self.level(), config -> config.disableDeathMessages);
    }

    /**
     * changeDimension takes the player out of the old world before it looks for the exit portal,
     * so a refusal at that point would leave them in no world. Find or build the portal first.
     */
    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void worldguard$checkPortal(ServerLevel destination, CallbackInfoReturnable<Entity> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        this.worldguard$entry = null;
        if (!PortalProtection.applies(self.level(), destination)) {
            return;
        }
        Optional<PortalInfo> entry = PortalProtection.enter(self, () -> this.findDimensionEntryPoint(destination));
        if (entry.isEmpty()) {
            cir.setReturnValue(self);
            return;
        }
        this.worldguard$entry = entry.get();
    }

    @Inject(method = "findDimensionEntryPoint", at = @At("HEAD"), cancellable = true)
    private void worldguard$useCheckedPortal(ServerLevel destination, CallbackInfoReturnable<PortalInfo> cir) {
        if (this.worldguard$entry != null) {
            cir.setReturnValue(this.worldguard$entry);
            this.worldguard$entry = null;
        }
    }
}
