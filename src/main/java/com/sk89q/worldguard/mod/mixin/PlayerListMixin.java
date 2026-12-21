package com.sk89q.worldguard.mod.mixin;

import com.sk89q.worldguard.mod.CommonWorldGuardEvents;
import com.sk89q.worldguard.protection.flags.Flags;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Predicate;

/** receive-chat: players standing where the flag is deny do not get other players' chat. */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @Redirect(method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Ljava/util/function/Predicate;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;sendChatMessage(Lnet/minecraft/network/chat/OutgoingChatMessage;ZLnet/minecraft/network/chat/ChatType$Bound;)V"))
    private void worldguard$sendChat(ServerPlayer receiver, OutgoingChatMessage outgoing, boolean filtered, ChatType.Bound bound,
                                     PlayerChatMessage message, Predicate<ServerPlayer> shouldFilter, ServerPlayer sender, ChatType.Bound boundArg) {
        if (receiver != sender && CommonWorldGuardEvents.isDenied(receiver.level(), receiver.blockPosition(), Flags.RECEIVE_CHAT)) {
            return;
        }
        receiver.sendChatMessage(outgoing, filtered, bound);
    }
}
