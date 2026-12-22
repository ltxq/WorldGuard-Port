package com.sk89q.worldguard.mod;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.config.WorldConfiguration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

/**
 * build-permission-nodes: with the option on, players need a permission for what they place,
 * break and use, in and outside of regions. Same nodes as BuildPermissionListener on Bukkit,
 * with Minecraft ids instead of Bukkit names.
 */
public final class BuildPermissions {
    private BuildPermissions() {}

    /**
     * @param kind block, entity or item
     * @param id for example minecraft:stone (node "stone") or create:shaft (node "create.shaft")
     * @param action place, remove, interact, damage or use
     */
    public static boolean allowed(Predicate<String> hasPermission, String kind, String id, String action) {
        String name = (id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id).replace(':', '.');
        String base = "worldguard.build." + kind + ".";
        return hasPermission.test(base + name + "." + action) || hasPermission.test(base + action + "." + name);
    }

    /** Whether player may do this; sends build-permission-nodes.deny-message when not. */
    public static boolean check(ServerPlayer player, Level level, String kind, ResourceLocation id, String action) {
        WorldConfiguration config = WorldOptions.config(level);
        if (config == null || !config.buildPermissions) {
            return true;
        }
        LocalPlayer localPlayer = WorldGuardModCommon.getAdapter().adaptPlayer(player);
        if (allowed(localPlayer::hasPermission, kind, id.toString(), action)) {
            return true;
        }
        if (!config.buildPermissionDenyMessage.isEmpty() && CommonWorldGuardEvents.mayNotify(player)) {
            player.sendSystemMessage(Component.literal(config.buildPermissionDenyMessage));
        }
        return false;
    }
}
